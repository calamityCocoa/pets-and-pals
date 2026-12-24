package io.github.aaronateataco.petsandpals.mob;

import io.github.aaronateataco.petsandpals.PetMath;
import io.github.aaronateataco.petsandpals.mob.ai.PetFollowOwnerGoal;
import io.github.aaronateataco.petsandpals.mob.ai.PetWatchOwnerGoal;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.function.DoubleSupplier;

/**
 * Abstract class that extends {@link TamableAnimal}, providing multiple utilities
 * so that each class doesn't have to define the same logic. <p> When creating a custom entity,
 * always extend either {@link GroundPet}, {@link FlyingPet}, or {@link SlimeLikePet},
 * unless adding custom movement logic,
 * as this file does not contain custom movement logic for the entities.
 * <p> When creating a custom mob, always extend this class, as using the built-in
 * {@link GroundPet} or {@link FlyingPet} logic breaks them when acting as normal mobs.
 *
 * @see FlyingPet
 * @see GroundPet
 */
public abstract class AbstractPet extends TamableAnimal {

    /** "Pet Speed" config multiplier, wired up in Central (this class can't see the client config). */
    public static DoubleSupplier speedMultiplier = () -> 1.0;

    /** "Pet Volume" config value, 0 = muted. */
    public static DoubleSupplier soundVolume = () -> 1.0;
    /** Whether pets are babies (the "baby" skin / Menagerie toggle); set from the client config. */
    public static java.util.function.BooleanSupplier babyMode = () -> false;

    /** "Lively moods" setting: idle pottering, naps, reactions and tricks (see PetLife). */
    public static java.util.function.BooleanSupplier lifelike = () -> true;

    /** Adds friendship points to the active pet, wired up by Friendship on the client. */
    public static java.util.function.IntConsumer friendshipGain = n -> {};

    /** The active pet's friendship level (0-4), wired up by Friendship on the client. */
    public static java.util.function.IntSupplier friendshipLevel = () -> 0;

    /** True while in first person, wired up in Central. */
    public static java.util.function.BooleanSupplier firstPersonView = () -> true;

    /** Raft wood style index (see PetRaftBlock.WOODS), wired up in Central. */
    public static java.util.function.IntSupplier raftStyle = () -> 1;

    /** Cushion dye index (see PetRaftBlock.DYES; NO_CUSHION = bare deck), wired up in Central. */
    public static java.util.function.IntSupplier cushionColor = () -> io.github.aaronateataco.petsandpals.mob.PetRaftBlock.NO_CUSHION;

    /** Adds an entity to the client level, wired up in Central. */
    public static java.util.function.Consumer<net.minecraft.world.entity.Entity> clientEntitySpawner = e -> {};
    /** The sound a mob makes now and then, or null; wired up in Central (it's protected in Mob). */
    public static java.util.function.Function<net.minecraft.world.entity.LivingEntity, net.minecraft.sounds.SoundEvent> mobVoice = mob -> null;
    /** Opens the pet's interaction menu (wired up in Central; this class can't see client screens). */
    public static java.util.function.Consumer<AbstractPet> openInteractMenu = pet -> {};

    /** @deprecated only the legacy custom mob tick logic uses this. */
    @Deprecated
    protected int waitingTime = 0;

    private boolean perched = false;
    private int combatPerchTimer = 0;
    private int ownerSprintTicks = 0;
    private int ownerWalkTicks = 0;
    private int sprintGraceTicks = 0;
    private boolean orbMode = false;
    private boolean rafted = false;
    // set each frame by the renderer: true while the pet would block the camera's view
    private boolean cameraHidden = false;
    private int outOfViewTicks = 0;
    private int stuckScore = 0;
    private double lastTrackedDistanceSqr = 0.0;
    private boolean openArea = false;
    private boolean wasFighting = false;
    private boolean fightHadMonsters = false;
    private int fightEndedTick = -1000;
    private final PetLife life = new PetLife(this);
    private final PetBody body = new PetBody();
    private float lastBodyYaw;

    protected AbstractPet(EntityType<? extends @NotNull TamableAnimal> type, Level level) {
        super(type, level);
        this.setSpeed(0.5f);
        this.copyVanillaAttributes(type);
        // Mob only calls registerGoals() on ServerLevel, so do it here. Not via the
        // overridable registerGoals() - some custom mobs override that with server-only
        // goals (BreedGoal casts to ServerLevel) that crash on the client.
        if (level != null && level.isClientSide() && this.usesGoalMovement()) {
            this.registerDefaultPetGoals();
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, 8.0F)
                .add(Attributes.MOVEMENT_SPEED, 0.25F)
                .add(Attributes.FLYING_SPEED, 0.4F);
    }

