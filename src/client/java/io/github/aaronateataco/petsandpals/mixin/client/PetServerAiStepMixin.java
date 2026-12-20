package io.github.aaronateataco.petsandpals.mixin.client;

import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pets report isEffectiveAi() true, so vanilla runs Mob.serverAiStep() for them on the client.
 * AbstractPet.tick() already drives sensing, goals, navigation and the controls there, and before
 * 1.21.2 vanilla's version reads level.getServer().getTickCount() - null on a client level - which
 * crashed the game the moment a pet spawned (found by the self-test, tools/selftest). The method
 * is final, so it's skipped here, for Pets&Pals pets only.
 */
@Mixin(Mob.class)
public abstract class PetServerAiStepMixin {

    @Inject(at = @At("HEAD"), method = "serverAiStep", cancellable = true)
    private void petsandpals$skipOnClient(CallbackInfo ci) {
        //? if <1.21.2 {
        /*Object self = this;
        if (self instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet
                && ((Mob) self).level().isClientSide()) {
            ci.cancel();
        }
        *///?}
    }
}
