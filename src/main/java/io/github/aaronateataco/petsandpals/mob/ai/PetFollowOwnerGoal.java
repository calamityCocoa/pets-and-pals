package io.github.aaronateataco.petsandpals.mob.ai;

import io.github.aaronateataco.petsandpals.PetMath;
import io.github.aaronateataco.petsandpals.mob.AbstractPet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;

/**
 * Follow goal for pets. The pet walks its own path toward its owner with a catch-up speed
 * that grows with distance, and gets a temporary speed boost while the owner sprints so it
 * can keep up. It never mirrors the owner's movement keys: it is its own creature that
 * chases you, not a puppet locked to your camera. Lost/stuck handling is in
 * {@link AbstractPet#tick()} so it survives goal restarts.
 */
public class PetFollowOwnerGoal extends Goal {

    private static final double MAX_CATCH_UP_BOOST = 1.75;
    // transient speed modifier while the owner sprints, so the pet can keep pace
    //? if >=1.21.11 {
    private static final Identifier ALONGSIDE_SPEED_ID = Identifier.fromNamespaceAndPath("pets-and-pals", "run_alongside_boost");
    //?} else {
    /*// attribute modifiers were keyed by UUID before 1.21
    private static final java.util.UUID ALONGSIDE_SPEED_ID = java.util.UUID.nameUUIDFromBytes("pets-and-pals:run_alongside_boost".getBytes());
    *///?}
    private static final double MAX_SPRINT_BOOST = 1.6;

    private final AbstractPet pet;
    private final double speedModifier;
    private final float startDistance;
    private final float stopDistance;
    private LivingEntity owner;
    private int timeToRecalcPath;
    private double smoothedBoost;
    private boolean boosted;

