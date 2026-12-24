package io.github.aaronateataco.petsandpals.mixin.client;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets an "any mob" pet use the voice of the mob it shows (see MimicPet). */
@Mixin(Mob.class)
public interface MobVoiceAccessor {
    @Invoker("getAmbientSound")
    SoundEvent petsandpals$ambientSound();
}
