package de.beachstyles.mod.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackManager;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public class PackMixer {

    public static final String MIX_FILE_NAME = "beachstyles_mix.zip";

    public static void applyMix(Map<Category, PackInfo> selectedByCategory) {
        MinecraftClient client = MinecraftClient.getInstance();
        Path rpDir = client.getResourcePackDir();
        Path outZip = rpDir.resolve(MIX_FILE_NAME);

        Set<String> writtenEntries = new HashSet<>();

        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(outZip))) {
            zos.putNextEntry(new ZipEntry("pack.mcmeta"));
            String mcmeta = "{\"pack\":{\"pack_format\":46,\"description\":\"Beach Styles Mix\"}}";
            zos.write(mcmeta.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
            writtenEntries.add("pack.mcmeta");

            for (Map.Entry<Category, PackInfo> entry : selectedByCategory.entrySet()) {
                Category cat = entry.getKey();
                PackInfo pack = entry.getValue();
                if (pack == null) continue;

                copyMatchingAssets(pack, cat, zos, writtenEntries);
            }
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }

        ResourcePackManager manager = client.getResourcePackManager();
        manager.scanPacks();
        String profileId = "file/" + MIX_FILE_NAME;

        List<String> enabled = new ArrayList<>(manager.getEnabledIds());
        enabled.remove(profileId);
        enabled.add(profileId);
        manager.setEnabledProfiles(enabled);

        client.options.refreshResourcePacks(manager);
    }

    private static void copyMatchingAssets(PackInfo pack, Category cat, ZipOutputStream zos, Set<String> written) throws IOException {
        if (pack.isDirectory()) {
            Path root = pack.sourcePath();
            try (var walk = Files.walk(root)) {
                walk.filter(Files::isRegularFile).forEach(file -> {
                    String rel = root.relativize(file).toString().replace('\\', '/');
                    if (matchesCategory(rel, cat) && written.add(rel)) {
                        try {
                            zos.putNextEntry(new ZipEntry(rel));
                            Files.copy(file, zos);
                            zos.closeEntry();
                        } catch (IOException ignored) {}
                    }
                });
            }
        } else {
            try (ZipFile zip = new ZipFile(pack.sourcePath().toFile())) {
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry ze = entries.nextElement();
                    if (ze.isDirectory()) continue;
                    String name = ze.getName();
                    if (matchesCategory(name, cat) && written.add(name)) {
                        zos.putNextEntry(new ZipEntry(name));
                        try (InputStream in = zip.getInputStream(ze)) {
                            in.transferTo(zos);
                        }
                        zos.closeEntry();
                    }
                }
            }
        }
    }

    private static boolean matchesCategory(String path, Category cat) {
        String lower = path.toLowerCase();
        if (!lower.startsWith("assets/")) return false;
        if (cat == Category.ALL || cat == Category.OTHER) return true;

        Set<Category> detected = EnumSet.noneOf(Category.class);
        PackScanner.detectCategory(lower, detected);
        return detected.contains(cat);
    }
}
