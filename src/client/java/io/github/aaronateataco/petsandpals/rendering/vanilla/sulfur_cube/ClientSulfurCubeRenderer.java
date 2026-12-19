package io.github.aaronateataco.petsandpals.rendering.vanilla.sulfur_cube;

//? if >=26.2 {
import io.github.aaronateataco.petsandpals.Utils;
import io.github.aaronateataco.petsandpals.mob.vanilla.passive.ClientSulfurCube;
import io.github.aaronateataco.petsandpals.rendering.PetRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.monster.slime.SulfurCubeModel;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SulfurCubeRenderer;
import net.minecraft.client.renderer.entity.layers.SulfurCubeInnerLayer;
import net.minecraft.client.renderer.entity.state.SulfurCubeRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import static io.github.aaronateataco.petsandpals.Central.CONFIG;

public class ClientSulfurCubeRenderer extends PetRenderer<ClientSulfurCube, SulfurCubeRenderState, SulfurCubeModel> {

    SulfurCubeInnerLayer layer = new SulfurCubeInnerLayer(this, EntityModelSet.vanilla());
    private final BlockModelResolver blockModelResolver;
    public static final ModelLayerLocation SULFUR_CUBE_LOCATION = Utils.createModelLayer("sulfur_cube");

    public ClientSulfurCubeRenderer(EntityRendererProvider.Context context) {
        super(context, new SulfurCubeModel(context.bakeLayer(SULFUR_CUBE_LOCATION)), 0.5f);
        this.addLayer(layer);
        this.blockModelResolver = context.getBlockModelResolver();
    }

    @Override
    public Identifier getTextureLocation(SulfurCubeRenderState state) {
        return Identifier.withDefaultNamespace("textures/entity/sulfur_cube/sulfur_cube_outer.png");
    }

    @Override
    public SulfurCubeRenderState createRenderState() {
        return new SulfurCubeRenderState();
    }

    @Override
    public void extractRenderState(ClientSulfurCube cube, SulfurCubeRenderState state, float f) {
        super.extractRenderState(cube, state, f);
        this.blockModelResolver.update(state.containedBlock, Utils.getBlockFromString(CONFIG.sulfurCubeSkin).defaultBlockState(), BlockDisplayContext.create());
    }
}
//?} else {
/*import io.github.aaronateataco.petsandpals.Utils;
import io.github.aaronateataco.petsandpals.mob.vanilla.passive.ClientSulfurCube;
import io.github.aaronateataco.petsandpals.rendering.PetRenderer;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.SlimeOuterLayer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.resources.Identifier;

// The sulfur cube arrived in 26.2. Older versions show the pet as a small slime instead.
public class ClientSulfurCubeRenderer extends PetRenderer<ClientSulfurCube, SlimeRenderState, SlimeModel> {
    public static final ModelLayerLocation SULFUR_CUBE_LOCATION = Utils.createModelLayer("sulfur_cube");

    public ClientSulfurCubeRenderer(EntityRendererProvider.Context context) {
        super(context, new SlimeModel(context.bakeLayer(SULFUR_CUBE_LOCATION)), 0.5f);
        this.addLayer(new SlimeOuterLayer(this, EntityModelSet.vanilla()));
    }

    @Override
    public Identifier getTextureLocation(SlimeRenderState state) {
        return Identifier.withDefaultNamespace("textures/entity/slime/slime.png");
    }

    @Override
    public SlimeRenderState createRenderState() {
        return new SlimeRenderState();
    }
}
*///?}
