package io.github.aaronateataco.petsandpals.mixin.dreamsmenu;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitlePet;
import io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitleStandIn;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The wolf and the fox by Dreams Menu's campfire. If your pet is one of them, that animal wears
 * your pet's skin and outfit; any other pet takes the wolf's place and the fox stays away.
 */
@Mixin(targets = "dreamsmenu.scene.MenuAnimals", remap = false)
public abstract class MenuAnimalsMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void petsandpals$insteadOfTheAnimals(PoseStack stack, @Coerce Object buffers, @Coerce Object world, float dim, Vector3f eye, CallbackInfo ci) {
        if (TitlePet.renderInstead(this, stack, buffers, world, eye)) ci.cancel();
    }

    @ModifyVariable(method = "draw", at = @At("HEAD"), argsOnly = true, require = 0, remap = false)
    private Identifier petsandpals$skin(Identifier texture) {
        return TitleStandIn.skin(texture);
    }

    @Inject(method = "draw", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void petsandpals$dress(PoseStack stack, @Coerce Object buffers, @Coerce Object world, @Coerce Object animal, ModelPart model,
                                   Identifier texture, float red, float green, float blue, CallbackInfo ci) {
        if (!TitleStandIn.begin(stack, animal, model, texture)) ci.cancel();
    }

    @Inject(method = "draw", at = @At("RETURN"), require = 0, remap = false)
    private void petsandpals$dressed(PoseStack stack, @Coerce Object buffers, @Coerce Object world, @Coerce Object animal, ModelPart model,
                                     Identifier texture, float red, float green, float blue, CallbackInfo ci) {
        TitleStandIn.end(stack, buffers);
    }

    /** What the two do together, or only a wolf or fox would: your pet does something of its own. */
    @Inject(method = {"startWake", "startPounce", "startDive", "startHowl"}, at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void petsandpals$ownIdea(CallbackInfo ci) {
        if (TitlePet.ownIdea(this)) ci.cancel();
    }

    /** You can't pet a fox that isn't there. */
    @Inject(method = "startPet", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void petsandpals$petYourPet(@Coerce Object animal, CallbackInfo ci) {
        if (TitlePet.petInstead(this, animal)) ci.cancel();
    }

    @Inject(method = {"click", "spheres"}, at = @At("HEAD"), require = 0, remap = false)
    private void petsandpals$hideFox(CallbackInfoReturnable<?> cir) {
        TitlePet.hideFox(this, true);
    }

    @Inject(method = {"click", "spheres"}, at = @At("RETURN"), require = 0, remap = false)
    private void petsandpals$showFox(CallbackInfoReturnable<?> cir) {
        TitlePet.hideFox(this, false);
    }
}
