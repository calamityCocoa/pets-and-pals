package io.github.aaronateataco.petsandpals.mixin.client;

import net.minecraft.client.renderer.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Share my pet: while a friend's pet is read into a render state, renderers that look up the
 * skin in this player's config see the friend's choice instead (PetShare swaps it back right
 * after). Only from 1.21.2, where renderers have createRenderState and sharing exists; the
 * injections are optional so older versions, which have neither, load fine.
 * The same moment is when an "any mob" pet's body language is read (see MimicBody).
 */
@Mixin(EntityRenderer.class)
public abstract class FriendSkinMixin {

    @Inject(at = @At("HEAD"), require = 0,
            method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;")
    @SuppressWarnings("rawtypes")
    private void petsandpals$friendSkinStart(net.minecraft.world.entity.Entity entity, float partialTick, CallbackInfoReturnable cir) {
        //? if >=1.21.2 {
        io.github.aaronateataco.petsandpals.share.PetShare.beginEntity(entity);
        //?}
    }

    @Inject(at = @At("RETURN"), require = 0,
            method = "createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;")
    @SuppressWarnings("rawtypes")
    private void petsandpals$friendSkinEnd(net.minecraft.world.entity.Entity entity, float partialTick, CallbackInfoReturnable cir) {
        //? if >=1.21.2 {
        io.github.aaronateataco.petsandpals.share.PetShare.end();
        io.github.aaronateataco.petsandpals.rendering.MimicBody.remember(entity, partialTick, cir.getReturnValue());
        //?}
    }
}
