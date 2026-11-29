package de.beachstyles.mod.mixin;

import de.beachstyles.mod.LogoText;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public class PlayerEntityMixin {

    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void beachstyles$addNametagLogo(CallbackInfoReturnable<Text> cir) {
        cir.setReturnValue(LogoText.withLogo(cir.getReturnValue()));
    }
}
