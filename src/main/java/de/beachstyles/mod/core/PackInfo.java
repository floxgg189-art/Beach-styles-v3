package de.beachstyles.mod.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** A texture pack (zip or folder) and the files it contains for each category. */
public final class PackInfo {
    /** Stable id used in the config (file name, prefixed when it comes from the resourcepacks folder). */
    public final String id;
    public final String displayName;
    public final Path path;
    public final boolean zip;
    /** category -> (normalized path -> original zip entry name / relative path) */
    public final EnumMap<Category, Map<String, String>> files = new EnumMap<>(Category.class);

    public PackInfo(String id, String displayName, Path path, boolean zip) {
        this.id = id;
        this.displayName = displayName;
        this.path = path;
        this.zip = zip;
    }

    void add(Category c, String normalized, String original) {
        files.computeIfAbsent(c, k -> new LinkedHashMap<>()).put(normalized, original);
    }

    public int count(Category c) {
        Map<String, String> m = files.get(c);
        return m == null ? 0 : m.size();
    }

    public boolean has(Category c) {
        return count(c) > 0;
    }

    public boolean isEmpty() {
        return files.isEmpty();
    }

    /** Copies all files of one category into the target pack folder. Returns the number of copied files. */
    public int copyCategoryTo(Category c, Path target) throws IOException {
        Map<String, String> map = files.get(c);
        if (map == null) return 0;
        Path root = target.toAbsolutePath().normalize();
        int n = 0;
        if (zip) {
            try (ZipFile zf = new ZipFile(path.toFile())) {
                for (Map.Entry<String, String> e : map.entrySet()) {
                    ZipEntry ze = zf.getEntry(e.getValue());
                    if (ze == null) continue;
                    Path out = safeResolve(root, e.getKey());
                    if (out == null) continue;
                    Files.createDirectories(out.getParent());
                    try (InputStream in = zf.getInputStream(ze)) {
                        Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
                    }
                    n++;
                }
            }
        } else {
            for (Map.Entry<String, String> e : map.entrySet()) {
                Path src = path.resolve(e.getValue());
                Path out = safeResolve(root, e.getKey());
                if (out == null || !Files.isRegularFile(src)) continue;
                Files.createDirectories(out.getParent());
                Files.copy(src, out, StandardCopyOption.REPLACE_EXISTING);
                n++;
            }
        }
        return n;
    }

    private static Path safeResolve(Path root, String rel) {
        Path p = root.resolve(rel).normalize();
        return p.startsWith(root) ? p : null; // zip-slip guard
    }
}
