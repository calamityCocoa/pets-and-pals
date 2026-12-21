package io.github.aaronateataco.petsandpals.mob.vanilla.passive;

import io.github.aaronateataco.petsandpals.mob.GroundPet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class ClientCat extends GroundPet {

    public boolean isOnHead;

    public ClientCat(EntityType<? extends @NotNull TamableAnimal> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected boolean hasSittingPose() {
        return true;
    }

    @Override
    protected int stopDistance() {
        return 2;
    }

    @Override
    protected float heartHeight() {
        return 0.5f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return io.github.aaronateataco.petsandpals.mob.SoundCompat.cat();
    }
}
