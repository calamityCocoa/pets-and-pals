package io.github.aaronateataco.petsandpals.mixin.dreamsmenu;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitlePet;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dreams Menu's title screen animals: your pet is updated, drawn and clicked together with them.
 * Every hook is optional, so a Dreams Menu update that renames things only means no pet there.
 */
@Mixin(targets = "dreamsmenu.scene.MenuAnimals", remap = false)
public abstract class MenuAnimalsMixin {

    @Inject(method = "update", at = @At("TAIL"), require = 0, remap = false)
    private void petsandpals$update(float seconds, CallbackInfo ci) {
        TitlePet.update(this);
    }

    @Inject(method = "render", at = @At("TAIL"), require = 0, remap = false)
    private void petsandpals$render(PoseStack poseStack, @Coerce Object buffers, @Coerce Object world,
                                    float time, Vector3f eye, CallbackInfo ci) {
        TitlePet.render(this, poseStack, buffers, world, eye);
    }

    @Inject(method = "click", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void petsandpals$click(Vector3f from, Vector3f towards, CallbackInfoReturnable<Boolean> cir) {
        if (TitlePet.click(this, from, towards)) cir.setReturnValue(true);
    }
}
