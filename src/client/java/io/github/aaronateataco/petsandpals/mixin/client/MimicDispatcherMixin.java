package io.github.aaronateataco.petsandpals.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.aaronateataco.petsandpals.rendering.MimicBody;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Body language for "any mob" pets whose renderer isn't built on LivingEntityRenderer (GeckoLib
 * mobs, the ender dragon), and for every mob on versions without render states. Only the mob's
 * own drawing is posed, not its shadow. Optional: without it the pet only moves less.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class MimicDispatcherMixin {

    //? if >=26.1 {
    @WrapOperation(method = "submit", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"))
    //?} else if >=1.21.2 {
    /*@WrapOperation(method = "submit", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V"))
    *///?} else {
    /*@WrapOperation(method = "render", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    *///?}
    @SuppressWarnings("rawtypes")
    //? if >=1.21.2 {
    private void petsandpals$bodyLanguage(EntityRenderer renderer, net.minecraft.client.renderer.entity.state.EntityRenderState state,
                                          PoseStack poseStack, net.minecraft.client.renderer.SubmitNodeCollector collector,
                                          net.minecraft.client.renderer.state.level.CameraRenderState camera, Operation<Void> original) {
        // the others are posed by MimicRotationsMixin
        boolean outside = !(renderer instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer);
        if (outside) poseStack.pushPose();
        if (outside) MimicBody.apply(state, poseStack);
        original.call(renderer, state, poseStack, collector, camera);
        if (outside) poseStack.popPose();
    }
    //?} else {
    /*private void petsandpals$bodyLanguage(EntityRenderer renderer, net.minecraft.world.entity.Entity entity, float yaw, float partialTick,
                                          PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                                          Operation<Void> original) {
        poseStack.pushPose();
        MimicBody.apply(entity, partialTick, poseStack);
        original.call(renderer, entity, yaw, partialTick, poseStack, buffers, light);
        poseStack.popPose();
    }
    *///?}
}
