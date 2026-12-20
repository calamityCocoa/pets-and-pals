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

    /**
     * In first person a pet this close in front of the eye fills half the screen (it walks up
     * while you stand at a wall, or comes to your feet when you crouch), so it hides sooner.
     * A pet a step away still shows; one standing right at your feet in front of you hides
     * (re-tested in game: at 0.8 a fox at your toes still covered the bottom of the screen).
     */
    private static final double FIRST_PERSON_NEAR = 1.0;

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
        // a model that dangles below its box (ghast tentacles) blocks the view too
        float hang = pet.modelHangBelow();
        if (hang > 0.0F) box = box.expandTowards(0.0, -hang, 0.0);
        if (box.inflate(NEAR).contains(camera)) return true;
        LivingEntity owner = pet.getOwner();
        if (owner == null || owner.level() != pet.level()) return false;
        Vec3 eye = owner.getEyePosition();
        // first person: the camera is the owner's eye; hide a pet right up in front of it
        if (eye.distanceToSqr(camera) < 0.25) return closeInFront(box, camera, owner.getViewVector(1.0F));
        // third person (behind or in front): the pet is in the line between camera and owner
        return box.deflate(0.05).clip(camera, eye).isPresent();
    }

    /** The pet's box comes within FIRST_PERSON_NEAR of the eye, on the side the player faces. */
    static boolean closeInFront(AABB box, Vec3 camera, Vec3 look) {
        double nx = clamp(camera.x, box.minX, box.maxX);
        double ny = clamp(camera.y, box.minY, box.maxY);
        double nz = clamp(camera.z, box.minZ, box.maxZ);
        double dx = nx - camera.x, dy = ny - camera.y, dz = nz - camera.z;
        double distSqr = dx * dx + dy * dy + dz * dz;
        if (distSqr > FIRST_PERSON_NEAR * FIRST_PERSON_NEAR) return false;
        // in front: the box's centre is ahead of the eye (a pet beside or behind you can't block the view)
        Vec3 centre = box.getCenter();
        return (centre.x - camera.x) * look.x + (centre.y - camera.y) * look.y + (centre.z - camera.z) * look.z > 0.0;
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