    /** Copies movement speeds from the same-named vanilla mob, if one exists. */
    @SuppressWarnings("unchecked")
    private void copyVanillaAttributes(EntityType<?> type) {
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        EntityType<?> vanillaType = BuiltInRegistries.ENTITY_TYPE
                .getOptional(Identifier.withDefaultNamespace(id.getPath()))
                .orElse(null);
        if (vanillaType == null || vanillaType == type) return;
        AttributeSupplier vanilla;
        try {
            vanilla = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) vanillaType);
        } catch (Exception e) {
            return;
        }
        this.copyAttribute(vanilla, Attributes.MOVEMENT_SPEED);
        this.copyAttribute(vanilla, Attributes.FLYING_SPEED);
        //? if >=1.20.5 {
        this.copyAttribute(vanilla, Attributes.STEP_HEIGHT);
        //?}
    }

    private void copyAttribute(AttributeSupplier vanilla, Holder<Attribute> attribute) {
        if (!vanilla.hasAttribute(attribute)) return;
        AttributeInstance instance = this.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(vanilla.getBaseValue(attribute));
        }
    }

    /** True for goal/navigation-driven pets; custom mobs with their own tick logic return false. */
    protected boolean usesGoalMovement() {
        return false;
    }

    // the pet is a companion, not an obstacle - it should never shove the owner off
    // course or block a doorway/boat, so it doesn't push or get pushed by anything.
    // canBeCollidedWith matters too: boats push away anything where either is true
    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(@org.jetbrains.annotations.NotNull net.minecraft.world.entity.Entity entity) {
        return false;
    }

    /** Bouncy floaters like the blaze: slow fall, hops along the ground while moving. */
    protected boolean airHops() {
        return false;
    }

    /** Client-side pets need this true or vanilla skips all their AI. */
    @Override
    public boolean isEffectiveAi() {
        return this.usesGoalMovement() || super.isEffectiveAi();
    }

    // vanilla serverAiStep() is skipped for pets on the client: see mixin.client.PetServerAiStepMixin

    //? if >=1.21.11 {
    /** Lets travel() run for this client-only entity (no server packets are coming). */
    @Override
    protected boolean isLocalClientAuthoritative() {
        return this.usesGoalMovement() || super.isLocalClientAuthoritative();
    }
    //?}

    private void registerDefaultPetGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        // above following: a dropped item is worth a detour (it gives up past 20 blocks)
        this.goalSelector.addGoal(1, new PetLife.FetchGoal(this));
        this.goalSelector.addGoal(2, new PetFollowOwnerGoal(this, 1.0, this.stopDistance() + 2.0f, this.stopDistance()));
        this.goalSelector.addGoal(3, new PetLife.PotterGoal(this));
        // keeps an eye on the owner at all times and turns to face them when settled
        this.goalSelector.addGoal(4, new PetWatchOwnerGoal(this, 24.0F));
    }

    @Override
    public void tick() {
        // combat bookkeeping keeps running while tucked away in the star, or the
        // timer would freeze and the pet never comes back out
        if (this.orbMode && this.level().isClientSide() && this.isAlive()) {
            if (this.combatPerchTimer > 0) this.combatPerchTimer--;
            if (this.tickCount % 10 == 0 && this.getOwner() instanceof Player tuckOwner
                    && this.ownerInCombat(tuckOwner)) {
                this.combatPerchTimer = 70;
            }
        }

        // combat tuck: perch behind the shoulder while the owner is fighting
        if (this.usesGoalMovement() && this.level().isClientSide() && this.isAlive() && !this.isPassenger()
                && !this.orbMode && !this.rafted) {
            // sprint tracking lives here so goal restarts can't reset it; one-tick sprint
            // flickers (wall bumps, entity contact) get a short grace instead of a reset
            LivingEntity sprintOwner = this.getOwner();
            if (sprintOwner != null && sprintOwner.isSprinting()) {
                this.ownerSprintTicks++;
                this.sprintGraceTicks = 8;
            } else if (this.sprintGraceTicks > 0) {
                this.sprintGraceTicks--;
            } else {
                this.ownerSprintTicks = 0;
            }
            // walking (not just standing or turning on the spot): the pet strolls where you can see it
            if (sprintOwner != null) {
                double mx = sprintOwner.getX() - sprintOwner.xo;
                double mz = sprintOwner.getZ() - sprintOwner.zo;
                if (mx * mx + mz * mz > 0.0049) this.ownerWalkTicks = Math.min(this.ownerWalkTicks + 1, 1000);
                else this.ownerWalkTicks = Math.max(0, this.ownerWalkTicks - 3);
            } else {
                this.ownerWalkTicks = 0;
            }
            if (this.tickCount % 10 == 0 && this.getOwner() instanceof Player ownerPlayer
                    && this.ownerInCombat(ownerPlayer)) {
                this.combatPerchTimer = 70;
            }
            boolean shouldTuck = this.combatPerchTimer > 0;
            if (this.combatPerchTimer > 0) this.combatPerchTimer--;
            if (this.followYOffset() > 0.0F) {
                // flyers hover behind the shoulder
                if (shouldTuck != this.perched) {
                    this.setPerched(shouldTuck);
                }
            } else if (shouldTuck) {
                // land pets can't float - tuck into the star instead
                this.enterOrbMode();
            }

            // ferry: a land pet swimming after a distant owner gets a raft popped in
            if (!this.perched && !this.rafted && !this.orbMode && this.followYOffset() <= 0.0F
                    && this.isInWater() && this.getOwner() instanceof Player swimOwner
                    && swimOwner.level() == this.level() && this.distanceToSqr(swimOwner) > 16.0) {
                this.setRafted(true);
                this.transitionEffects();
                clientEntitySpawner.accept(PetRaft.createFerry(this.level(), this));
            }

            // pet raft: when the owner boards a boat, a raft floats alongside for the
            // pet - flyers don't need one, they just fly along
            if (!this.perched && !this.rafted && !this.orbMode && this.followYOffset() <= 0.0F
                    && this.getOwner() instanceof Player boatOwner
                    && boatOwner.getVehicle() instanceof net.minecraft.world.entity.vehicle.boat.AbstractBoat boat
                    && boatOwner.level() == this.level()) {
                this.setRafted(true);
                this.transitionEffects();
                clientEntitySpawner.accept(PetRaft.create(this.level(), this, boat));
            }

            // keep-the-pet-close tracking. Rule: never reposition while the player is
            // facing the pet's location, even if it's occluded.
            if (!this.perched) {
                LivingEntity trackedOwner = this.getOwner();
                if (trackedOwner != null && trackedOwner.level() == this.level()) {
                    if (this.tickCount % 20 == 0) {
                        this.openArea = this.level().canSeeSky(this.blockPosition());
                    }
                    // flyer ceiling: sink back down if too far above the owner
                    if (this.followYOffset() > 0.0F && this.getY() > trackedOwner.getY() + 3.5) {
                        this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.04, 0.0));
                    }
                    double distSqr = this.distanceToSqr(trackedOwner);
                    // open sky (fields, beaches) means no walls to get lost behind or tight
                    // gaps to get stuck in, so the pet can range farther before being reeled
                    // in - under a roof/underground it stays on the original short leash
                    double hardLeash = this.openArea ? 36.0 : 20.0;
                    if (distSqr > hardLeash * hardLeash) {
                        // hard leash - past this the pet is a speck and risks chunk unload
                        this.repositionToOwner();
                        this.outOfViewTicks = 0;
                        this.stuckScore = 0;
                    } else if (this.ownerInViewCone()) {
                        this.outOfViewTicks = 0;
                        this.stuckScore = 0;
                    } else {
                        double farRing = this.stopDistance() + (this.openArea ? 10.0 : 2.0);
                        if (distSqr > farRing * farRing) this.outOfViewTicks++;
                        else this.outOfViewTicks = 0;
                        if (this.tickCount % 20 == 0) {
                            if (distSqr > 64.0 && distSqr > this.lastTrackedDistanceSqr - 4.0) this.stuckScore++;
                            else this.stuckScore = 0;
                            this.lastTrackedDistanceSqr = distSqr;
                        }
                        int outOfViewLimit = this.openArea ? 100 : 40;
                        if (this.outOfViewTicks >= outOfViewLimit || this.stuckScore >= 3) {
                            this.repositionToOwner();
                            this.outOfViewTicks = 0;
                            this.stuckScore = 0;
                        }
                    }
                }
            }
        }

        // serverAiStep is server-only in vanilla, so drive the AI ourselves.
        // Runs before super.tick() so travel() sees fresh inputs this tick.
        if (this.usesGoalMovement() && this.level().isClientSide() && this.isAlive()
                && !this.isPassenger() && !this.perched && !this.orbMode && !this.rafted) {
            this.getSensing().tick();
            this.goalSelector.tick();
            this.life.beforeControls(this.getOwner());
            this.getNavigation().tick();
            float yawBeforeMove = this.getYRot();
            // read before ticking: the move control drops back to WAIT once it has applied a target
            boolean steering = this.getMoveControl().hasWanted();
            this.getMoveControl().tick();
            if (steering) this.easeTurn(yawBeforeMove);
            this.getLookControl().tick();
            this.getJumpControl().tick();

            // air hoppers (blaze) bounce along instead of walking: hop whenever
            // moving on the ground, drift down slowly like the real mob
            if (this.airHops()) {
                Vec3 motion = this.getDeltaMovement();
                if (!this.onGround() && motion.y < 0.0) {
                    this.setDeltaMovement(motion.multiply(1.0, 0.6, 1.0));
                }
                if (this.onGround() && this.getMoveControl().hasWanted()) {
                    this.getJumpControl().jump();
                }
            }
        }

        super.tick();
        if (!this.usesGoalMovement()) return;

        if (this.perched) {
            this.tickPerched();
        }

        // personality: reactions, naps and tricks, only while the pet is out and about
        if (this.level().isClientSide() && this.isAlive()) {
            // cheer when a real fight ends (monsters were around), not when a sword is put away
            boolean fighting = this.combatPerchTimer > 0;
            if (fighting && !this.fightHadMonsters && this.tickCount % 20 == 0 && this.getOwner() != null
                    && !this.level().getEntitiesOfClass(Monster.class, this.getOwner().getBoundingBox().inflate(12.0)).isEmpty()) {
                this.fightHadMonsters = true;
            }
            if (this.wasFighting && !fighting) {
                if (this.fightHadMonsters) this.fightEndedTick = this.tickCount;
                this.fightHadMonsters = false;
            }
            this.wasFighting = fighting;
            if (!this.isPassenger() && !this.perched && !this.orbMode && !this.rafted) {
                if (this.tickCount - this.fightEndedTick < 80) {
                    this.fightEndedTick = -1000;
                    this.life.onFightOver();
                }
                this.life.tick(this.getOwner());
            }
            boolean planted = this.onGround() || this.isInWater() || this.followYOffset() > 0.0F
                    || this.isPassenger() || this.perched || this.orbMode || this.rafted;
            this.body.setSettled(this.isInSittingPose() && !this.hasSittingPose());
            this.body.tick(lifelike.getAsBoolean(), planted, this.getDeltaMovement().y,
                    Mth.wrapDegrees(this.yBodyRot - this.lastBodyYaw), this.life.isNapping());
            this.lastBodyYaw = this.yBodyRot;
        }

        float volume = (float) soundVolume.getAsDouble();
        if (volume > 0.0f && this.random.nextInt(60 * 20) == 0) {
            net.minecraft.sounds.SoundEvent voice = this.getAmbientSound();
            if (voice != null) this.level().playLocalSound(this, voice, SoundSource.NEUTRAL, volume, 1.0f);
        }
    }

    /** The pet's personality: reactions, naps and tricks. */
    public PetLife life() {
        return this.life;
    }

    /** Whether the model has a sitting pose of its own; other pets hunker down instead. */
    protected boolean hasSittingPose() {
        return false;
    }

    /** The pet's body language: breathing, leaning, shaking itself dry, flips. */
    public PetBody body() {
        return this.body;
    }

    /** Perched = floating behind the owner's shoulder during combat. */
    public boolean isPerched() {
        return this.perched;
    }

    public void setPerched(boolean perched) {
        this.perched = perched;
        this.noPhysics = perched;
        this.setNoGravity(perched);
        this.getNavigation().stop();
        if (!perched) {
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    /**
     * Vanilla move control swings the body up to 90 degrees a tick toward its target, so
     * the pet snapped between headings like it was steered with arrow keys. This caps the
     * turn rate so the pet curves round instead, and slows it while it is still facing
     * well away from where it's heading, the way an animal turns before it sets off.
     */
    private void easeTurn(float yawBefore) {
        boolean pacing = this.ownerSprintTicks > 20;
        float maxTurn = pacing ? 22.0F : 11.0F;
        float turned = Mth.wrapDegrees(this.getYRot() - yawBefore);
        if (Math.abs(turned) > maxTurn) {
            float yaw = yawBefore + Math.signum(turned) * maxTurn;
            this.setYRot(yaw);
            this.yBodyRot = yaw;
        }
        double dx = this.getMoveControl().getWantedX() - this.getX();
        double dz = this.getMoveControl().getWantedZ() - this.getZ();
        if (dx * dx + dz * dz < 1.0e-4) return;
        float wantedYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float off = Math.abs(Mth.wrapDegrees(wantedYaw - this.getYRot()));
        if (!pacing && off > 45.0F) {
            // 45 degrees off: full speed; 135+ off: nearly turning on the spot
            float slow = PetMath.clamp(1.0F - (off - 45.0F) / 100.0F, 0.15F, 1.0F);
            this.setSpeed(this.getSpeed() * slow);
        }
    }

    /** Extra size for the drawn model, for mobs far too big to follow you around at full size. */
    public float renderScale() {
        return 1.0F;
    }

    /**
     * How far (in blocks) the drawn model hangs below the pet's feet, like a ghast's
     * tentacles. The Menagerie stands the preview on this so it stays inside the stage.
     */
    public float modelHangBelow() {
        return 0.0F;
    }

    /** True while the pet is hidden because it would block the camera (see the renderers). */
    public boolean isCameraHidden() {
        return this.cameraHidden;
    }

    public void setCameraHidden(boolean cameraHidden) {
        this.cameraHidden = cameraHidden;
    }

    /** Follow height above the owner's feet; 0 for ground pets. */
    public float followYOffset() {
        return 0.0F;
    }

    /** Ticks the owner has kept walking (eases off quickly when they stop). */
    public int ownerWalkTicks() {
        return this.ownerWalkTicks;
    }

    /** How many consecutive ticks the owner has been sprinting. */
    public int ownerSprintTicks() {
        return this.ownerSprintTicks;
    }

    /** True while standing on the boat-side raft (see PetRaft). */
    public boolean isRafted() {
        return this.rafted;
    }

    public void setRafted(boolean rafted) {
        this.rafted = rafted;
        this.getNavigation().stop();
        if (!rafted) {
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    /** Ghost form: used when there's nowhere valid to reposition (see PetOrb). */
    public boolean isOrbMode() {
        return this.orbMode;
    }

    /** True while the owner is fighting; the orb won't reform the pet during this. */
    public boolean isCombatTucked() {
        return this.combatPerchTimer > 0;
    }

    public void enterOrbMode() {
        if (this.orbMode || this.perched || !this.level().isClientSide() || this.isRemoved()) {
            return;
        }
        this.orbMode = true;
        this.setInvisible(true);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.transitionEffects();
        clientEntitySpawner.accept(PetOrb.create(this.level(), this));
    }

    /** Called by the orb when it found a valid spot: become the pet again there. */
    public void exitOrbMode(Vec3 spot) {
        this.orbMode = false;
        this.setInvisible(false);
        this.noPhysics = false;
        this.setNoGravity(false);
        this.setDeltaMovement(Vec3.ZERO);
        this.snapTo(spot.x, spot.y, spot.z, this.getYRot(), 0.0F);
    }

    /** Is the owner facing the pet's location? (75 degree cone, ignores line of sight on purpose.) */
    public boolean ownerInViewCone() {
        LivingEntity owner = this.getOwner();
        if (owner == null) return false;
        Vec3 view = Vec3.directionFromRotation(0.0F, owner.getYHeadRot());
        Vec3 toPet = this.position().subtract(owner.getEyePosition());
        Vec3 flat = new Vec3(toPet.x, 0.0, toPet.z);
        if (flat.lengthSqr() < 1.0e-4) return true;
        return new Vec3(view.x, 0.0, view.z).normalize().dot(flat.normalize()) > 0.2588;
    }

    /** Reposition to an exact spot if the pet fits there. */
    public boolean tryRepositionTo(double x, double y, double z) {
        if (!this.fitsAt(this.level(), x, y, z)) return false;
        this.transitionEffects();
        this.getNavigation().stop();
        this.finishReposition(x, y, z);
        return true;
    }

    /** Move the pet to a safe spot inside the owner's view, with a small effect. */
    public void repositionToOwner() {
        LivingEntity owner = this.getOwner();
        if (owner == null || !this.level().isClientSide() || owner.level() != this.level()) {
            return;
        }
        this.transitionEffects();
        this.getNavigation().stop();

        Level level = this.level();
        for (int attempt = 0; attempt < 12; attempt++) {
            float yaw = owner.getYHeadRot() + (this.random.nextFloat() * 80.0F - 40.0F);
            Vec3 direction = Vec3.directionFromRotation(0.0F, yaw);
            double distance = 2.5 + this.random.nextDouble() * 2.0;
            double x = owner.getX() + direction.x * distance;
            double z = owner.getZ() + direction.z * distance;

            if (this.followYOffset() > 0.0F) {
                double y = owner.getY() + this.followYOffset();
                if (this.fitsAt(level, x, y, z)) {
                    this.finishReposition(x, y, z);
                    return;
                }
            } else {
                for (int dy = 2; dy >= -3; dy--) {
                    net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(x, owner.getY() + dy, z);
                    net.minecraft.core.BlockPos below = pos.below();
                    if (!level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) {
                        continue;
                    }
                    if (!level.getFluidState(pos).isEmpty()) {
                        continue; // never underwater
                    }
                    if (this.fitsAt(level, x, pos.getY(), z)) {
                        this.finishReposition(x, pos.getY(), z);
                        return;
                    }
                }
            }
        }
        // nowhere to go - ghost form
        this.enterOrbMode();
    }

    private void finishReposition(double x, double y, double z) {
        this.snapTo(x, y, z, this.getYRot(), this.getXRot());
        this.transitionEffects();
    }

    private void transitionEffects() {
        for (int i = 0; i < 6; i++) {
            this.level().addParticle(
                    net.minecraft.core.particles.ParticleTypes.END_ROD,
                    this.getRandomX(0.7), this.getRandomY(), this.getRandomZ(0.7),
                    0.0, 0.02, 0.0
            );
        }
        // no sound: hops back into view happen often, and a chime every time got grating
    }

    /** Whether the pet's hitbox fits (no collisions) at the given position. */
    public boolean canFitAt(double x, double y, double z) {
        return this.fitsAt(this.level(), x, y, z);
    }

    private boolean fitsAt(Level level, double x, double y, double z) {
        net.minecraft.world.phys.AABB box = this.getBoundingBox().move(
                x - this.getX(), y - this.getY(), z - this.getZ());
        return level.noCollision(this, box);
    }

    // when the owner, and any player next to them, last took a hit (by this pet's age)
    private int ownerHurtTick = -1000;
    private int nearbyPlayerHurtTick = -1000;

    /**
     * Whether the owner is really fighting right now. Holding a sword, standing near a friend or
     * a zombie wandering past used to count too, which kept pets tucked away for most of normal
     * survival play.
     */
    private boolean ownerInCombat(Player owner) {
        // skip when the owner can't fight anyway (adventure lobbies, creative, spectator)
        if (owner.isSpectator() || owner.getAbilities().invulnerable || !owner.getAbilities().mayBuild) {
            return false;
        }
        boolean hurt = owner.hurtTime > 0;
        if (hurt) this.ownerHurtTick = this.tickCount;
        boolean aiming = owner.isUsingItem() && (owner.getUseItem().getItem() instanceof ProjectileWeaponItem
                || owner.getUseItem().getItem() instanceof TridentItem);
        for (Mob mob : this.level().getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(12.0))) {
            if (!(mob instanceof Enemy) || !mob.isAlive()) continue;
            double distSqr = mob.distanceToSqr(owner);
            boolean sameLevel = Math.abs(mob.getY() - owner.getY()) < 4.0;
            if (FightSense.fightingMob(hurt, aiming, mob.isAggressive() && sameLevel, mob.hurtTime > 0, distSqr)) return true;
        }
        for (Player other : this.level().players()) {
            if (other == owner || other.isSpectator()) continue;
            double distSqr = other.distanceToSqr(owner);
            if (other.hurtTime > 0 && distSqr < 25.0) this.nearbyPlayerHurtTick = this.tickCount;
            if (FightSense.fightingPlayer(this.tickCount - this.ownerHurtTick,
                    this.tickCount - this.nearbyPlayerHurtTick, aiming, distSqr)) {
                return true;
            }
        }
        return false;
    }

    /** Block this pet emerges from in the spawn animation; null = no animation. */
    public @Nullable BlockState spawnDwellingBlock() {
        String path = BuiltInRegistries.ENTITY_TYPE.getKey(this.getType()).getPath();
        net.minecraft.world.level.block.Block block = switch (path) {
            case "clientbee" -> net.minecraft.world.level.block.Blocks.BEE_NEST;
            case "clientfox" -> net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH;
            case "clientchicken", "diamond_chicken" -> net.minecraft.world.level.block.Blocks.HAY_BLOCK;
            case "clientrabbit" -> net.minecraft.world.level.block.Blocks.GRASS_BLOCK;
            case "clientslime" -> net.minecraft.world.level.block.Blocks.SLIME_BLOCK;
            case "clientmagmacube", "clientblaze" -> net.minecraft.world.level.block.Blocks.MAGMA_BLOCK;
            case "clientzombie", "clienthusk", "clientdrowned", "clientzombievillager" ->
                    net.minecraft.world.level.block.Blocks.COARSE_DIRT;
            case "clientskeleton", "clientstray", "clientbogged", "clientparched",
                 "clientwitherskeleton", "clientwolf" -> net.minecraft.world.level.block.Blocks.BONE_BLOCK;
            case "clientspider", "clientcavespider" -> net.minecraft.world.level.block.Blocks.COBWEB;
            case "clientenderman", "clientendermite" -> net.minecraft.world.level.block.Blocks.END_STONE;
            case "clientallay", "clientvex" -> net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK;
            case "clientcat" -> net.minecraft.world.level.block.Blocks.HAY_BLOCK;
            case "clientfrog", "clienttadpole" -> net.minecraft.world.level.block.Blocks.MUD;
            case "clientmooshroom" -> net.minecraft.world.level.block.Blocks.RED_MUSHROOM_BLOCK;
            case "clientaxolotl" -> net.minecraft.world.level.block.Blocks.CLAY;
            case "clientguardian", "clientelderguardian" -> net.minecraft.world.level.block.Blocks.PRISMARINE;
            case "clientsniffer" -> net.minecraft.world.level.block.Blocks.MOSS_BLOCK;
            case "clientturtle" -> net.minecraft.world.level.block.Blocks.SAND;
            default -> null;
        };
        return block == null ? null : block.defaultBlockState();
    }

    private void tickPerched() {
        LivingEntity owner = this.getOwner();
        if (owner == null || !owner.isAlive() || owner.isRemoved()) {
            this.setPerched(false);
            return;
        }

        // anchor behind the shoulder, tracking body yaw so head turns don't swing it
        float rad = owner.yBodyRot * ((float) Math.PI / 180.0F);
        Vec3 back = new Vec3(Mth.sin(rad), 0.0, -Mth.cos(rad));
        Vec3 right = new Vec3(-Mth.cos(rad), 0.0, -Mth.sin(rad));
        double bob = Math.sin(this.tickCount * 0.12) * 0.06;
        double up = owner.getBbHeight() + 0.35 + bob;
        double backDistance = 0.55 + this.getBbWidth() * 0.4;
        Vec3 anchor = owner.position()
                .add(back.scale(backDistance))
                .add(right.scale(0.3))
                .add(0.0, up, 0.0);

        Vec3 delta = anchor.subtract(this.position());
        double distance = delta.length();
        if (distance > 6.0) {
            // owner teleported, just snap
            this.snapTo(anchor.x, anchor.y, anchor.z, owner.yBodyRot, 0.0F);
        } else {
            // distance-scaled lerp so it trails lazily and catches up when needed
            double k = PetMath.clamp(0.10 + distance * 0.18, 0.10, 0.55);
            Vec3 next = this.position().add(delta.scale(k));
            this.setPos(next.x, next.y, next.z);
        }

        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0;
        this.setYRot(owner.yBodyRot);
        this.yBodyRot = owner.yBodyRot;
        this.setYHeadRot(owner.yBodyRot);
        this.setXRot(0.0F);
    }

    /** No knockback - the server doesn't know this entity exists. */
    //? if >=26.2 {
    @Override
    public void knockback(double strength, double x, double z, net.minecraft.world.damagesource.DamageSource source, float power) {
    }

    @Override
    public void knockback(double strength, double x, double z, net.minecraft.world.damagesource.DamageSource source, float power, boolean flag) {
    }
    //?} else if >=1.17 {
    /*@Override
    public void knockback(double strength, double x, double z) {
    }
    *///?} else {
    /*@Override
    public void knockback(float strength, double x, double z) {
    }
    *///?}

    /**
     * This method is used to determine when the entity stops moving, relative to the player.
     * For example, if we defined this:
     * <pre>{@code protected abstract int stopDistance() {
     *     return 2;
     * }}</pre>
     * The entity would stop moving towards the player when it is two blocks away from the player.
     */
    protected abstract int stopDistance();

    /**
     * Used to define how high the hearts that appear when you right-click on a pet will be.
     * Zero means it would appear right in the middle of the entity's hitbox.
     */
    protected abstract float heartHeight();

    /**
     * Used to define the entity's default ambient sound. For the uses of these last three
     * methods, please refer to {@link FlyingPet} and {@link GroundPet}.
     */
    protected abstract SoundEvent getAmbientSound();

    /**
     * Custom interactions.
     * - Right clicking on a pet makes hearts appear above it (old custom mobs: empty hand only).
     * - Shifting and right clicking on a pet opens its interaction menu
     *   (or, with an empty hand, picks up the old custom mobs).
     *
     * @return It's super method
     */
    @Override
    public @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);

        // Our pets only live on this client, so whatever is in your hand can't be used on them
        // anyway: petting and the menu work holding anything, not just with an empty hand
        // (players rarely have a free hotbar slot). The old custom mobs keep the empty-hand rule.
        boolean handFree = itemStack.isEmpty() || this.usesGoalMovement();
        if (this.isTame() && handFree && !player.isShiftKeyDown()) {
            if (this.usesGoalMovement()) {
                // its favourite food in your hand: a nibble (cosmetic, the food stays yours)
                if (!this.life.offerTreat(itemStack)) this.life.onPetted();
            } else {
                this.level().addParticle(ParticleTypes.HEART, this.getX(), this.getY() + this.heartHeight(), this.getZ(),
                        0.0, 0.05, 0.0);
            }
            return InteractionResult.SUCCESS;
        }

        // crouch + right-click your pet: its interaction menu (pet it, tricks, call, Menagerie)
        if (this.isTame() && player.isShiftKeyDown() && this.usesGoalMovement()) {
            if (this.level().isClientSide()) openInteractMenu.accept(this);
            return InteractionResult.SUCCESS;
        }

        // legacy shift+click pickup for the custom mobs; goal pets perch automatically
        if (this.isTame() && itemStack.isEmpty() && player.isShiftKeyDown() && !this.usesGoalMovement()) {
            if (!this.isPassenger()) {
                this.startRiding(player);
                this.lookAt(player, 1f, 1f);
            } else {
                this.stopRiding();
                this.setOrderedToSit(false);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    /**
     * Custom method required for making the mob work on servers.
     * <p> Calls: It's super method, if the level is not client-sided.
     */
    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        if (!this.level().isClientSide()) {
            super.onSyncedDataUpdated(key);
        }
    }

    /**
     * IMPORTANT: Allows the entity to exist on servers, if only in the {@code ClientLevel}.
     * Never, under any circumstances, remove this method.
     */
    //? if >=1.21.11 {
    @Override
    public @NotNull Packet<@NotNull ClientGamePacketListener> getAddEntityPacket(@NotNull ServerEntity serverEntity) {
        if (this.level().isClientSide()) {
            return new ClientboundAddEntityPacket(this, serverEntity);
        } else {
            return super.getAddEntityPacket(serverEntity);
        }
    }
    //?} else {
    /*@Override
    public @NotNull Packet<@NotNull ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
    *///?}

    /**
     * Calls the previous abstract method so other classes extending this one don't have to.
     *
     * @return False, as breeding and taming is not needed for any {@code Client-} mobs.
     * Make sure to override this when using a custom-made mob.
     */
    @Override
    public boolean isFood(@NotNull ItemStack itemStack) {
        return false;
    }

    /**
     * These entities are not used in server worlds - as such, there is no reason to
     * return anything. However, this must be overridden when creating a custom entity.
     *
     * @return {@code null}
     */
    @Override
    public @Nullable AgeableMob getBreedOffspring(@NotNull ServerLevel serverLevel, @NotNull AgeableMob ageableMob) {
        return null;
    }

    /**
     * Easier way to call {@link TamableAnimal#setCustomName} that takes a String rather than a {@link Component}
     */
    public void setName(String string) {
        this.setCustomName(Component.literal(string));
    }

    /** @deprecated no-op, kept because the custom mobs still call it. */
    @Deprecated
    public void wander() {
    }
}
