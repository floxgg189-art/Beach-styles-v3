package de.beachstyles.mod.core;

import java.util.regex.Pattern;

/** Style categories. Every texture file of a pack is sorted into at most one of them. */
public enum Category {
    CRYSTALS("crystals"),
    ANCHORS("anchors"),
    ARMOR("armor"),
    GLINT("glint"),
    OBSIDIAN("obsidian"),
    FIRE("fire"),
    ANCIENT_DEBRIS("ancient_debris");

    public static final String ROOT = "assets/minecraft/";

    private static final Pattern FIRE_NAME = Pattern.compile(
            "^(soul_)?fire$|^(soul_)?fire_\\d+$|^(soul_)?fire_(floor|side|side_alt|up|up_alt)\\d*$|^(soul_)?campfire_fire$");
    private static final Pattern ARMOR_NAME = Pattern.compile(
            "^(.*_)?(helmet|chestplate|leggings|boots|horse_armor|wolf_armor)(_overlay)?$|^elytra(_broken)?$");

    public final String key;

    Category(String key) {
        this.key = key;
    }

    /**
     * @param path normalized path starting with "assets/minecraft/"
     * @return the category the file belongs to, or null if it is not relevant
     */
    public static Category classify(String path) {
        if (!path.startsWith(ROOT)) return null;
        String rest = path.substring(ROOT.length());
        if (!(rest.startsWith("textures/") || rest.startsWith("models/") || rest.startsWith("blockstates/")
                || rest.startsWith("items/") || rest.startsWith("equipment/"))) return null;
        String base = baseName(rest);

        if (rest.contains("respawn_anchor")) return ANCHORS;
        if (rest.contains("end_crystal")) return CRYSTALS;
        if (rest.contains("ancient_debris")) return ANCIENT_DEBRIS;
        if (rest.startsWith("textures/misc/") && base.contains("glint")) return GLINT;
        if (base.contains("obsidian")) return OBSIDIAN;
        if (!rest.startsWith("textures/item/") && !rest.startsWith("models/item/") && !rest.startsWith("items/")
                && FIRE_NAME.matcher(base).matches()) return FIRE;
        if (rest.contains("textures/entity/equipment/") || rest.contains("textures/models/armor/")
                || rest.startsWith("equipment/") || rest.startsWith("textures/trims/")
                || ARMOR_NAME.matcher(base).matches()) return ARMOR;
        return null;
    }

    /** File name without folders, without ".mcmeta" and without the extension. */
    static String baseName(String path) {
        String n = path.substring(path.lastIndexOf('/') + 1);
        if (n.endsWith(".mcmeta")) n = n.substring(0, n.length() - 7);
        int dot = n.lastIndexOf('.');
        return dot > 0 ? n.substring(0, dot) : n;
    }
}
