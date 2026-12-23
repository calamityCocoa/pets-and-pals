package io.github.aaronateataco.petsandpals.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.aaronateataco.petsandpals.ClientCompat;
import io.github.aaronateataco.petsandpals.mob.MimicPet;
import io.github.aaronateataco.petsandpals.petpack.PackMesh;
import io.github.aaronateataco.petsandpals.petpack.PackPetDef;
import io.github.aaronateataco.petsandpals.petpack.PetPacks;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Draws the {@link MimicPet} stand-in. An "any mob" pet draws nothing here (its skin, the
 * real mob, is what you see); a pet-pack pet draws its pack model, posed by {@link PackMesh}.
 */
public class PackPetRenderer extends EntityRenderer<@NotNull MimicPet, PackPetRenderer.@NotNull State> {

    private static final Map<PackPetDef.Loaded, PackMesh> MESHES = new WeakHashMap<>();

    public PackPetRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public static class State extends EntityRenderState {
        public String packId;
        /** A friend's skin choice for their shared pet, or null for the player's own. */
        public String skin;
        public float bodyYaw, headYawDelta, limbSwing, limbAmount, age;
        BodyPose body;
    }

    @Override
    public @NotNull State createRenderState() {
        return new State();
    }

    @Override
    //? if >=26.3 {
    /*public boolean shouldRender(@NotNull MimicPet pet, @NotNull Frustum frustum, double camX, double camY, double camZ, float partialTick) {
        if (CameraClearance.hideFor(pet, camX, camY, camZ)) return false;
        return super.shouldRender(pet, frustum, camX, camY, camZ, partialTick);
    }
    *///?} else {
    public boolean shouldRender(@NotNull MimicPet pet, @NotNull Frustum frustum, double camX, double camY, double camZ) {
        if (CameraClearance.hideFor(pet, camX, camY, camZ)) return false;
        return super.shouldRender(pet, frustum, camX, camY, camZ);
    }
    //?}

    @Override
    public void extractRenderState(@NotNull MimicPet pet, @NotNull State state, float partialTick) {
        super.extractRenderState(pet, state, partialTick);
        state.packId = pet.packId();
        state.skin = io.github.aaronateataco.petsandpals.share.PetShare.skinOf(pet);
        state.bodyYaw = Mth.rotLerp(partialTick, pet.yBodyRotO, pet.yBodyRot);
        state.headYawDelta = Mth.wrapDegrees(Mth.rotLerp(partialTick, pet.yHeadRotO, pet.yHeadRot) - state.bodyYaw);
        state.limbSwing = pet.walkAnimation.position(partialTick);
        state.limbAmount = pet.walkAnimation.speed(partialTick);
        state.age = pet.tickCount + partialTick;
        state.body = BodyPose.of(pet, partialTick);
    }

    /** Fills in a state by hand, for a pack pet that isn't in a world. */
    public static void stand(State state, String packId, float bodyYaw, float headTurn, float limbSwing, float limbAmount, BodyPose body) {
        state.packId = packId;
        state.bodyYaw = bodyYaw;
        state.headYawDelta = headTurn;
        state.limbSwing = limbSwing;
        state.limbAmount = limbAmount;
        state.age = state.ageInTicks;
        state.body = body;
    }

    @Override
    public void submit(@NotNull State state, @NotNull PoseStack poseStack,
                       @NotNull SubmitNodeCollector collector, @NotNull CameraRenderState camera) {
        PackPetDef pet = PetPacks.get(state.packId);
        PackPetDef.Loaded data = PetPacks.data(pet);
        if (data == null) return; // "any mob" pet (its skin draws itself, name tag included), or a failed pack pet
        super.submit(state, poseStack, collector, camera);
        PackMesh mesh = MESHES.computeIfAbsent(data, d -> new PackMesh(d.model, d.animations, pet.habitat));
        float[] vertices = mesh.pose(state.limbSwing, state.limbAmount, state.age, state.headYawDelta).clone();
        int light = state.lightCoords;
        poseStack.pushPose();
        ClientCompat.rotate(poseStack, Axis.YP.rotationDegrees(180.0F - state.bodyYaw));
        if (state.body != null) state.body.apply(poseStack);
        float scale = pet.renderScale(data) / 16.0F;
        poseStack.scale(scale, scale, scale);
        //? if >=26.1 {
        net.minecraft.client.renderer.rendertype.RenderType type = RenderTypes.entityCutout(PetPacks.texture(pet, data, state.skin));
        //?} else {
        /*net.minecraft.client.renderer.rendertype.RenderType type = RenderTypes.entityCutoutNoCull(PetPacks.texture(pet, data, state.skin));
        *///?}
        collector.submitCustomGeometry(poseStack, type, (pose, consumer) -> emit(pose, consumer, vertices, light));
        poseStack.popPose();
    }

    private static void emit(PoseStack.Pose pose, VertexConsumer consumer, float[] v, int light) {
        for (int i = 0; i < v.length; i += PackMesh.VERTEX_FLOATS) {
            consumer.addVertex(pose, v[i], v[i + 1], v[i + 2])
                    .setColor(255, 255, 255, 255)
                    .setUv(v[i + 3], v[i + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(pose, v[i + 5], v[i + 6], v[i + 7]);
        }
    }
}
