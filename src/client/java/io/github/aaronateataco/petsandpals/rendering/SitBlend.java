package io.github.aaronateataco.petsandpals.rendering;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;

import java.util.List;

/**
 * Lets a pet sit down smoothly. The game's own cat, fox and wolf snap between standing and
 * sitting; while {@link #amount} is set, the model is posed both ways and drawn in between.
 */
public final class SitBlend {

    /** From 0 (standing) to 1 (sitting), or negative to leave the model to its state. */
    public static float amount = -1.0F;

    private SitBlend() {}

    public static void pose(Model<?> model, BooleanConsumer sitting, Runnable animate) {
        if (amount < 0.0F) {
            animate.run();
            return;
        }
        sitting.accept(amount >= 1.0F);
        animate.run();
        if (amount <= 0.0F || amount >= 1.0F) return;
        List<ModelPart> parts = model.allParts();
        float[] standing = new float[parts.size() * 6];
        int i = 0;
        for (ModelPart part : parts) {
            standing[i++] = part.x;
            standing[i++] = part.y;
            standing[i++] = part.z;
            standing[i++] = part.xRot;
            standing[i++] = part.yRot;
            standing[i++] = part.zRot;
        }
        sitting.accept(true);
        animate.run();
        i = 0;
        for (ModelPart part : parts) {
            part.x = between(standing[i++], part.x);
            part.y = between(standing[i++], part.y);
            part.z = between(standing[i++], part.z);
            part.xRot = turn(standing[i++], part.xRot);
            part.yRot = turn(standing[i++], part.yRot);
            part.zRot = turn(standing[i++], part.zRot);
        }
    }

    /** The short way round: vanilla writes some sitting legs as three quarters of a turn. */
    private static float turn(float from, float to) {
        float whole = (float) (Math.PI * 2.0);
        float apart = (to - from) % whole;
        if (apart > Math.PI) apart -= whole;
        if (apart < -Math.PI) apart += whole;
        return from + apart * amount;
    }

    private static float between(float from, float to) {
        return from + (to - from) * amount;
    }
}
