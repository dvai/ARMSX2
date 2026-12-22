package com.savedeck.app.player;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** ARMSX2 resolves its files relative to RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY. */
final class Armsx2System {
    static final String BIOS = "pcsx2/bios";
    static final String ASSET = "armsx2-resources.zip";
    static final String REVISION = "cfc31261f047a79147de508d16b574cca1b7b891";

    private Armsx2System() {}

    static boolean ready(File system) {
        File root = new File(system, "pcsx2/resources");
        return new File(root, ".savedeck-" + REVISION).isFile()
                && new File(root, "GameIndex.yaml").length() > 0
                && new File(root, "fonts/Roboto-Regular.ttf").length() > 0
                && new File(root, "shaders/opengl/tfx_fs.glsl").length() > 0;
    }

    // Only unpack the APK asset. Never replace the sibling BIOS, memory cards or settings.
    static void install(File system, InputStream asset) throws IOException {
        File root = new File(system, "pcsx2/resources");
        try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(asset))) {
            unpack(root, zip);
        }
        if (!ready(system)) throw new IOException("Incomplete ARMSX2 resources");
    }

    private static void unpack(File root, ZipInputStream zip) throws IOException {
        Files.createDirectories(root.toPath());
        File marker = new File(root, ".savedeck-" + REVISION);
        Files.deleteIfExists(marker.toPath());
        String prefix = root.getCanonicalPath() + File.separator;
        for (ZipEntry entry; (entry = zip.getNextEntry()) != null;) {
            if (entry.isDirectory()) continue;
            BuiltinCoreManager.checkDownloadInterrupted();
            File target = new File(root, entry.getName());
            if (!target.getCanonicalPath().startsWith(prefix)) throw new IOException("Invalid ARMSX2 resource");
            Files.createDirectories(target.getParentFile().toPath());
            File temp = File.createTempFile("resource-", ".tmp", target.getParentFile());
            try {
                Files.copy(zip, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
                Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } finally {
                temp.delete();
            }
        }
        marker.createNewFile();
    }

    static boolean hasBios(File dir) {
        File[] files = dir.listFiles();
        if (files != null) for (File file : files) if (looksLikeBios(file)) return true;
        return false;
    }

    // Check the 16-byte ROMDIR entries used by PCSX2. The core validates the actual ROM version.
    static boolean looksLikeBios(File file) {
        long size = file.length();
        if (size < 4L * 1024 * 1024 || size > 8L * 1024 * 1024 || !file.isFile()) return false;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(file), 65536))) {
            boolean directory = false;
            for (long pos = 0; pos + 16 <= size; pos += 16) {
                long name = in.readLong();
                in.readLong();
                if (!directory) directory = name >>> 16 == 0x524553455400L; // RESET\0
                else if (name >>> 8 == 0x524f4d56455200L) return true; // ROMVER\0
                else if (name >>> 56 == 0) directory = false;
            }
        } catch (IOException ignored) {}
        return false;
    }
}
