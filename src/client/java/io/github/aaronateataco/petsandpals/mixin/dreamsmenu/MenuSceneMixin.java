package io.github.aaronateataco.petsandpals.mixin.dreamsmenu;

import io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitlePet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dreams Menu's title screen: your pet is drawn whenever the scene draws its animals (also into
 * its shadow map), and clicked before them. The hooks are optional, so a Dreams Menu update that
 * renames things only means no pet there.
 */
@Mixin(targets = "dreamsmenu.scene.MenuScene", remap = false)
public abstract class MenuSceneMixin {

    @Inject(method = "renderAnimals", at = @At("HEAD"), require = 0, remap = false)
    private void petsandpals$render(@Coerce Object buffers, CallbackInfo ci) {
        TitlePet.render(this, buffers);
    }

    @Inject(method = "clickScene", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void petsandpals$click(double mouseX, double mouseY, int width, int height, CallbackInfoReturnable<Boolean> cir) {
        if (TitlePet.click(this, mouseX, mouseY, width, height)) cir.setReturnValue(true);
    }
}