    public PetFollowOwnerGoal(AbstractPet pet, double speedModifier, float startDistance, float stopDistance) {
        this.pet = pet;
        this.speedModifier = speedModifier;
        this.startDistance = startDistance;
        this.stopDistance = stopDistance;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity livingEntity = this.pet.getOwner();
        if (livingEntity == null || livingEntity.isSpectator()) {
            return false;
        }
        if (this.pet.isOrderedToSit() || this.pet.isPassenger() || this.pet.isPerched() || this.pet.isOrbMode()) {
            return false;
        }
        if (this.pet.distanceToSqr(livingEntity) < (double) (this.startDistance * this.startDistance)) {
            return false;
        }
        this.owner = livingEntity;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.pet.isOrderedToSit() || this.pet.isPassenger() || this.pet.isPerched() || this.pet.isOrbMode()) {
            return false;
        }
        // don't check navigation.isDone() here - stopping on finished path segments
        // caused constant goal restarts and stuttering at gaps/stairs
        return this.pet.distanceToSqr(this.owner) > (double) (this.stopDistance * this.stopDistance);
    }

    @Override
    public void start() {
        this.timeToRecalcPath = 0;
        this.smoothedBoost = 0.0;
    }

    @Override
    public void stop() {
        this.owner = null;
        this.pet.getNavigation().stop();
        this.clearAlongsideBoost();
    }

    @Override
    public void tick() {
        // eyes on the owner the whole way, so it never loses them
        this.pet.getLookControl().setLookAt(this.owner, 10.0F, (float) this.pet.getMaxHeadXRot());
        this.updateSprintBoost();

        if (--this.timeToRecalcPath > 0) {
            return;
        }
        this.timeToRecalcPath = this.adjustedTickDelay(10);

        double distance = Math.sqrt(this.pet.distanceToSqr(this.owner));
        double boost = PetMath.clamp(1.0 + (distance - this.stopDistance) * 0.09, 1.0, MAX_CATCH_UP_BOOST);
        double speed = this.speedModifier * AbstractPet.speedMultiplier.getAsDouble() * boost;
        Vec3 target = this.owner.position();
        boolean pathed;
        try {
            pathed = this.pet.getNavigation().moveTo(
                    target.x,
                    target.y + this.pet.followYOffset(),
                    target.z,
                    speed);
        } catch (Exception e) {
            // some snapshots have server-only casts inside client pathfinding
            pathed = false;
        }
        if (!pathed || this.pet.getNavigation().isDone()) {
            // pathfinding unavailable (or no path): steer straight at the owner, hopping
            // steps and stopping at cliffs
            this.steerDirectly(target.x, target.y + this.pet.followYOffset(), target.z, speed);
        }
    }

    /**
     * While the owner sprints (after about a second), the pet gets a speed boost that grows
     * with how far behind it is, eased so the pace never visibly steps. Only its speed
     * changes: where it goes is still its own path to the owner.
     */
    private void updateSprintBoost() {
        boolean sprinting = this.pet.ownerSprintTicks() > 20;
        double target = 0.0;
        if (sprinting) {
            double distance = Math.sqrt(this.pet.distanceToSqr(this.owner));
            target = PetMath.clamp(0.35 + (distance - this.stopDistance) * 0.12, 0.35, MAX_SPRINT_BOOST);
        }
        this.smoothedBoost = Mth.lerp(0.15, this.smoothedBoost, target);
        if (this.smoothedBoost < 0.02 && !sprinting) {
            if (this.boosted) {
                this.clearAlongsideBoost();
                this.boosted = false;
            }
            return;
        }
        this.boosted = true;
        //? if >=1.21.11 {
        AttributeModifier modifier = new AttributeModifier(
                ALONGSIDE_SPEED_ID, this.smoothedBoost, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        //?} else {
        /*AttributeModifier modifier = new AttributeModifier(
                ALONGSIDE_SPEED_ID, "run_alongside_boost", this.smoothedBoost, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        *///?}
        this.applyAlongsideBoost(Attributes.MOVEMENT_SPEED, modifier);
        this.applyAlongsideBoost(Attributes.FLYING_SPEED, modifier);
    }

    // direct move-control steering with water and step/gap handling
    private void steerDirectly(double tx, double ty, double tz, double speed) {
        this.pet.getMoveControl().setWantedPosition(tx, ty, tz, speed);
        if (this.pet.followYOffset() > 0.0F) return;
        if (this.pet.isInWater()) {
            this.pet.setDeltaMovement(this.pet.getDeltaMovement().add(0.0, 0.05, 0.0));
            this.pet.getJumpControl().jump();
        } else if (this.pet.onGround()) {
            double dx = tx - this.pet.getX();
            double dz = tz - this.pet.getZ();
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len > 0.01) {
                BlockPos ahead = BlockPos.containing(
                        this.pet.getX() + dx / len * 0.9, this.pet.getY() + 0.1, this.pet.getZ() + dz / len * 0.9);
                boolean blocked = this.blocksPath(ahead);
                boolean headroom = this.pet.level().getBlockState(ahead.above())
                        .getCollisionShape(this.pet.level(), ahead.above()).isEmpty();
                if ((blocked && headroom) || this.pet.horizontalCollision) {
                    this.pet.getJumpControl().jump();
                } else if (this.dropDepth(this.pet.getX() + dx / len, this.pet.getZ() + dz / len) > 4) {
                    // pit rule: don't walk off drops deeper than 3 blocks
                    this.pet.getMoveControl().setWantedPosition(
                            this.pet.getX(), this.pet.getY(), this.pet.getZ(), 0.0);
                }
            }
        }
    }

    /** Anything the pet can't just walk onto: taller than step height (carpets, plates don't count). */
    private boolean blocksPath(BlockPos pos) {
        net.minecraft.world.phys.shapes.VoxelShape shape =
                this.pet.level().getBlockState(pos).getCollisionShape(this.pet.level(), pos);
        return !shape.isEmpty() && shape.max(Direction.Axis.Y) > 0.5;
    }

    /** Blocks of air below foot level at (x, z), capped at 5. */
    private int dropDepth(double x, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(
                Mth.floor(x), Mth.floor(this.pet.getY() + 0.1) - 1, Mth.floor(z));
        for (int d = 0; d < 5; d++) {
            if (!this.pet.level().getBlockState(pos).getCollisionShape(this.pet.level(), pos).isEmpty()) {
                return d;
            }
            pos.move(0, -1, 0);
        }
        return 5;
    }

    private void applyAlongsideBoost(Holder<Attribute> attribute, AttributeModifier modifier) {
        AttributeInstance instance = this.pet.getAttribute(attribute);
        if (instance != null) {
            //? if >=1.20.5 {
            instance.addOrUpdateTransientModifier(modifier);
            //?} else {
            /*instance.removeModifier(modifier.getId());
            instance.addTransientModifier(modifier);
            *///?}
        }
    }

    private void clearAlongsideBoost() {
        for (Holder<Attribute> attribute : java.util.List.of(Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED)) {
            AttributeInstance instance = this.pet.getAttribute(attribute);
            //? if >=1.21.11 {
            if (instance != null && instance.hasModifier(ALONGSIDE_SPEED_ID)) {
            //?} else {
            /*if (instance != null && instance.getModifier(ALONGSIDE_SPEED_ID) != null) {
            *///?}
                instance.removeModifier(ALONGSIDE_SPEED_ID);
            }
        }
    }


}
