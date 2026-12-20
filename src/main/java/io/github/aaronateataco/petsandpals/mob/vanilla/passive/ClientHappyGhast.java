package io.github.aaronateataco.petsandpals.mob.vanilla.passive;

import io.github.aaronateataco.petsandpals.mob.FlyingPet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class ClientHappyGhast extends FlyingPet {
    public ClientHappyGhast(EntityType<? extends @NotNull TamableAnimal> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected int stopDistance() {
        return 3;
    }

    @Override
    protected float heartHeight() {
        return 1.5F;
    }

    /** A real ghast is four blocks across; as a companion it is drawn about a block and a bit. */
    @Override
    public float renderScale() {
        return this.isBaby() ? 0.2375F : 0.3F;
    }

    /** Its tentacles dangle below its body (and below its feet). */
    @Override
    public float modelHangBelow() {
        return this.isBaby() ? 0.6F : 0.75F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return io.github.aaronateataco.petsandpals.mob.SoundCompat.happyGhast();
    }
}
