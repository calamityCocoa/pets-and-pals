package io.github.aaronateataco.petsandpals.rendering.vanilla.snowgolem;

import io.github.aaronateataco.petsandpals.mob.vanilla.passive.ClientSnowGolem;
import io.github.aaronateataco.petsandpals.rendering.PetRenderer;
import net.minecraft.client.model.animal.golem.SnowGolemModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
//? if >=26.1 {
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
//?}
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.SnowGolemHeadLayer;
import net.minecraft.client.renderer.entity.state.SnowGolemRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

import static io.github.aaronateataco.petsandpals.Central.CONFIG;


public class ClientSnowGolemRenderer extends PetRenderer<@NotNull ClientSnowGolem, @NotNull SnowGolemRenderState, @NotNull SnowGolemModel> {
    public static final ModelLayerLocation SNOW_GOLEM = new ModelLayerLocation(Identifier.withDefaultNamespace("clientsnowgolem"), "main");

    //? if >=26.1 {
    private final BlockModelResolver resolver;
    //?}

    public ClientSnowGolemRenderer(EntityRendererProvider.Context context) {
        super(context, new SnowGolemModel(context.bakeLayer(ModelLayers.SNOW_GOLEM)), 0.5F);
        //? if >=26.1 {
        this.resolver = context.getBlockModelResolver();
        this.addLayer(new SnowGolemHeadLayer(this));
        //?} else {
        /*this.addLayer(new SnowGolemHeadLayer(this, context.getBlockRenderDispatcher()));
        *///?}
    }

    @Override
    public @NotNull Identifier getTextureLocation(SnowGolemRenderState snowGolemRenderState) {
        return Identifier.withDefaultNamespace("textures/entity/snow_golem/snow_golem.png");
    }

    @Override
    public SnowGolemRenderState createRenderState() {
        return new SnowGolemRenderState();
    }

    @Override
    public void extractRenderState(ClientSnowGolem snowGolem, SnowGolemRenderState state, float f) {
        super.extractRenderState(snowGolem, state, f);
        //? if >=26.1 {
        if (CONFIG.snowGolemSkin.equals("pumpkin_on")) {
            this.resolver.update(state.headBlock, Blocks.CARVED_PUMPKIN.defaultBlockState(), BlockDisplayContext.create());
        } else {
            state.headBlock.clear();
        }
        //?} else {
        /*state.hasPumpkin = CONFIG.snowGolemSkin.equals("pumpkin_on");
        *///?}
    }
}
