package io.github.aaronateataco.petsandpals.mob.ai;

import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * The pet keeps its eyes on its owner so it never loses them. Whenever it has settled
 * (nothing else is moving it), it also turns its whole body round to face the owner,
 * a little at a time, so it is already facing the right way when it sets off again.
 * Replaces vanilla's look-at-player and random-look-around goals, which only glanced at
 * the owner now and then and spent the rest of the time staring at nothing.
 */
public class PetWatchOwnerGoal extends Goal {

    /** Degrees per tick the body turns toward the owner while standing. */
    private static final float BODY_TURN = 9.0F;
    /** Within this many degrees the pet counts as facing the owner and stops turning. */
    private static final float FACING = 25.0F;

    private final AbstractPet pet;
    private final float range;
    private LivingEntity owner;

    public PetWatchOwnerGoal(AbstractPet pet, float range) {
        this.pet = pet;
        this.range = range;
        this.setFlags(EnumSet.of(Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity candidate = this.pet.getOwner();
        if (candidate == null || !candidate.isAlive() || candidate.level() != this.pet.level()) {
            return false;
        }
        if (this.pet.distanceToSqr(candidate) > (double) (this.range * this.range)) {
            return false;
        }
        this.owner = candidate;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    //? if >=1.18 {
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
    //?}

    @Override
    public void stop() {
        this.owner = null;
    }

    @Override
    public void tick() {
        if (this.owner == null) return;
        this.pet.getLookControl().setLookAt(this.owner.getX(), this.owner.getEyeY(), this.owner.getZ());

        // only turn the body while standing: when moving, the walk direction steers it
        if (this.pet.isOrderedToSit() || !this.pet.getNavigation().isDone()
                || this.pet.getMoveControl().hasWanted()) {
            return;
        }
        double dx = this.owner.getX() - this.pet.getX();
        double dz = this.owner.getZ() - this.pet.getZ();
        if (dx * dx + dz * dz < 0.25) return;
        float toOwner = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float off = Mth.wrapDegrees(toOwner - this.pet.yBodyRot);
        if (Math.abs(off) <= FACING) return;
        float step = Math.signum(off) * Math.min(Math.abs(off) - FACING * 0.5F, BODY_TURN);
        float yaw = this.pet.yBodyRot + step;
        this.pet.setYRot(yaw);
        this.pet.yBodyRot = yaw;
    }
}
