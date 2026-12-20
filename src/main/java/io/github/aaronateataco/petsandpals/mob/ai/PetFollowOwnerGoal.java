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
 * Follow goal for pets. Walking: the pet takes its own path toward its owner with a
 * catch-up speed that grows with distance. Sprinting: like a game sidekick it runs with you,
 * dashing out ahead or keeping alongside depending on its mood, but it picks a spot and
 * commits to it instead of being glued to your camera and keys. When it gets there it pulls
 * up, looks back round at you and picks its next spot from where you are now. Lost/stuck
 * handling is in {@link AbstractPet#tick()} so it survives goal restarts.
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

    // sprint run: where the pet is heading, how it feels about it, and the look-back beat
    private enum RunMood { DASH_AHEAD, ALONGSIDE }
    private Vec3 runSpot;
    private RunMood runMood = RunMood.ALONGSIDE;
    private int moodTicks;
    private int runSpotAge;
    private int lookBackTicks;
    private int runSide = 1;
    private Vec3 travelDir;
    private boolean strolling;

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
        if (!this.sprintRun(livingEntity) && !this.walkRun(livingEntity)
                && this.pet.distanceToSqr(livingEntity) < (double) (this.startDistance * this.startDistance)) {
            return false;
        }
        this.owner = livingEntity;
        return true;
    }

    /** Owner has been sprinting about a second: time to run together. */
    private boolean sprintRun(LivingEntity owner) {
        return this.pet.ownerSprintTicks() > 20;
    }

    /**
     * Owner has been walking for a moment: stroll beside and a little ahead of them, where
     * the camera can see the pet, instead of trailing out of sight behind.
     */
    private boolean walkRun(LivingEntity owner) {
        return !this.sprintRun(owner) && this.pet.ownerWalkTicks() > 15 && this.pet.distanceToSqr(owner) < 400.0;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.owner == null) return false;
        if (this.pet.isOrderedToSit() || this.pet.isPassenger() || this.pet.isPerched() || this.pet.isOrbMode()) {
            return false;
        }
        if (this.sprintRun(this.owner) || this.walkRun(this.owner)) return true;
        // don't check navigation.isDone() here - stopping on finished path segments
        // caused constant goal restarts and stuttering at gaps/stairs
        return this.pet.distanceToSqr(this.owner) > (double) (this.stopDistance * this.stopDistance);
    }

    @Override
    public void start() {
        this.timeToRecalcPath = 0;
        this.smoothedBoost = 0.0;
        this.runSpot = null;
        this.travelDir = null;
        this.lookBackTicks = 0;
    }

    @Override
    public void stop() {
        this.owner = null;
        this.pet.getNavigation().stop();
        this.clearAlongsideBoost();
        this.boosted = false;
    }

    @Override
    public void tick() {
        this.updateSprintBoost();
        if (this.sprintRun(this.owner) || this.walkRun(this.owner)) {
            this.tickRun(!this.sprintRun(this.owner));
            return;
        }
        this.runSpot = null;
        // eyes on the owner the whole way, so it never loses them
        this.pet.getLookControl().setLookAt(this.owner, 10.0F, (float) this.pet.getMaxHeadXRot());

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
     * Running with a sprinting owner. The pet keeps a spot to run to, worked out from the
     * owner's heading averaged over about a second (so a quick strafe or flick of the
     * mouse doesn't yank it), and only picks a new one when it has arrived, when the spot
     * has fallen behind the owner, or after a few seconds. Its mood decides the spot:
     * dashing well out in front (up to ten blocks, where you can see it) or keeping
     * alongside. On arriving it pulls up for a moment, looks back round at you, then sets
     * off again.
     */
    private void tickRun(boolean walking) {
        Vec3 vel = new Vec3(this.owner.getDeltaMovement().x, 0.0, this.owner.getDeltaMovement().z);
        if (vel.lengthSqr() > 1.0e-4) {
            Vec3 dir = vel.normalize();
            this.travelDir = this.travelDir == null ? dir : this.travelDir.scale(0.93).add(dir.scale(0.07)).normalize();
        } else if (this.travelDir == null) {
            Vec3 look = Vec3.directionFromRotation(0.0F, this.owner.getYRot());
            this.travelDir = new Vec3(look.x, 0.0, look.z).normalize();
        }
        if (walking != this.strolling) {
            // switched between walking and sprinting: rethink where to be
            this.strolling = walking;
            this.runSpot = null;
        }
        if (--this.moodTicks <= 0) {
            this.runMood = this.pet.getRandom().nextInt(3) == 0 ? RunMood.ALONGSIDE : RunMood.DASH_AHEAD;
            this.moodTicks = 160 + this.pet.getRandom().nextInt(200);
            this.runSpot = null;
        }

        // look-back beat: slow up, turn round to find you, then go again
        if (this.lookBackTicks > 0) {
            this.lookBackTicks--;
            this.pet.getLookControl().setLookAt(this.owner, 30.0F, (float) this.pet.getMaxHeadXRot());
            if (this.lookBackTicks > 6) {
                this.pet.getNavigation().stop();
                return;
            }
        }

        this.runSpotAge++;
        boolean replan = this.runSpot == null || this.runSpotAge > 70;
        if (!replan) {
            double toSpotX = this.runSpot.x - this.pet.getX();
            double toSpotZ = this.runSpot.z - this.pet.getZ();
            boolean arrived = toSpotX * toSpotX + toSpotZ * toSpotZ < 2.25;
            // spot now behind the owner (they turned): don't run back to it
            Vec3 ownerToSpot = this.runSpot.subtract(this.owner.position());
            boolean behind = ownerToSpot.x * this.travelDir.x + ownerToSpot.z * this.travelDir.z < -0.5;
            if (arrived && !this.strolling && this.runMood == RunMood.DASH_AHEAD && this.lookBackTicks == 0) {
                this.lookBackTicks = 14 + this.pet.getRandom().nextInt(10);
            }
            replan = arrived || behind;
        }
        if (replan) {
            this.runSpot = this.pickRunSpot();
            this.runSpotAge = 0;
            this.timeToRecalcPath = 0;
        }

        if (this.lookBackTicks == 0) {
            // eyes ahead while it runs, a glance back now and then
            if (this.pet.getRandom().nextInt(walking ? 35 : 50) == 0) this.lookBackTicks = 8;
            Vec3 ahead = this.pet.position().add(this.travelDir.scale(4.0)).add(0.0, this.pet.getEyeHeight(), 0.0);
            this.pet.getLookControl().setLookAt(ahead.x, ahead.y, ahead.z);
        }
        if (--this.timeToRecalcPath > 0) return;
        this.timeToRecalcPath = this.adjustedTickDelay(6);
        double speed = this.speedModifier * AbstractPet.speedMultiplier.getAsDouble() * MAX_CATCH_UP_BOOST;
        if (walking) {
            // a stroll: just quick enough to get to its spot and keep pace, no dashing
            double gx = this.runSpot.x - this.pet.getX();
            double gz = this.runSpot.z - this.pet.getZ();
            double gap = Math.sqrt(gx * gx + gz * gz);
            speed = this.speedModifier * AbstractPet.speedMultiplier.getAsDouble()
                    * PetMath.clamp(0.95 + gap * 0.2, 0.95, MAX_CATCH_UP_BOOST);
        }
        double y = this.runSpot.y + this.pet.followYOffset();
        boolean pathed;
        try {
            pathed = this.pet.getNavigation().moveTo(this.runSpot.x, y, this.runSpot.z, speed);
        } catch (Exception e) {
            pathed = false;
        }
        if (!pathed || this.pet.getNavigation().isDone()) {
            this.steerDirectly(this.runSpot.x, y, this.runSpot.z, speed);
        }
    }

    /** Where to run to next, from the owner's position and smoothed heading and the pet's mood. */
    private Vec3 pickRunSpot() {
        Vec3 forward = this.travelDir;
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
        // stay on whichever side the pet is already on, mostly
        Vec3 toPet = this.pet.position().subtract(this.owner.position());
        double lateral = toPet.x * right.x + toPet.z * right.z;
        if (Math.abs(lateral) > 0.8) this.runSide = lateral > 0 ? 1 : -1;
        else if (this.pet.getRandom().nextInt(4) == 0) this.runSide = -this.runSide;
        double ahead;
        double side;
        if (this.strolling) {
            // walking: a few blocks ahead and a little to one side. Closer than about three
            // blocks a ground pet sits below the bottom of the screen (and wider than about a
            // block and a half it drifts off the side), so that's where it stays in view
            ahead = 3.2 + this.pet.getRandom().nextDouble() * 1.6;
            side = (0.7 + this.pet.getRandom().nextDouble() * 0.7) * this.runSide;
        } else if (this.runMood == RunMood.DASH_AHEAD) {
            ahead = 5.0 + this.pet.getRandom().nextDouble() * 5.0;
            side = (0.5 + this.pet.getRandom().nextDouble() * 2.0) * this.runSide;
        } else {
            ahead = 1.0 + this.pet.getRandom().nextDouble() * 1.5;
            side = 1.6 * this.runSide;
        }
        Vec3 spot = this.owner.position().add(forward.scale(ahead)).add(right.scale(side));
        if (!this.pet.canFitAt(spot.x, this.owner.getY() + Math.max(0.1, this.pet.followYOffset()), spot.z)) {
            Vec3 other = this.owner.position().add(forward.scale(ahead)).add(right.scale(-side));
            if (this.pet.canFitAt(other.x, this.owner.getY() + Math.max(0.1, this.pet.followYOffset()), other.z)) {
                this.runSide = -this.runSide;
                return new Vec3(other.x, this.owner.getY(), other.z);
            }
            // tight spot (tunnel, path): single file just ahead
            spot = this.owner.position().add(forward.scale(2.5));
        }
        return new Vec3(spot.x, this.owner.getY(), spot.z);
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
            // sized by how far the pet is from where it wants to be (its run spot), so it
            // can actually get out ahead of a sprinting player
            Vec3 goal = this.runSpot != null ? this.runSpot : this.owner.position();
            double dx = goal.x - this.pet.getX();
            double dz = goal.z - this.pet.getZ();
            double gap = Math.sqrt(dx * dx + dz * dz);
            target = PetMath.clamp(0.45 + gap * 0.12, 0.45, MAX_SPRINT_BOOST);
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
