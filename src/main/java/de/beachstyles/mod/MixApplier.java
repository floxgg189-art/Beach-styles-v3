package de.beachstyles.mod;

import de.beachstyles.mod.core.PackMixer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackManager;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Builds the mix pack and makes the game load it. */
public final class MixApplier {
    private static final String PACK_ID = "file/" + PackLibrary.MIX_FOLDER;

    private MixApplier() {}

    /** Runs off the render thread: writes the generated pack folder. */
    public static int build() throws IOException {
        Path target = BeachConfig.resourcePacksDir().resolve(PackLibrary.MIX_FOLDER);
        InputStream icon = MixApplier.class.getResourceAsStream("/assets/beachstyles/pack_icon.png");
        return PackMixer.build(target, PackLibrary.packs(), BeachConfig.selection(), icon);
    }

    /** Must run on the client thread. Enables the mix pack on top of all other packs and reloads. */
    public static boolean enableAndReload(MinecraftClient mc) {
        ResourcePackManager manager = mc.getResourcePackManager();
        manager.scanPacks();
        if (manager.getProfile(PACK_ID) == null) return false;

        List<String> before = new ArrayList<>(manager.getEnabledIds());
        List<String> after = new ArrayList<>(before);
        after.remove(PACK_ID);
        after.add(PACK_ID); // last entry = highest priority
        manager.setEnabledProfiles(after);

        if (!after.equals(before)) {
            mc.options.refreshResourcePacks(manager); // saves options and reloads
        } else {
            mc.reloadResources();
        }
        return true;
    }
}
