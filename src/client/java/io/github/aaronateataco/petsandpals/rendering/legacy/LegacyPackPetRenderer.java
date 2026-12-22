package io.github.aaronateataco.petsandpals.rendering.legacy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.aaronateataco.petsandpals.mob.MimicPet;
import io.github.aaronateataco.petsandpals.petpack.PackMesh;
import io.github.aaronateataco.petsandpals.petpack.PackPetDef;
import io.github.aaronateataco.petsandpals.petpack.PetPacks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.WeakHashMap;

/** {@link io.github.aaronateataco.petsandpals.rendering.PackPetRenderer} for versions before render states (1.21.2). */
public class LegacyPackPetRenderer extends EntityRenderer<MimicPet> {
    private static final Map<PackPetDef.Loaded, PackMesh> MESHES = new WeakHashMap<>();

    public LegacyPackPetRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(MimicPet entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        PackPetDef pet = PetPacks.get(entity.packId());
        PackPetDef.Loaded data = PetPacks.data(pet);
        if (data == null) return; // "any mob" pet (its skin draws itself), or a pack pet that failed to load
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
        float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float headYaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot) - bodyYaw);
        //? if >=1.19.4 {
        float limbSwing = entity.walkAnimation.position(partialTick);
        float limbAmount = entity.walkAnimation.speed(partialTick);
        //?} else {
        /*float limbSwing = entity.animationPosition - entity.animationSpeed * (1.0F - partialTick);
        float limbAmount = Mth.lerp(partialTick, entity.animationSpeedOld, entity.animationSpeed);
        *///?}
        PackMesh mesh = MESHES.computeIfAbsent(data, d -> new PackMesh(d.model, d.animations, pet.habitat));
        float[] v = mesh.pose(limbSwing, limbAmount, entity.tickCount + partialTick, headYaw);

        poseStack.pushPose();
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - bodyYaw));
        io.github.aaronateataco.petsandpals.rendering.BodyPose.of(entity, partialTick).apply(poseStack);
        float scale = pet.renderScale(data) / 16.0F;
        poseStack.scale(scale, scale, scale);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(PetPacks.texture(pet, data)));
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i < v.length; i += PackMesh.VERTEX_FLOATS) {
            consumer.vertex(pose.pose(), v[i], v[i + 1], v[i + 2])
                    .color(255, 255, 255, 255)
                    .uv(v[i + 3], v[i + 4])
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light)
                    //? if >=1.20.5 {
                    .normal(pose, v[i + 5], v[i + 6], v[i + 7])
                    //?} else {
                    /*.normal(pose.normal(), v[i + 5], v[i + 6], v[i + 7])
                    *///?}
                    .endVertex();
        }
        poseStack.popPose();
    }

    @Override
    public boolean shouldRender(MimicPet entity, Frustum frustum, double camX, double camY, double camZ) {
        if (io.github.aaronateataco.petsandpals.rendering.CameraClearance.hideFor(entity, camX, camY, camZ)) return false;
        return super.shouldRender(entity, frustum, camX, camY, camZ);
    }

    @Override
    public ResourceLocation getTextureLocation(MimicPet entity) {
        PackPetDef pet = PetPacks.get(entity.packId());
        PackPetDef.Loaded data = PetPacks.data(pet);
        return data != null ? PetPacks.texture(pet, data) : TextureAtlas.LOCATION_BLOCKS;
    }
}
