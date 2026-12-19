package io.github.aaronateataco.petsandpals.mixin.client;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hands back the raw id for Pets&Pals' own client-only entities.
 *
 * <p>It only cancels for our own classes: every other entity runs {@code getId()} untouched,
 * so other mods that hook the same method keep working.
 */
@Mixin(Entity.class)
public abstract class ShutUpEntityClientLevelMixin {

    @Shadow
    public int id;

    @Inject(at = @At("HEAD"), method = "getId", cancellable = true)
    private void shutUp(CallbackInfoReturnable<Integer> cir) {
        if (io.github.aaronateataco.petsandpals.compat.ModCompat.isOwnClass(this.getClass())) {
            cir.setReturnValue(this.id);
        }
    }
}
