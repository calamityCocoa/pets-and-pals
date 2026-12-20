package io.github.aaronateataco.petsandpals.rendering;

import io.github.aaronateataco.petsandpals.compat.ViaFabricPlusCompat;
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
    public PetRenderer(EntityRendererProvider.Context context, K model, float shadow) {
        super(context, model, shadow);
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
        state.isUpsideDown = entity.getPlainTextName().equals("Grumm") || entity.getPlainTextName().equals("Dinnerbone");
        if (state.passengerOffset == null) {
            state.passengerOffset = new Vec3(0, 0, 0);
        }
        if (ViaFabricPlusCompat.shouldUpdateThingy() && entity.isPassenger()) {
            state.passengerOffset = new Vec3(state.passengerOffset.x, state.passengerOffset.y + 0.35, state.passengerOffset.z);
        }
    }
}
