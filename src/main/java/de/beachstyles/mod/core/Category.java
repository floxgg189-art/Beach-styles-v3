package de.beachstyles.mod.core;

public enum Category {
    ALL("Alle Packs"),
    SWORD("Schwerter"),
    PICKAXE("Spitzhacken"),
    AXE("Äxte"),
    MACE("Streitkolben"),
    ARMOR("Rüstung"),
    SHIELD("Schild"),
    TOTEM("Totems"),
    CRYSTAL("Kristalle"),
    ANCHOR("Anker"),
    ANCIENT_DEBRIS("Ancient Debris"),
    GLINT("Glint"),
    OBSIDIAN("Obsidian"),
    DEEPSLATE("Deepslate"),
    STONE("Stein & Erze"),
    GLOWSTONE("Glowstone"),
    FIRE("Feuer"),
    COBWEB("Spinnennetze"),
    PEARL("Enderperlen"),
    GAP("Goldene Äpfel"),
    XP_BOTTLE("XP-Flaschen"),
    WIND_CHARGE("Windkugeln"),
    RAILS("Schienen"),
    TNT_CART("TNT-Loren"),
    ELYTRA("Elytra"),
    HOTBAR("Hotbar"),
    GUI("Inventar & GUI"),
    SKY("Himmel"),
    OTHER("Sonstiges");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
