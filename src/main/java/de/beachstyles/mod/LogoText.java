package de.beachstyles.mod;

import net.minecraft.text.MutableText;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class LogoText {

    private static final Identifier LOGO_FONT = Identifier.of("beachstyles", "logo");

    public static Text withLogo(Text originalName) {
        if (originalName == null) return Text.empty();
        if (originalName.getString().contains("\uE001")) return originalName;

        MutableText badge = Text.literal("\uE001 ")
            .styled(style -> style.withFont(new StyleSpriteSource.Font(LOGO_FONT)).withColor(0xFFFFFF));

        return Text.empty().append(badge).append(originalName);
    }
}
