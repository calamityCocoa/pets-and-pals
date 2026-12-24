package io.github.aaronateataco.petsandpals.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.aaronateataco.petsandpals.ClientCompat;
import io.github.aaronateataco.petsandpals.mob.MimicPet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Body language for "any mob" pets. What you see of such a pet is a copy of the real mob, drawn
 * by that mob's own renderer, so the pose is slipped in from outside: into the shared
 * setupRotations of mobs drawn the vanilla way (MimicRotationsMixin), and around the whole
 * renderer for everything else (MimicDispatcherMixin).
 */
public final class MimicBody {

    private MimicBody() {}

    /** The pose behind each render state of a mimic's mob, for the frame it was read in. */
    private static final java.util.Map<Object, Turned> POSES = new com.google.common.collect.MapMaker().weakKeys().makeMap();

    /** A pose and the way the mob's body faces, for renderers that haven't turned to it yet. */
    private static final class Turned {
        final BodyPose pose;
        final float bodyYaw;

        Turned(BodyPose pose, float bodyYaw) {
            this.pose = pose;
            this.bodyYaw = bodyYaw;
        }

        /** Turns to face the mob's way, poses, and turns back. */
        void apply(PoseStack poseStack) {
            ClientCompat.rotate(poseStack, com.mojang.math.Axis.YP.rotationDegrees(180.0F - this.bodyYaw));
            this.pose.apply(poseStack);
            ClientCompat.rotate(poseStack, com.mojang.math.Axis.YP.rotationDegrees(this.bodyYaw - 180.0F));
        }
    }

    private static @Nullable Turned read(Entity entity, float partialTick) {
        if (!(entity instanceof LivingEntity)) return null;
        MimicPet pet = MimicPet.wearing(entity);
        if (pet == null) return null;
        LivingEntity mob = (LivingEntity) entity;
        return new Turned(BodyPose.of(pet, partialTick), Mth.rotLerp(partialTick, mob.yBodyRotO, mob.yBodyRot));
    }

    /** Remembers the pose of a mimic's mob while it's read into a render state. */
    public static void remember(Entity entity, float partialTick, Object state) {
        Turned turned = read(entity, partialTick);
        if (turned != null) POSES.put(state, turned);
        else if (!POSES.isEmpty()) POSES.remove(state); // states may be reused for another mob
    }

    /** For renderers already standing at the mob's feet and facing its way. */
    public static void applyFacing(Object state, PoseStack poseStack) {
        Turned turned = POSES.get(state);
        if (turned != null) turned.pose.apply(poseStack);
    }

    /** For renderers still facing the world's way; returns false when there's nothing to pose. */
    public static boolean apply(Object state, PoseStack poseStack) {
        Turned turned = POSES.get(state);
        if (turned != null) turned.apply(poseStack);
        return turned != null;
    }

    /** The same for versions that draw straight from the entity. */
    public static boolean apply(Entity entity, float partialTick, PoseStack poseStack) {
        Turned turned = read(entity, partialTick);
        if (turned != null) turned.apply(poseStack);
        return turned != null;
    }
}
