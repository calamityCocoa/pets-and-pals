package io.github.aaronateataco.petsandpals.rendering.vanilla.chicken;

import net.minecraft.client.model.animal.chicken.AdultChickenModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.ChickenRenderState;
import org.jetbrains.annotations.NotNull;


public class ClientChickenModel extends AdultChickenModel {

    private final ModelPart head;

    public ClientChickenModel(ModelPart modelPart) {
        super(modelPart);
        head = modelPart.getChild("head");
    }

    @Override
    public void setupAnim(@NotNull ChickenRenderState state) {
        super.setupAnim(state);
        if (io.github.aaronateataco.petsandpals.share.PetShare.isBaby(state)) {
            head.zScale = 2;
            head.xScale = 2;
            head.yScale = 2;
        }
    }
}
