package de.beachstyles.mod.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Copies dropped packs into the Beach Styles pack folder and reports how they were sorted. */
public final class PackImporter {
    private PackImporter() {}

    public record Entry(String name, List<Category> categories, boolean ok, String error) {}

    public static List<Entry> importAll(List<Path> dropped, Path packsDir) {
        List<Entry> out = new ArrayList<>();
        for (Path src : dropped) {
            String name = src.getFileName().toString();
            try {
                Files.createDirectories(packsDir);
                boolean isZip = Files.isRegularFile(src) && name.toLowerCase(Locale.ROOT).endsWith(".zip");
                if (!isZip && !Files.isDirectory(src)) {
                    out.add(new Entry(name, List.of(), false, "not a .zip or folder"));
                    continue;
                }
                Path dest = unique(packsDir, name);
                if (isZip) Files.copy(src, dest, StandardCopyOption.COPY_ATTRIBUTES);
                else copyTree(src, dest);

                PackInfo info = PackScanner.scanOne(dest, dest.getFileName().toString());
                if (info == null || info.isEmpty()) {
                    if (Files.isDirectory(dest)) PackMixer.deleteTree(dest);
                    else Files.deleteIfExists(dest);
                    out.add(new Entry(name, List.of(), false, "no matching textures found"));
                    continue;
                }
                List<Category> cats = new ArrayList<>();
                for (Category c : Category.values()) if (info.has(c)) cats.add(c);
                out.add(new Entry(name, cats, true, null));
            } catch (IOException | RuntimeException e) {
                out.add(new Entry(name, List.of(), false, String.valueOf(e.getMessage())));
            }
        }
        return out;
    }

    private static Path unique(Path dir, String name) {
        Path p = dir.resolve(name);
        if (!Files.exists(p)) return p;
        String base = name, ext = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0 && Files.isRegularFile(p)) {
            base = name.substring(0, dot);
            ext = name.substring(dot);
        }
        for (int i = 2; ; i++) {
            Path q = dir.resolve(base + " (" + i + ")" + ext);
            if (!Files.exists(q)) return q;
        }
    }

    private static void copyTree(Path src, Path dest) throws IOException {
        try (Stream<Path> s = Files.walk(src)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                Path t = dest.resolve(src.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(t);
                else {
                    Files.createDirectories(t.getParent());
                    Files.copy(p, t, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }
}
