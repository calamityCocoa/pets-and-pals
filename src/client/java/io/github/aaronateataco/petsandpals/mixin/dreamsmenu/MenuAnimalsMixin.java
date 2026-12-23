package io.github.aaronateataco.petsandpals.mixin.dreamsmenu;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dreamsmenu.scene.MenuAnimals", remap = false)
public abstract class MenuAnimalsMixin {
    @Inject(method = "draw", at = @At("HEAD"), require = 0, remap = false)
    private void petsandpals$probe(PoseStack stack, @Coerce Object buffers, @Coerce Object world, @Coerce Object animal, ModelPart part,
                                  Identifier texture, float a, float b, float c, CallbackInfo ci) {
        String line = animal.getClass().getSimpleName() + System.identityHashCode(animal) + " part" + System.identityHashCode(part) + " " + texture + " " + a + " " + b + " " + c;
        if (io.github.aaronateataco.petsandpals.compat.dreamsmenu.TitlePet.SEEN.add(line)) System.out.println("[probe] draw " + line);
    }
}
