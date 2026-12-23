package io.github.aaronateataco.petsandpals.mixin.dreamsmenu;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitlePet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dreamsmenu.scene.MenuPlayer", remap = false)
public abstract class MenuPlayerDebugMixin {
    @Inject(method = "render", at = @At("HEAD"), require = 0, remap = false)
    private void petsandpals$debug(PoseStack stack, @Coerce Object buffers, @Coerce Object world, @Coerce Object camera, float time, CallbackInfo ci) {
        TitlePet.debug("MenuPlayer", stack, buffers);
    }
}
