package io.github.aaronateataco.petsandpals.rendering.legacy;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.aaronateataco.petsandpals.mob.PetOrb;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The pet's ghost form before 1.21.2: a spinning, glowing nether star. */
public class LegacyPetOrbRenderer extends EntityRenderer<PetOrb> {
    private static final int FULL_BRIGHT = 0xF000F0;
    private final ItemRenderer items;
    private final ItemStack star = new ItemStack(Items.NETHER_STAR);

    public LegacyPetOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(PetOrb orb, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float scale = orb.renderScale(partialTick);
        if (scale <= 0.0F) return;
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.25F, 0.0F);
        poseStack.scale(scale, scale, scale);
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees((orb.tickCount + partialTick) * 6.0F));
        //? if >=1.19.4 {
        this.items.renderStatic(this.star, net.minecraft.world.item.ItemDisplayContext.GROUND, FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                poseStack, buffers, orb.level(), orb.getId());
        //?} else if >=1.17 {
        /*this.items.renderStatic(this.star, net.minecraft.client.renderer.block.model.ItemTransforms.TransformType.GROUND, FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, poseStack, buffers, orb.getId());
        *///?} else {
        /*this.items.renderStatic(this.star, net.minecraft.client.renderer.block.model.ItemTransforms.TransformType.GROUND, FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, poseStack, buffers);
        *///?}
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(PetOrb orb) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
