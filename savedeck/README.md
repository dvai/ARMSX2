# SaveDeck · ARMSX2 for Android ARM64

SaveDeck 使用 Libretro 发布的 ARMSX2 核心。这个分支从 [ARMSX2/ARMSX2 的 cfc3126](https://github.com/ARMSX2/ARMSX2/tree/cfc31261f047a79147de508d16b574cca1b7b891) 分出。模拟器基于 PCSX2，版权归 PCSX2 Dev Team、ARMSX2 及其他贡献者所有。核心适用 [GPL-3.0-or-later](../COPYING.GPLv3)，依赖和资源请参阅[第三方声明](../bin/docs/ThirdPartyLicenses.html)和相应文件。

## 取得源码与构建

```sh
git clone --branch codex/savedeck-cfc3126 --recurse-submodules https://github.com/dvai/ARMSX2.git
cd ARMSX2
```

Android ARM64 的依赖安装和完整编译参数见 [Libretro 流水线](../.gitlab-ci.yml) 的 `.core-defs-android` 和 `libretro-build-android-arm64-v8a`。按[上游脚本](../.github/workflows/scripts/android/build-dependencies.sh)准备依赖，使用 Android NDK 工具链，目标为 arm64-v8a、API 28，启用 `ENABLE_LIBRETRO`，构建 [armsx2_libretro](../pcsx2-libretro/CMakeLists.txt) 目标。运行资源来自 [bin/resources](../bin/resources)，打包时保留该目录内的相对路径。

SaveDeck 分发的 `armsx2_libretro_android.so` 沿用 Libretro 构建，未修改二进制。SHA-256 为 `1ae08d32116fff7582b3771f9636e21bbea20a20f492aee76081aa18f2d0ff04`。nightly 会变动，请按上述提交和摘要核对版本。

## SaveDeck 接入改动

2026-12-22 增加播放器侧的 BIOS 检查、资源安装、共享 EGL 上下文的 OpenGL 选择、启动和即时存档时机处理，以及 `armsx2_upscale` 的 1× 到 4× 设置。记忆卡使用 `pcsx2/memcards/`。用户自行提供 PS2 BIOS 和游戏。

[Armsx2System.java](app/src/main/java/com/savedeck/app/player/Armsx2System.java) 负责 BIOS 和资源。[prepare.sh](tools/armsx2/prepare.sh) 是 SaveDeck 工程使用的原版二进制校验脚本，依赖该工程的 Android SDK 路径与 JNI 宿主源码。

[host.patch](host.patch) 记录 SaveDeck 宿主现有文件的接入改动，包含两个核心共用的注册和启动逻辑。补丁针对 SaveDeck 宿主，不能应用到上游模拟器源码。这里的接入文件依赖 [SaveDeck 播放器](https://github.com/dvai/SaveDeck-Simulator) 及应用环境，单独编译上游核心时无需这些文件。SaveDeck 自有接入代码按 [MIT](LICENSE) 提供，上游的许可和版权声明继续适用。软件不提供任何担保。
