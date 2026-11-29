package de.beachstyles.mod;

import de.beachstyles.mod.core.Category;
import de.beachstyles.mod.core.PackInfo;
import de.beachstyles.mod.core.PackScanner;

import java.util.ArrayList;
import java.util.List;

/** Cached list of all known packs. */
public final class PackLibrary {
    public static final String MIX_FOLDER = "BeachStyles Mix";

    private static volatile List<PackInfo> packs = List.of();

    private PackLibrary() {}

    public static List<PackInfo> packs() {
        return packs;
    }

    public static synchronized void refresh() {
        List<PackInfo> all = new ArrayList<>(PackScanner.scanDirectory(BeachConfig.packsDir(), "", MIX_FOLDER));
        if (BeachConfig.scanResourcepacksFolder()) {
            all.addAll(PackScanner.scanDirectory(BeachConfig.resourcePacksDir(), "resourcepacks/", MIX_FOLDER));
        }
        packs = all;
    }

    public static List<PackInfo> forCategory(Category c) {
        List<PackInfo> out = new ArrayList<>();
        for (PackInfo p : packs) if (p.has(c)) out.add(p);
        return out;
    }
}
