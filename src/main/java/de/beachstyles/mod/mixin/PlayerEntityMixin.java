package de.beachstyles.mod.mixin;

import de.beachstyles.mod.LogoText;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Puts the logo left of your own name (nametag, chat in singleplayer, ...). */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void beachstyles$logo(CallbackInfoReturnable<Text> cir) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (LogoText.isLocalPlayer(self.getUuid())) {
            cir.setReturnValue(LogoText.withLogo(cir.getReturnValue()));
        }
    }
}
