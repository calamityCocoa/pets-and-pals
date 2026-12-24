package io.github.aaronateataco.petsandpals.mixin.client;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 {
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.aaronateataco.petsandpals.rendering.MimicBody;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/**
 * Body language for "any mob" pets (see MimicBody), applied where the mob is turned so its name
 * tag stays level. Older versions do it in MimicDispatcherMixin. Optional: without it the pet
 * only moves less.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class MimicRotationsMixin {

    //? if >=1.21.2 {
    @Inject(at = @At("TAIL"), require = 0,
            method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V")
    private void petsandpals$bodyLanguage(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo ci) {
        MimicBody.applyFacing(state, poseStack);
    }
    //?}
}
