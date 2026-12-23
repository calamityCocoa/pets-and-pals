package io.github.aaronateataco.petsandpals.compat.dreamsmenu;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;

/** Catches where one model is drawn. A class of its own, since every model that's drawn looks here. */
public final class PoseWatch {

    private PoseWatch() {}

    /** The model to look out for, or null. */
    public static ModelPart model;
    static PoseStack where;
    static int light;

    public static void seen(PoseStack stack, int lightCoords) {
        model = null;
        where = new PoseStack();
        where.last().pose().set(stack.last().pose());
        where.last().normal().set(stack.last().normal());
        light = lightCoords;
        TitleStandIn.fit();
    }
}
