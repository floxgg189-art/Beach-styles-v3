package de.beachstyles.mod.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Picks a representative texture per pack+category and loads its thumbnail in the background. */
public final class Preview {
    private static final String B = Category.ROOT + "textures/";

    private static final Map<Category, List<String>> PREFERRED = Map.of(
            Category.CRYSTALS, List.of(B + "item/end_crystal.png", B + "entity/end_crystal/end_crystal.png"),
            Category.ANCHORS, List.of(B + "block/respawn_anchor_top.png", B + "block/respawn_anchor_side0.png",
                    B + "block/respawn_anchor_top_off.png"),
            Category.ARMOR, List.of(B + "item/netherite_chestplate.png", B + "item/diamond_chestplate.png",
                    B + "item/netherite_helmet.png", B + "item/diamond_helmet.png"),
            Category.GLINT, List.of(B + "misc/enchanted_glint_item.png", B + "misc/enchanted_glint_armor.png",
                    B + "misc/enchanted_glint_entity.png"),
            Category.OBSIDIAN, List.of(B + "block/obsidian.png", B + "block/crying_obsidian.png"),
            Category.FIRE, List.of(B + "block/fire_0.png", B + "block/fire_1.png", B + "block/soul_fire_0.png"),
            Category.ANCIENT_DEBRIS, List.of(B + "block/ancient_debris_side.png", B + "block/ancient_debris_top.png"));

    private static final ExecutorService POOL = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "beachstyles-preview");
        t.setDaemon(true);
        return t;
    });
    private static final Map<String, CompletableFuture<Thumb>> CACHE = new ConcurrentHashMap<>();

    private Preview() {}

    /** @return the thumbnail, or null while it is still loading / if the pack has no usable image */
    public static Thumb get(PackInfo pack, Category c, int maxG) {
        String key = pack.id + "|" + c.key + "|" + maxG;
        CompletableFuture<Thumb> f = CACHE.computeIfAbsent(key,
                k -> CompletableFuture.supplyAsync(() -> load(pack, c, maxG), POOL));
        return f.isDone() ? f.getNow(null) : null;
    }

    public static void clearCache() {
        CACHE.clear();
    }

    /** Normalized path of the texture used as preview, or null. */
    public static String pick(PackInfo pack, Category c) {
        Map<String, String> files = pack.files.get(c);
        if (files == null) return null;
        for (String p : PREFERRED.get(c)) if (files.containsKey(p)) return p;
        String best = null;
        for (String p : files.keySet()) {
            if (!p.endsWith(".png") || !p.startsWith(B)) continue;
            if (best == null || p.compareTo(best) < 0) best = p; // stable choice
        }
        if (best != null && c == Category.ARMOR) { // nicer: any chestplate icon
            for (String p : files.keySet()) if (p.endsWith("_chestplate.png") && p.startsWith(B + "item/")) return p;
        }
        return best;
    }

    private static Thumb load(PackInfo pack, Category c, int maxG) {
        String norm = pick(pack, c);
        if (norm == null) return null;
        String orig = pack.files.get(c).get(norm);
        try {
            byte[] data;
            if (pack.zip) {
                try (ZipFile zf = new ZipFile(pack.path.toFile())) {
                    ZipEntry e = zf.getEntry(orig);
                    if (e == null) return null;
                    try (InputStream in = zf.getInputStream(e)) {
                        data = in.readAllBytes();
                    }
                }
            } else {
                data = Files.readAllBytes(pack.path.resolve(orig));
            }
            return Thumb.load(data, maxG);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }
}
