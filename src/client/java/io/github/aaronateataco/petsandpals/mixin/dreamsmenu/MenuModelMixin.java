package io.github.aaronateataco.petsandpals.mixin.dreamsmenu;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.aaronateataco.petsandpals.compat.dreamsmenu.PoseWatch;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells where a Dreams Menu animal stands and how it holds its head, so a hat can go on it. Only
 * there with Dreams Menu, and early in line because Sodium draws models itself and stops here.
 */
@Mixin(value = ModelPart.class, priority = 2000)
public abstract class MenuModelMixin {

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V", at = @At("HEAD"), require = 0)
    private void petsandpals$pose(PoseStack stack, VertexConsumer out, int light, int overlay, int color, CallbackInfo ci) {
        if (PoseWatch.model == (Object) this) PoseWatch.seen(stack, light);
    }
}
