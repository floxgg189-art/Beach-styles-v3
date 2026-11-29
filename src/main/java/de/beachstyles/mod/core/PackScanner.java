package de.beachstyles.mod.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class PackScanner {

    private static final Identifier DEFAULT_ICON = Identifier.of("beachstyles", "textures/gui/logo.png");

    public static List<PackInfo> scanResourcePacks() {
        List<PackInfo> result = new ArrayList<>();
        Path rpDir = MinecraftClient.getInstance().getResourcePackDir();

        if (!Files.exists(rpDir)) return result;

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(rpDir)) {
            for (Path path : stream) {
                String fileName = path.getFileName().toString();
                if (fileName.startsWith("beachstyles_mix")) continue;

                if (Files.isDirectory(path) && Files.exists(path.resolve("pack.mcmeta"))) {
                    result.add(scanDirectoryPack(path));
                } else if (fileName.toLowerCase().endsWith(".zip")) {
                    PackInfo info = scanZipPack(path);
                    if (info != null) result.add(info);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        result.sort(Comparator.comparing(PackInfo::displayName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    private static PackInfo scanDirectoryPack(Path dir) {
        String name = dir.getFileName().toString();
        String id = sanitizeId(name);
        Set<Category> categories = EnumSet.noneOf(Category.class);
        categories.add(Category.ALL);

        try (var walk = Files.walk(dir)) {
            walk.filter(Files::isRegularFile).forEach(p -> {
                String rel = dir.relativize(p).toString().replace('\\', '/').toLowerCase();
                detectCategory(rel, categories);
            });
        } catch (Exception ignored) {}

        if (categories.size() == 1) categories.add(Category.OTHER);
        Identifier icon = registerIcon(id, dir.resolve("pack.png"));
        return new PackInfo(id, name, dir, true, categories, icon);
    }

    private static PackInfo scanZipPack(Path zipPath) {
        String rawName = zipPath.getFileName().toString();
        String name = rawName.substring(0, rawName.length() - 4);
        String id = sanitizeId(name);
        Set<Category> categories = EnumSet.noneOf(Category.class);
        categories.add(Category.ALL);
        boolean hasMcmeta = false;
        Identifier icon = DEFAULT_ICON;

        try (ZipFile zip = new ZipFile(zipPath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String entryName = entry.getName().toLowerCase();
                if (entryName.equals("pack.mcmeta")) hasMcmeta = true;
                if (entryName.equals("pack.png")) {
                    try (InputStream in = zip.getInputStream(entry)) {
                        icon = registerIconStream(id, in);
                    }
                }
                detectCategory(entryName, categories);
            }
        } catch (Exception e) {
            return null;
        }

        if (!hasMcmeta) return null;
        if (categories.size() == 1) categories.add(Category.OTHER);
        return new PackInfo(id, name, zipPath, false, categories, icon);
    }

    public static void detectCategory(String path, Set<Category> out) {
        if (!path.startsWith("assets/minecraft/textures/")) return;

        if (path.contains("_sword")) out.add(Category.SWORD);
        if (path.contains("_pickaxe")) out.add(Category.PICKAXE);
        if (path.contains("_axe")) out.add(Category.AXE);
        if (path.contains("mace")) out.add(Category.MACE);
        if (path.contains("/armor/") || path.contains("/equipment/") || path.contains("_helmet") || path.contains("_chestplate") || path.contains("_leggings") || path.contains("_boots")) {
            out.add(Category.ARMOR);
        }
        if (path.contains("shield")) out.add(Category.SHIELD);
        if (path.contains("totem_of_undying")) out.add(Category.TOTEM);
        if (path.contains("end_crystal")) out.add(Category.CRYSTAL);
        if (path.contains("respawn_anchor")) out.add(Category.ANCHOR);
        if (path.contains("ancient_debris")) out.add(Category.ANCIENT_DEBRIS);
        if (path.contains("enchanted_glint")) out.add(Category.GLINT);
        if (path.contains("obsidian")) out.add(Category.OBSIDIAN);
        if (path.contains("deepslate")) out.add(Category.DEEPSLATE);
        if (path.contains("/block/stone") || path.contains("_ore")) out.add(Category.STONE);
        if (path.contains("glowstone")) out.add(Category.GLOWSTONE);
        if (path.contains("/fire_")) out.add(Category.FIRE);
        if (path.contains("cobweb")) out.add(Category.COBWEB);
        if (path.contains("ender_pearl")) out.add(Category.PEARL);
        if (path.contains("golden_apple")) out.add(Category.GAP);
        if (path.contains("experience_bottle")) out.add(Category.XP_BOTTLE);
        if (path.contains("wind_charge")) out.add(Category.WIND_CHARGE);
        if (path.contains("rail")) out.add(Category.RAILS);
        if (path.contains("tnt_minecart")) out.add(Category.TNT_CART);
        if (path.contains("elytra")) out.add(Category.ELYTRA);
        if (path.contains("hotbar") || path.contains("widgets")) out.add(Category.HOTBAR);
        if (path.contains("/gui/")) out.add(Category.GUI);
        if (path.contains("/environment/") || path.contains("sky")) out.add(Category.SKY);
    }

    private static Identifier registerIcon(String id, Path pngPath) {
        if (!Files.exists(pngPath)) return DEFAULT_ICON;
        try (InputStream in = Files.newInputStream(pngPath)) {
            return registerIconStream(id, in);
        } catch (Exception e) {
            return DEFAULT_ICON;
        }
    }

    private static Identifier registerIconStream(String id, InputStream in) {
        try {
            NativeImage img = NativeImage.read(in);
            Identifier texId = Identifier.of("beachstyles", "pack_thumb/" + id);
            MinecraftClient.getInstance().getTextureManager().registerTexture(texId, new NativeImageBackedTexture(() -> id, img));
            return texId;
        } catch (Exception e) {
            return DEFAULT_ICON;
        }
    }

    private static String sanitizeId(String raw) {
        return raw.toLowerCase().replaceAll("[^a-z0-9_]", "_");
    }
}
