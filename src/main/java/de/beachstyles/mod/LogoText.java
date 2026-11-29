package de.beachstyles.mod;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;

import java.util.UUID;

/** The logo glyph (custom font beachstyles:logo) that is shown left of your own name. */
public final class LogoText {
    private static final String JSON =
            "{\"text\":\"\\uE000\",\"font\":\"beachstyles:logo\",\"color\":\"white\"}";
    private static Text logo;

    private LogoText() {}

    private static Text logo() {
        if (logo == null) {
            Text parsed = null;
            try {
                parsed = TextCodecs.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(JSON)).result().orElse(null);
            } catch (RuntimeException ignored) {
            }
            logo = parsed != null ? parsed : Text.empty();
        }
        return logo;
    }

    public static boolean isLocalPlayer(UUID uuid) {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc != null && mc.player != null && mc.player.getUuid().equals(uuid);
    }

    public static Text withLogo(Text name) {
        if (!BeachConfig.showLogo()) return name;
        return Text.empty().append(logo()).append(Text.literal(" ")).append(name);
    }
}
