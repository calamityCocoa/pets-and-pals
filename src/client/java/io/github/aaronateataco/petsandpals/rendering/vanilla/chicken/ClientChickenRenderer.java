package io.github.aaronateataco.petsandpals.rendering.vanilla.chicken;

import io.github.aaronateataco.petsandpals.mob.vanilla.passive.ClientChicken;
import io.github.aaronateataco.petsandpals.rendering.PetRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ChickenRenderState;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

import static io.github.aaronateataco.petsandpals.Central.CONFIG;

public class ClientChickenRenderer extends PetRenderer<@NotNull ClientChicken, @NotNull ChickenRenderState, @NotNull ClientChickenModel> {
    public static final ModelLayerLocation CHICKEN_LOCATION = new ModelLayerLocation(Identifier.withDefaultNamespace("clientchicken"), "main");

    public String chickenTexturePath;

    public ClientChickenRenderer(EntityRendererProvider.Context context) {
        super(context, new ClientChickenModel(context.bakeLayer(ModelLayers.CHICKEN)), 0.3F);
    }

    @Override
    public ChickenRenderState createRenderState() {
        return new ChickenRenderState();
    }

    @Override
    public @NotNull Identifier getTextureLocation(ChickenRenderState livingEntityRenderState) {
        if (Objects.equals(CONFIG.chickenSkin, "temperate")) {
            chickenTexturePath = "textures/entity/chicken/chicken_temperate.png";
        } else if (Objects.equals(CONFIG.chickenSkin, "cold")) {
            chickenTexturePath = "textures/entity/chicken/chicken_cold.png";
        } else if (Objects.equals(CONFIG.chickenSkin, "warm")) {
            chickenTexturePath = "textures/entity/chicken/chicken_warm.png";
        } else {
            chickenTexturePath = "textures/entity/chicken/chicken_temperate.png";
        }
        return Identifier.withDefaultNamespace(chickenTexturePath);
    }

    @Override
    protected void scale(ChickenRenderState state, @NotNull PoseStack poseStack) {
        if (CONFIG.isBaby) {
            poseStack.scale(0.5f, 0.5f, 0.5f);
        }
    }

    @Override
    public void extractRenderState(ClientChicken pet, ChickenRenderState state, float f) {
        super.extractRenderState(pet, state, f);
        // wings beat while it's in the air
        state.flap = (pet.tickCount + f) * 1.5F;
        state.flapSpeed = pet.onGround() ? 0.0F : 1.0F;
    }
}
