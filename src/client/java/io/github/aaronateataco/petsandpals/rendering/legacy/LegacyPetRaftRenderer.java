package io.github.aaronateataco.petsandpals.rendering.legacy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.aaronateataco.petsandpals.mob.PetRaft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FallingBlockRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.FallingBlockEntity;

/** The pet raft before 1.21.2: the raft block, turned with the raft and sized to its pet. */
public class LegacyPetRaftRenderer extends FallingBlockRenderer {
    public LegacyPetRaftRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FallingBlockEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        if (!(entity instanceof PetRaft raft)) {
            super.render(entity, yaw, partialTick, poseStack, buffers, light);
            return;
        }
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, raft.yRotO, raft.getYRot())));
        poseStack.scale(raft.renderScale(), 1.0F, raft.renderScale());
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
        poseStack.popPose();
    }
}
