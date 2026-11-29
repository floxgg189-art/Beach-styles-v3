package de.beachstyles.mod;

import de.beachstyles.mod.core.Category;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Properties;

/** Stores which pack is selected per category. File: config/beachstyles/settings.properties */
public final class BeachConfig {
    private static final Properties PROPS = new Properties();
    private static boolean loaded;

    private BeachConfig() {}

    public static Path dir() {
        return FabricLoader.getInstance().getConfigDir().resolve("beachstyles");
    }

    public static Path packsDir() {
        return dir().resolve("packs");
    }

    public static Path resourcePacksDir() {
        return FabricLoader.getInstance().getGameDir().resolve("resourcepacks");
    }

    private static Path file() {
        return dir().resolve("settings.properties");
    }

    private static synchronized void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        try {
            Files.createDirectories(packsDir());
            if (Files.exists(file())) {
                try (InputStream in = Files.newInputStream(file())) {
                    PROPS.load(in);
                }
            }
        } catch (IOException ignored) {
        }
    }

    private static synchronized void save() {
        try {
            Files.createDirectories(dir());
            try (OutputStream out = Files.newOutputStream(file())) {
                PROPS.store(out, "Beach Styles");
            }
        } catch (IOException ignored) {
        }
    }

    public static synchronized String get(Category c) {
        ensureLoaded();
        return PROPS.getProperty("sel." + c.key);
    }

    public static synchronized void set(Category c, String packIdOrNull) {
        ensureLoaded();
        if (packIdOrNull == null) PROPS.remove("sel." + c.key);
        else PROPS.setProperty("sel." + c.key, packIdOrNull);
        save();
    }

    public static synchronized void resetAll() {
        ensureLoaded();
        for (Category c : Category.values()) PROPS.remove("sel." + c.key);
        save();
    }

    public static synchronized Map<Category, String> selection() {
        ensureLoaded();
        Map<Category, String> m = new EnumMap<>(Category.class);
        for (Category c : Category.values()) {
            String v = PROPS.getProperty("sel." + c.key);
            if (v != null) m.put(c, v);
        }
        return m;
    }

    public static synchronized boolean showLogo() {
        ensureLoaded();
        return Boolean.parseBoolean(PROPS.getProperty("showLogo", "true"));
    }

    public static synchronized void setShowLogo(boolean v) {
        ensureLoaded();
        PROPS.setProperty("showLogo", Boolean.toString(v));
        save();
    }

    public static synchronized boolean scanResourcepacksFolder() {
        ensureLoaded();
        return Boolean.parseBoolean(PROPS.getProperty("scanResourcepacksFolder", "true"));
    }
}
