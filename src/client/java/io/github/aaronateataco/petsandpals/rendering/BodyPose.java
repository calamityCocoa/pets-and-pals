package io.github.aaronateataco.petsandpals.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.aaronateataco.petsandpals.ClientCompat;
import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import io.github.aaronateataco.petsandpals.mob.MimicPet;
import io.github.aaronateataco.petsandpals.mob.PetBody;

/**
 * A pet's body language ({@link PetBody}) frozen for one frame, and how to draw it. Call
 * {@link #apply} when the pose stack stands at the pet's feet with the model's nose along -Z.
 */
public final class BodyPose {

    private final float height, width, roll, pitch, yaw, middle;

    private BodyPose(float height, float width, float roll, float pitch, float yaw, float middle) {
        this.height = height;
        this.width = width;
        this.roll = roll;
        this.pitch = pitch;
        this.yaw = yaw;
        this.middle = middle;
    }

    public static BodyPose of(AbstractPet pet, float partialTick) {
        PetBody body = pet.body();
        // "any mob" pets are never babies, whatever the age setting says
        boolean baby = AbstractPet.babyMode.getAsBoolean()
                && !(pet instanceof MimicPet && ((MimicPet) pet).packId() == null);
        float middle = pet.getBbHeight() * 0.5F * (baby ? 0.5F : 1.0F);
        return new BodyPose(body.heightScale(partialTick), body.widthScale(partialTick),
                body.roll(partialTick), body.pitch(partialTick), body.yaw(partialTick), middle);
    }

    /** Body language of a pet that isn't in a world, such as on a title screen. */
    public static BodyPose of(PetBody body, float partialTick, float petHeight) {
        return new BodyPose(body.heightScale(partialTick), body.widthScale(partialTick),
                body.roll(partialTick), body.pitch(partialTick), body.yaw(partialTick), petHeight * 0.5F);
    }

    public void apply(PoseStack poseStack) {
        if (this.yaw != 0.0F) ClientCompat.rotate(poseStack, com.mojang.math.Axis.YP.rotationDegrees(-this.yaw));
        if (this.pitch != 0.0F) {
            // nose up or down (and flips) turn around the middle of the body
            poseStack.translate(0.0, this.middle, 0.0);
            ClientCompat.rotate(poseStack, com.mojang.math.Axis.XP.rotationDegrees(this.pitch));
            poseStack.translate(0.0, -this.middle, 0.0);
        }
        // leaning and shaking pivot on the feet, so they stay planted
        if (this.roll != 0.0F) ClientCompat.rotate(poseStack, com.mojang.math.Axis.ZP.rotationDegrees(-this.roll));
        poseStack.scale(this.width, this.height, this.width);
    }
}
