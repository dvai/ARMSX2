#!/bin/bash
# Check the upstream Android ARM64 build against SavePlayer before packaging it.
set -euo pipefail
cd "$(dirname "$0")/../.."
core=armsx2_libretro_android.so
build=tools/armsx2/build
archive="$build/offline/$core.zip"
digest=1ae08d32116fff7582b3771f9636e21bbea20a20f492aee76081aa18f2d0ff04
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$(sed -n 's/^sdk.dir=//p' local.properties)}}"
mkdir -p "$build/offline" output/ARMSX2
if [[ -n "${1:-}" ]]; then
    cp "$1" "$build/core.zip"
elif [[ -f "$archive" ]]; then
    cp "$archive" "$build/core.zip"
else
    curl -fSL --retry 2 "https://buildbot.libretro.com/nightly/android/latest/arm64-v8a/$core.zip" -o "$build/core.zip"
fi
unzip -p "$build/core.zip" "$core" > "$build/$core"
if [[ "$(shasum -a 256 "$build/$core" | cut -d ' ' -f 1)" != "$digest" ]]; then
    echo "ARMSX2 版本不匹配。请提供 cfc3126 的原版 ZIP，或核对新版接口、资源和许可证后再更新版本。" >&2
    exit 1
fi
python3 - "$sdk" "$build/$core" <<'PY'
from pathlib import Path
import re
import subprocess
import sys

toolchain = next((Path(sys.argv[1]) / "ndk/27.2.12479018/toolchains/llvm/prebuilt").glob("*-x86_64"))
core = Path(sys.argv[2])
def llvm(command, *arguments):
    return subprocess.check_output([toolchain / "bin" / ("llvm-" + command), *arguments], text=True)

def symbols(file, flag):
    return {line.split()[-1].split("@")[0] for line in llvm("nm", "-D", flag, file).splitlines()
            if line.strip() and (flag != "--undefined-only" or line.split()[0] == "U")}

header = llvm("readelf", "-h", core)
if not re.search("Machine: +AArch64", header) or "ELF64" not in header:
    sys.exit("Expected an Android ARM64 ELF")
source = Path("app/src/main/cpp/saveplayer_jni.cpp").read_text()
required = set(re.findall(r'loadSym\(g\.core\.\w+, "(retro_\w+)"\)', source))
if not required or required - symbols(core, "--defined-only"):
    sys.exit("Missing SavePlayer entry points: " + str(required - symbols(core, "--defined-only")))
deps = re.findall(r'NEEDED.*?\[(.*?)\]', llvm("readelf", "-d", core))
imports = symbols(core, "--undefined-only")
available = set()
for name in deps:
    available.update(symbols(toolchain / "sysroot/usr/lib/aarch64-linux-android/28" / name, "--defined-only"))
if imports - available:
    sys.exit("Unresolved Android 9 symbols: " + str(imports - available))
print(f"ARMSX2 ARM64: {len(required)} required Libretro exports, {len(imports)} imports from {len(deps)} Android API 28 libraries")
PY
mv "$build/core.zip" "$archive"
mv "$build/$core" "output/ARMSX2/$core"
