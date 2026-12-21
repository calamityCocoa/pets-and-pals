package io.github.aaronateataco.petsandpals.rendering.vanilla.panda;

import io.github.aaronateataco.petsandpals.mob.vanilla.neutral.ClientPanda;
import io.github.aaronateataco.petsandpals.rendering.PetRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.animal.panda.PandaModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.PandaRenderState;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import static io.github.aaronateataco.petsandpals.Central.CONFIG;

public class ClientPandaRenderer extends PetRenderer<@NotNull ClientPanda, @NotNull PandaRenderState, @NotNull PandaModel> {
    public static final ModelLayerLocation PANDA_LOCAITON = new ModelLayerLocation(Identifier.withDefaultNamespace("clientpanda"), "main");

    public ClientPandaRenderer(EntityRendererProvider.Context context) {
        super(context, new PandaModel(context.bakeLayer(ModelLayers.PANDA)), 0.75f);
    }

    @Override
    protected void scale(PandaRenderState state, @NotNull PoseStack poseStack) {
        if (CONFIG.isBaby) {
            poseStack.scale(0.5f, 0.5f, 0.5f);
        }
    }

    @Override
    public @NotNull Identifier getTextureLocation(PandaRenderState livingEntityRenderState) {
        String pandaTexturePath;
        switch (CONFIG.pandaSkin) {
            case "normal" -> pandaTexturePath = "textures/entity/panda/panda.png";
            case "lazy" -> pandaTexturePath = "textures/entity/panda/panda_lazy.png";
            case "agressive" -> pandaTexturePath = "textures/entity/panda/panda_aggressive.png";
            case "worried" -> pandaTexturePath = "textures/entity/panda/panda_worried.png";
            case "playful" -> pandaTexturePath = "textures/entity/panda/panda_playful.png";
            case "weak" -> pandaTexturePath = "textures/entity/panda/panda_weak.png";
            case "brown" -> pandaTexturePath = "textures/entity/panda/panda_brown.png";
            case null, default -> pandaTexturePath = "textures/entity/panda/panda.png";
        }
        return Identifier.withDefaultNamespace(pandaTexturePath);
    }

    @Override
    public PandaRenderState createRenderState() {
        return new PandaRenderState();
    }

    /** The panda model sits by tipping the whole body back, which the renderer has to do (as vanilla's does). */
    @Override
    protected void setupRotations(PandaRenderState state, @NotNull PoseStack poseStack, float f, float g) {
        super.setupRotations(state, poseStack, f, g);
        if (state.sitAmount > 0.0F) {
            poseStack.translate(0.0F, 0.8F * state.sitAmount, 0.0F);
            io.github.aaronateataco.petsandpals.ClientCompat.rotate(poseStack,
                    com.mojang.math.Axis.XP.rotationDegrees(state.xRot + 90.0F * state.sitAmount));
            poseStack.translate(0.0F, -state.sitAmount, 0.0F);
        }
    }

    @Override
    public void extractRenderState(ClientPanda pet, PandaRenderState state, float f) {
        super.extractRenderState(pet, state, f);
        boolean sitting = pet.isPassenger() || pet.isInSittingPose();
        state.isSitting = sitting;
        state.sitAmount = sitting ? 1.0F : 0.0F;
    }
}
