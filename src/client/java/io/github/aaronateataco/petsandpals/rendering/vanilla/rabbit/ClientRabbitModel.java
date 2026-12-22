package io.github.aaronateataco.petsandpals.rendering.vanilla.rabbit;

import net.minecraft.client.model.animal.rabbit.AdultRabbitModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.RabbitRenderState;
import org.jetbrains.annotations.NotNull;


public class ClientRabbitModel extends AdultRabbitModel {

    public ClientRabbitModel(ModelPart modelPart) {
        super(modelPart);
    }

    @Override
    public void setupAnim(@NotNull RabbitRenderState state) {
        super.setupAnim(state);
        if (io.github.aaronateataco.petsandpals.share.PetShare.isBaby(state)) {
            this.head.xScale = 1.5f;
            this.head.yScale = 1.5f;
            this.head.zScale = 1.5f;
        }
    }
}
