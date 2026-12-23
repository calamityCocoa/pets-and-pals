package io.github.aaronateataco.petsandpals.rendering.vanilla.wolf;

import net.minecraft.client.model.animal.wolf.AdultWolfModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import org.jetbrains.annotations.NotNull;


public class ClientWolfModel extends AdultWolfModel {

    private final ModelPart head;

    public ClientWolfModel(ModelPart modelPart) {
        super(modelPart);
        this.head = modelPart.getChild("head");
    }

    @Override
    public void setupAnim(@NotNull WolfRenderState state) {
        io.github.aaronateataco.petsandpals.rendering.SitBlend.pose(this, sitting -> state.isSitting = sitting, () -> super.setupAnim(state));
        if (io.github.aaronateataco.petsandpals.share.PetShare.isBaby(state)) {
            head.xScale = 2.0f;
            head.yScale = 2.0f;
            head.zScale = 2.0f;
            head.y -= 1;
        }
    }
}
