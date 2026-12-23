package io.github.aaronateataco.petsandpals.mixin.dreamsmenu;

import io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitlePet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dreams Menu's shadow map: once its player is in it, your pet goes in too. */
@Mixin(targets = "dreamsmenu.scene.MenuFx", remap = false)
public abstract class MenuFxMixin {

    @Inject(method = "drawShadowCaster", at = @At("RETURN"), require = 0, remap = false)
    private void petsandpals$shadow(CallbackInfo ci) {
        TitlePet.shadow(this);
    }
}
