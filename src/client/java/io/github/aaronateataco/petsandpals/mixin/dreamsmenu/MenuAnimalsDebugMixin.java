package io.github.aaronateataco.petsandpals.mixin.dreamsmenu;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitlePet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dreamsmenu.scene.MenuAnimals", remap = false)
public abstract class MenuAnimalsDebugMixin {
    @Inject(method = "render", at = @At("HEAD"), require = 0, remap = false)
    private void petsandpals$debug(PoseStack stack, @Coerce Object buffers, @Coerce Object world, float time, org.joml.Vector3f eye, CallbackInfo ci) {
        TitlePet.debug("MenuAnimals", stack, buffers);
    }
}
