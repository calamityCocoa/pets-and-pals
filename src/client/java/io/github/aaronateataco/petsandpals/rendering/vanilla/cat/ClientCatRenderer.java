package io.github.aaronateataco.petsandpals.rendering.vanilla.cat;

import io.github.aaronateataco.petsandpals.PetsInitializer;
import io.github.aaronateataco.petsandpals.mob.vanilla.passive.ClientCat;
import io.github.aaronateataco.petsandpals.rendering.PetRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.CatRenderState;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import static io.github.aaronateataco.petsandpals.Central.CONFIG;

public class ClientCatRenderer extends PetRenderer<@NotNull ClientCat, @NotNull CatRenderState, @NotNull ClientCatModel> {
    public static final ModelLayerLocation CAT_LOCATION = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(PetsInitializer.MOD_ID, "clientcat"), "main"
    );

    public ClientCatRenderer(EntityRendererProvider.Context context) {
        super(context, new ClientCatModel(context.bakeLayer(ModelLayers.CAT)), 0.7F);
    }

    public static LayerDefinition createCatBodyLayer() {
        return LayerDefinition.create(new MeshDefinition(), 64, 32);
    }

    @Override
    protected void scale(CatRenderState state, @NotNull PoseStack poseStack) {
        if (CONFIG.isBaby) {
            poseStack.scale(0.5f, 0.5f, 0.5f);
        }
    }

    /** Vanilla cat textures gained a cat_ prefix in 26.1 (ocelot never had one). */
    private static Identifier catTexture(String name) {
        //? if >=26.1 {
        String file = name.equals("ocelot") ? name : "cat_" + name;
        //?} else {
        /*String file = name;
        *///?}
        return Identifier.withDefaultNamespace("textures/entity/cat/" + file + ".png");
    }

    @Override
    public @NotNull Identifier getTextureLocation(CatRenderState livingEntityRenderState) {
        return switch (CONFIG.catSkin) {
            case "black" -> catTexture("all_black");
            case "tuxedo" -> catTexture("black");
            case "british_shorthair" ->
                    catTexture("british_shorthair");
            case "calico" -> catTexture("calico");
            case "jellie" -> catTexture("jellie");
            case "ocelot" -> catTexture("ocelot");
            case "persian" -> catTexture("persian");
            case "ragdoll" -> catTexture("ragdoll");
            case "red" -> catTexture("red");
            case "siamese" -> catTexture("siamese");
            case "tabby" -> catTexture("tabby");
            case "white" -> catTexture("white");
            case null, default -> catTexture("black");
        };
    }

    @Override
    public CatRenderState createRenderState() {
        return new CatRenderState();
    }

    @Override
    public void extractRenderState(ClientCat cat, CatRenderState state, float f) {
        super.extractRenderState(cat, state, f);
        state.isSitting = cat.isPassenger() || cat.isInSittingPose();
    }
}
