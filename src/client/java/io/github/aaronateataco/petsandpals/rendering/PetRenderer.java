package io.github.aaronateataco.petsandpals.rendering;

import io.github.aaronateataco.petsandpals.compat.ViaFabricPlusCompat;
import io.github.aaronateataco.petsandpals.outfit.HeadFit;
import io.github.aaronateataco.petsandpals.outfit.Outfit;
import io.github.aaronateataco.petsandpals.outfit.Wardrobe;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * Used as a shared piece of code across all of the renderers. The main point of this class
 * is to provide a {@code state.isUpsideDown} check for all mobs.
 */
public abstract class PetRenderer<D extends Mob, U extends LivingEntityRenderState, K extends EntityModel<? super U>> extends MobRenderer<@NotNull D, @NotNull U, @NotNull K> {
    /** Each state's body language for the frame it was read in (states may be reused or new per frame). */
    private final java.util.Map<Object, BodyPose> bodyPoses = new java.util.WeakHashMap<>();
    /** What the pet behind each state wears; states of undressed pets aren't in here. */
    private final java.util.Map<Object, OutfitLayer.Worn> outfits = new java.util.WeakHashMap<>();

    public PetRenderer(EntityRendererProvider.Context context, K model, float shadow) {
        super(context, model, shadow);
        this.addLayer(new OutfitLayer<U, K>(this, this.outfits::get));
    }

    // pets don't cast a shadow - the constant reposition/teleport-to-catch-up logic
    // made shadows visibly snap around under the pet, which looked worse than none
    @Override
    protected float getShadowRadius(U state) {
        return 0.0F;
    }

    // hide the pet while it would block the camera, like third-person games fade a
    // character that the camera has swung into
    @Override
    //? if >=26.3 {
    /*public boolean shouldRender(D entity, Frustum frustum, double camX, double camY, double camZ, float partialTick) {
        if (CameraClearance.hideFor(entity, camX, camY, camZ)) return false;
        return super.shouldRender(entity, frustum, camX, camY, camZ, partialTick);
    }
    *///?} else {
    public boolean shouldRender(D entity, Frustum frustum, double camX, double camY, double camZ) {
        if (CameraClearance.hideFor(entity, camX, camY, camZ)) return false;
        return super.shouldRender(entity, frustum, camX, camY, camZ);
    }
    //?}

    @Override
    public void extractRenderState(D entity, U state, float f) {
        super.extractRenderState(entity, state, f);
        io.github.aaronateataco.petsandpals.share.PetShare.rememberState(entity, state);
        if (entity instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet pet) {
            this.bodyPoses.put(state, BodyPose.of(pet, f));
            HeadFit fit = HeadFit.of(Wardrobe.species(pet));
            Outfit outfit = fit == null ? Outfit.NONE : Wardrobe.worn(pet);
            if (outfit.isEmpty()) this.outfits.remove(state);
            else this.outfits.put(state, new OutfitLayer.Worn(outfit, fit));
        }
        state.isUpsideDown = entity.getPlainTextName().equals("Grumm") || entity.getPlainTextName().equals("Dinnerbone");
        if (state.passengerOffset == null) {
            state.passengerOffset = new Vec3(0, 0, 0);
        }
        if (entity.isPassenger() && ViaFabricPlusCompat.shouldUpdateThingy()) {
            state.passengerOffset = new Vec3(state.passengerOffset.x, state.passengerOffset.y + 0.35, state.passengerOffset.z);
        }
    }

    /** Dresses and poses a state made by hand, for a pet that isn't in a world. */
    public void dress(U state, String species, BodyPose pose) {
        this.bodyPoses.put(state, pose);
        OutfitLayer.Worn worn = worn(species);
        if (worn != null) this.outfits.put(state, worn);
    }

    /** What your pet of this kind wears, or null for nothing. */
    public static OutfitLayer.Worn worn(String species) {
        HeadFit fit = HeadFit.of(species);
        Outfit outfit = fit == null ? Outfit.NONE : Wardrobe.get(species);
        return outfit.isEmpty() ? null : new OutfitLayer.Worn(outfit, fit);
    }

    /** Body language goes here, not in submit, so the name tag stays level above the pet. */
    @Override
    protected void setupRotations(U state, com.mojang.blaze3d.vertex.PoseStack poseStack, float bodyRot, float scale) {
        super.setupRotations(state, poseStack, bodyRot, scale);
        BodyPose pose = this.bodyPoses.get(state);
        if (pose != null) pose.apply(poseStack);
    }

    /** A friend's shared pet is drawn with the skin they picked, not this player's (see PetShare). */
    @Override
    public void submit(U state, com.mojang.blaze3d.vertex.PoseStack poseStack,
                       net.minecraft.client.renderer.SubmitNodeCollector collector,
                       net.minecraft.client.renderer.state.level.CameraRenderState camera) {
        io.github.aaronateataco.petsandpals.share.PetShare.beginState(state);
        try {
            super.submit(state, poseStack, collector, camera);
        } finally {
            io.github.aaronateataco.petsandpals.share.PetShare.end();
        }
    }
}
