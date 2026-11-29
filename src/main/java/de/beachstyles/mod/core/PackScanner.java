package de.beachstyles.mod.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Reads texture packs and sorts their files into categories. */
public final class PackScanner {
    private PackScanner() {}

    /**
     * Scans one directory for packs.
     *
     * @param idPrefix prefix for the pack ids (to keep ids from different folders apart)
     * @param ignore   file/folder name to skip (our own generated mix pack)
     */
    public static List<PackInfo> scanDirectory(Path dir, String idPrefix, String ignore) {
        List<PackInfo> result = new ArrayList<>();
        if (!Files.isDirectory(dir)) return result;
        List<Path> children = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir)) {
            s.forEach(children::add);
        } catch (IOException e) {
            return result;
        }
        Collections.sort(children, (a, b) -> a.getFileName().toString().compareToIgnoreCase(b.getFileName().toString()));
        for (Path p : children) {
            String name = p.getFileName().toString();
            if (name.startsWith(".") || name.equals(ignore)) continue;
            PackInfo info = scanOne(p, idPrefix + name);
            if (info != null && !info.isEmpty()) result.add(info);
        }
        return result;
    }

    /** Scans a single zip or folder. Returns null if it is neither or unreadable. */
    public static PackInfo scanOne(Path p, String id) {
        String name = p.getFileName().toString();
        try {
            if (Files.isRegularFile(p) && name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
                PackInfo info = new PackInfo(id, name.substring(0, name.length() - 4), p, true);
                try (ZipFile zf = new ZipFile(p.toFile())) {
                    Enumeration<? extends ZipEntry> en = zf.entries();
                    while (en.hasMoreElements()) {
                        ZipEntry e = en.nextElement();
                        if (e.isDirectory()) continue;
                        register(info, e.getName());
                    }
                }
                return info;
            }
            if (Files.isDirectory(p)) {
                PackInfo info = new PackInfo(id, name, p, false);
                try (Stream<Path> s = Files.walk(p)) {
                    s.filter(Files::isRegularFile).forEach(f -> {
                        String rel = p.relativize(f).toString().replace('\\', '/');
                        register(info, rel);
                    });
                }
                return info;
            }
        } catch (IOException | RuntimeException e) {
            // unreadable / broken pack: ignore it
        }
        return null;
    }

    private static void register(PackInfo info, String original) {
        String name = original.replace('\\', '/');
        int i = name.indexOf(Category.ROOT);
        // accept packs that sit inside one extra root folder, but never match "xassets/minecraft/"
        while (i > 0 && name.charAt(i - 1) != '/') i = name.indexOf(Category.ROOT, i + 1);
        if (i < 0) return;
        String normalized = name.substring(i);
        Category c = Category.classify(normalized);
        if (c != null) info.add(c, normalized, original);
    }
}
