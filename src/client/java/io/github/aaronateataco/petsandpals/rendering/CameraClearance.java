package io.github.aaronateataco.petsandpals.rendering;

import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps pets out of the way of the camera. A pet is hidden while the camera is inside it
 * or right up against it, and in third person while it sits between the camera and its
 * owner, the way third-person games fade a character the camera has swung into. It shows
 * again as soon as the view is clear. Used by every pet renderer's shouldRender, which is
 * handed the camera position each frame on every supported version.
 */
public final class CameraClearance {

    /** How close (in blocks) the camera may get to the pet's box before the pet hides. */
    private static final double NEAR = 0.35;

    private CameraClearance() {
    }

    /** True if the pet should be hidden this frame. Also records it on the pet. */
    public static boolean hideFor(Entity entity, double camX, double camY, double camZ) {
        if (!(entity instanceof AbstractPet)) return false;
        AbstractPet pet = (AbstractPet) entity;
        boolean hide = blocksView(pet, new Vec3(camX, camY, camZ));
        pet.setCameraHidden(hide);
        return hide;
    }

    static boolean blocksView(AbstractPet pet, Vec3 camera) {
        AABB box = pet.getBoundingBox();
        if (box.inflate(NEAR).contains(camera)) return true;
        LivingEntity owner = pet.getOwner();
        if (owner == null || owner.level() != pet.level()) return false;
        Vec3 eye = owner.getEyePosition();
        // first person: the camera is the owner's eye; only the "too close" rule above applies
        if (eye.distanceToSqr(camera) < 0.25) return false;
        // third person (behind or in front): the pet is in the line between camera and owner
        return box.deflate(0.05).clip(camera, eye).isPresent();
    }
}
