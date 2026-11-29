package de.beachstyles.mod;

import de.beachstyles.mod.client.BeachStylesScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class BeachStylesClient implements ClientModInitializer {
    public static final String MOD_ID = "beachstyles";

    private static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        PackLibrary.refresh();

        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.beachstyles.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_B,
                KeyBinding.Category.create(Identifier.of(MOD_ID, "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new BeachStylesScreen(null));
            }
        });

        // small button on the title screen and the pause menu
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof TitleScreen || screen instanceof GameMenuScreen) {
                ButtonWidget b = ButtonWidget.builder(Text.translatable("beachstyles.open"),
                        btn -> client.setScreen(new BeachStylesScreen(screen)))
                        .dimensions(6, 6, 96, 20).build();
                Screens.getButtons(screen).add(b);
            }
        });
    }
}
