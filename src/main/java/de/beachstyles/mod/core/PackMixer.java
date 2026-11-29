package de.beachstyles.mod.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Builds the generated "mix" resource pack (as a folder, so no file lock problems on Windows). */
public final class PackMixer {
    public static final String MCMETA = "{\"pack\":{\"description\":\"Beach Styles - automatically generated mix\","
            + "\"min_format\":75,\"max_format\":75}}";

    private PackMixer() {}

    /**
     * @param target    folder of the generated pack (is wiped and recreated)
     * @param selection chosen pack id per category (missing = vanilla)
     * @param icon      optional pack.png content stream
     * @return number of copied files
     */
    public static int build(Path target, List<PackInfo> packs, Map<Category, String> selection, InputStream icon)
            throws IOException {
        deleteTree(target);
        Files.createDirectories(target);
        Files.write(target.resolve("pack.mcmeta"), MCMETA.getBytes(StandardCharsets.UTF_8));
        if (icon != null) {
            try (InputStream in = icon) {
                Files.copy(in, target.resolve("pack.png"));
            }
        }
        int copied = 0;
        for (Map.Entry<Category, String> e : selection.entrySet()) {
            PackInfo pack = find(packs, e.getValue());
            if (pack == null) continue;
            copied += pack.copyCategoryTo(e.getKey(), target);
        }
        return copied;
    }

    private static PackInfo find(List<PackInfo> packs, String id) {
        for (PackInfo p : packs) if (p.id.equals(id)) return p;
        return null;
    }

    public static void deleteTree(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (Stream<Path> s = Files.walk(dir)) {
            for (Path p : (Iterable<Path>) s.sorted(Comparator.reverseOrder())::iterator) Files.delete(p);
        }
    }
}
