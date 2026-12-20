package io.github.aaronateataco.petsandpals.mob;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * The pet's "personality": small, purely cosmetic reactions that make it feel alive.
 * <ul>
 *     <li>Idle pottering: when you stand still it strolls around you and sniffs the ground.</li>
 *     <li>Naps: stand still for two minutes (or sleep) and it sits down; move and it hops up.</li>
 *     <li>Eye contact: look at it up close for a moment and it looks back and hops.</li>
 *     <li>Say hi: crouch a few times quickly near it and it greets you back.</li>
 *     <li>Cheers: when you level up, or when a fight ends, it celebrates.</li>
 *     <li>Worry: when you get hurt it turns to look at you.</li>
 *     <li>Shake-off: climbing out of water sprays a few droplets.</li>
 *     <li>Hello: it greets you when it first appears.</li>
 *     <li>Tricks: the "Pet Trick" key or petting it can make it spin, hop or sit.</li>
 *     <li>Fetch: drop an item near it and it trots over, sniffs it and comes back happy.</li>
 *     <li>Weather: in the rain it sticks close and shakes the water off now and then.</li>
 *     <li>Sounds: happy chirps when pleased, low sleepy sighs while napping.</li>
 *     <li>Little secrets: chickens lay an egg now and then, cats leave a gift when you wake up,
 *     foxes pounce after a sniff, bees get dusted with pollen among flowers, a pet named "Disco"
 *     dances, and holidays (Halloween, Christmas, New Year) bring their own sparkle.</li>
 * </ul>
 * Everything happens on the client only and gives no gameplay advantage.
 */
public final class PetLife {

    /** Ticks the owner has to stand still before the pet starts pottering about. */
    static final int POTTER_AFTER = 100;
    /** Ticks the owner has to stand still before the pet sits down for a nap. */
    static final int NAP_AFTER = 2400;

    /** Tricks, each unlocked at a friendship level (see Friendship on the client). */
    public enum Trick {
        HOP("Hop", 0), SIT("Sit", 1), SPIN("Spin", 2), DANCE("Dance", 3);

        public final String label;
        public final int minLevel;

        Trick(String label, int minLevel) {
            this.label = label;
            this.minLevel = minLevel;
        }

        public boolean unlocked(int level) {
            return level >= this.minLevel;
        }

        /** The trick a level unlocks, or null. */
        public static String unlockedAt(int level) {
            for (Trick t : values()) {
                if (t.minLevel == level && level > 0) return t.label;
            }
            return null;
        }
    }

    private final AbstractPet pet;

    private int ownerStillTicks = 0;
    private double lastOwnerX, lastOwnerZ;
    private boolean napping = false;
    private boolean ownerWasSleeping = false;

    private int eyeContactTicks = 0;
    private int eyeContactCooldown = 200;

    private boolean ownerWasCrouching = false;
    private int crouchCount = 0;
    private int crouchWindow = 0;
    private int greetCooldown = 0;

    private int lastOwnerLevel = -1;
    private int lastOwnerHurtTime = 0;
    private boolean wasInWater = false;
    private boolean greeted = false;

    /** While above zero, the pet keeps its eyes on the owner. */
    private int lookAtOwnerTicks = 0;
    private int spinTicks = 0;
    private int trickSitTicks = 0;
    private int pendingHops = 0;
    private int hopDelay = 0;
    private int pettingCooldown = 0;
    private int togetherTicks = 0;
    private int greetBondCooldown = 0;
    private boolean rainy = false;
    private int shakeTimer = 200;
    private String species;
    private int eggTimer = 6000;
    private int secretTimer = 600;

    PetLife(AbstractPet pet) {
        this.pet = pet;
    }

    /** True while the pet is having a nap (not a Sit trick). */
    public boolean isNapping() {
        return this.napping;
    }

    /** True while the owner has been still long enough for idle pottering. */
    boolean ownerIdle() {
        return this.ownerStillTicks >= POTTER_AFTER && !this.napping;
    }

    /**
     * Runs after the goals pick their targets and before the look control applies them, so
     * the pet can hold the owner's gaze without the random look-around goal stealing it.
     */
    void beforeControls(LivingEntity owner) {
        if (owner != null && this.lookAtOwnerTicks > 0) {
            this.pet.getLookControl().setLookAt(owner.getX(), owner.getEyeY(), owner.getZ());
        }
    }

    /** Runs once per tick, after the vanilla entity tick. */
    void tick(LivingEntity owner) {
        if (owner == null || owner.level() != this.pet.level()) {
            if (this.napping || this.trickSitTicks > 0) this.standUp(false);
            return;
        }
        // a point of friendship for every minute spent together
        if (this.pettingCooldown > 0) this.pettingCooldown--;
        if (this.greetBondCooldown > 0) this.greetBondCooldown--;
        if (this.pet.distanceToSqr(owner) < 256.0 && ++this.togetherTicks >= 1200) {
            this.togetherTicks = 0;
            AbstractPet.friendshipGain.accept(1);
        }
        if (!AbstractPet.lifelike.getAsBoolean()) {
            // moods off: no naps or reactions, but tricks you ask for still play out
            if (this.napping) this.standUp(false);
            this.tickTricks();
            return;
        }
        if (this.lookAtOwnerTicks > 0) this.lookAtOwnerTicks--;
        if (this.eyeContactCooldown > 0) this.eyeContactCooldown--;
        if (this.greetCooldown > 0) this.greetCooldown--;

        double distSqr = this.pet.distanceToSqr(owner);

        // hello when the pet first pops in next to you
        if (!this.greeted && this.pet.tickCount > 15) {
            this.greeted = true;
            if (distSqr < 64.0) this.celebrate(1, false);
        }

        this.tickStillness(owner);
        this.tickEyeContact(owner, distSqr);
        if (owner instanceof Player player) {
            this.tickCrouchGreeting(player, distSqr);
            this.tickLevelUp(player);
        }
        this.tickOwnerHurt(owner);
        this.tickShakeOff();
        this.tickWeather();
        this.tickSecrets();
        this.tickTricks();
        if (this.napping && this.pet.getRandom().nextInt(700) == 0) this.playSound(0.6F, 0.7F);
    }

    /** True while it's raining on the pet: it skips pottering and stays by your side. */
    boolean rainy() {
        return this.rainy;
    }

    // --- weather ---

    private void tickWeather() {
        if (this.pet.tickCount % 20 == 0) {
            this.rainy = this.pet.level().isRainingAt(this.pet.blockPosition().above());
        }
        if (!this.rainy || this.pet.isInWater() || this.pet.followYOffset() > 0.0F) return;
        if (--this.shakeTimer <= 0) {
            this.shakeTimer = 200 + this.pet.getRandom().nextInt(300);
            // shake the rain off: a little shiver of droplets
            this.burst(ParticleTypes.SPLASH, 10);
            this.hop(0.12);
        }
    }

    // --- little secrets ---

    /** The built-in species id ("chicken", "cat", ...), or the entity id path for others. */
    String species() {
        if (this.species == null) {
            String path = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(this.pet.getType()).getPath();
            this.species = path.startsWith("client") ? path.substring("client".length()) : path;
        }
        return this.species;
    }

    private void tickSecrets() {
        String kind = this.species();
        // chickens lay an egg every five to ten minutes, like the real thing (it can't be picked up)
        if ("chicken".equals(kind) && this.pet.onGround() && --this.eggTimer <= 0) {
            this.eggTimer = 6000 + this.pet.getRandom().nextInt(6000);
            this.dropKeepsake(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EGG));
            this.playSound(1.0F, (this.pet.getRandom().nextFloat() - this.pet.getRandom().nextFloat()) * 0.2F + 1.0F);
        }
        // bees among flowers get dusted with pollen
        if ("bee".equals(kind) && this.pet.tickCount % 15 == 0) {
            net.minecraft.core.BlockPos pos = this.pet.blockPosition();
            if (this.pet.level().getBlockState(pos).is(net.minecraft.tags.BlockTags.FLOWERS)
                    || this.pet.level().getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.FLOWERS)) {
                this.burst(ParticleTypes.FALLING_NECTAR, 2);
            }
        }
        if (--this.secretTimer > 0) return;
        this.secretTimer = 400 + this.pet.getRandom().nextInt(400);
        // a pet named Disco can't help dancing
        if (this.pet.hasCustomName() && "disco".equalsIgnoreCase(this.pet.getCustomName().getString().trim())) {
            this.doTrick(Trick.DANCE);
        }
        int holiday = holidayOn(java.time.LocalDate.now());
        if (holiday == HALLOWEEN) this.burst(ParticleTypes.SOUL, 3);
        else if (holiday == CHRISTMAS) this.burst(ParticleTypes.END_ROD, 5); // twinkling lights (26.4 has no snowball particle)
        else if (holiday == NEW_YEAR) this.burst(ParticleTypes.FIREWORK, 8);
    }

    static final int NO_HOLIDAY = 0, HALLOWEEN = 1, CHRISTMAS = 2, NEW_YEAR = 3;

    /** Which little holiday, if any, falls on this date. */
    static int holidayOn(java.time.LocalDate date) {
        int m = date.getMonthValue();
        int d = date.getDayOfMonth();
        if (m == 10 && d == 31) return HALLOWEEN;
        if (m == 12 && d >= 24 && d <= 26) return CHRISTMAS;
        if ((m == 12 && d == 31) || (m == 1 && d == 1)) return NEW_YEAR;
        return NO_HOLIDAY;
    }

    /** Cats bring you a present when you wake up, just like tamed ones do. */
    private void leaveGift() {
        net.minecraft.world.item.Item[] gifts = {net.minecraft.world.item.Items.STRING, net.minecraft.world.item.Items.FEATHER,
                net.minecraft.world.item.Items.RABBIT_FOOT, net.minecraft.world.item.Items.PHANTOM_MEMBRANE};
        this.dropKeepsake(new net.minecraft.world.item.ItemStack(gifts[this.pet.getRandom().nextInt(gifts.length)]));
        this.celebrate(1, true);
    }

    /**
     * Drops a look-only item at the pet's feet: it exists only on this screen (the server never
     * hears of it, so it can't be picked up or duped) and vanishes after a few seconds.
     */
    private void dropKeepsake(net.minecraft.world.item.ItemStack stack) {
        net.minecraft.world.entity.item.ItemEntity keepsake = new net.minecraft.world.entity.item.ItemEntity(
                this.pet.level(), this.pet.getX(), this.pet.getY() + 0.3, this.pet.getZ(), stack) {
            @Override
            public void tick() {
                super.tick();
                if (this.tickCount > 160) this.discard();
            }
        };
        keepsake.setPickUpDelay(32767);
        keepsake.setDeltaMovement((this.pet.getRandom().nextDouble() - 0.5) * 0.1, 0.2,
                (this.pet.getRandom().nextDouble() - 0.5) * 0.1);
        AbstractPet.clientEntitySpawner.accept(keepsake);
    }

    /** Foxes pounce after a good sniff, nose-first like they do in the snow. */
    void maybePounce() {
        if (!"fox".equals(this.species()) || !this.pet.onGround() || this.pet.getRandom().nextInt(2) != 0) return;
        double yaw = Math.toRadians(this.pet.getYRot());
        this.pet.setDeltaMovement(-Math.sin(yaw) * 0.25, 0.55, Math.cos(yaw) * 0.25);
        this.playSound(0.8F, 1.3F);
    }

    /** A thrown item: fetch goal pays a visit, then the pet is pleased with itself. */
    void onFetched() {
        this.celebrate(1, false);
    }

    // --- stillness, pottering and naps ---

    private void tickStillness(LivingEntity owner) {
        double dx = owner.getX() - this.lastOwnerX;
        double dz = owner.getZ() - this.lastOwnerZ;
        this.lastOwnerX = owner.getX();
        this.lastOwnerZ = owner.getZ();
        boolean moved = dx * dx + dz * dz > 0.0004 || owner.isShiftKeyDown();
        boolean sleeping = owner.isSleeping();
        boolean wokeUp = this.ownerWasSleeping && !sleeping;
        this.ownerWasSleeping = sleeping;
        if (wokeUp && "cat".equals(this.species())) this.leaveGift();
        if (wokeUp || (moved && !sleeping)) {
            this.ownerStillTicks = 0;
            if (this.napping) this.standUp(true);
            return;
        }
        this.ownerStillTicks++;
        boolean napTime = sleeping || this.ownerStillTicks >= NAP_AFTER;
        if (napTime && !this.napping && this.pet.onGround() && !this.pet.isInWater()
                && this.pet.distanceToSqr(owner) < 64.0 && this.pet.followYOffset() <= 0.0F) {
            this.napping = true;
            this.pet.getNavigation().stop();
            this.pet.setOrderedToSit(true);
            this.pet.setInSittingPose(true);
        }
    }

    private void standUp(boolean hop) {
        this.napping = false;
        this.trickSitTicks = 0;
        this.pet.setOrderedToSit(false);
        this.pet.setInSittingPose(false);
        if (hop) this.hop(0.3);
    }

    // --- eye contact ---

    private void tickEyeContact(LivingEntity owner, double distSqr) {
        if (distSqr > 36.0 || this.eyeContactCooldown > 0) {
            this.eyeContactTicks = 0;
            return;
        }
        Vec3 eye = owner.getEyePosition(1.0F);
        Vec3 view = owner.getViewVector(1.0F);
        double tx = this.pet.getX() - eye.x;
        double ty = this.pet.getY() + this.pet.getBbHeight() * 0.6 - eye.y;
        double tz = this.pet.getZ() - eye.z;
        if (isLookingAt(view.x, view.y, view.z, tx, ty, tz, 0.97)) {
            this.eyeContactTicks++;
            if (this.eyeContactTicks == 10) this.lookAtOwnerTicks = 40;
            if (this.eyeContactTicks >= 25) {
                this.eyeContactTicks = 0;
                this.eyeContactCooldown = 600;
                this.lookAtOwnerTicks = 40;
                this.celebrate(1, true);
                AbstractPet.friendshipGain.accept(1);
            }
        } else {
            this.eyeContactTicks = 0;
        }
    }

    /**
     * Whether a viewer looking along (vx, vy, vz) is looking at something at offset (tx, ty, tz),
     * i.e. the cosine of the angle between them is at least {@code minCos}.
     */
    public static boolean isLookingAt(double vx, double vy, double vz, double tx, double ty, double tz, double minCos) {
        double vLen = Math.sqrt(vx * vx + vy * vy + vz * vz);
        double tLen = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (vLen < 1.0E-6 || tLen < 1.0E-6) return false;
        return (vx * tx + vy * ty + vz * tz) / (vLen * tLen) >= minCos;
    }

    // --- crouch to say hi ---

    private void tickCrouchGreeting(Player owner, double distSqr) {
        boolean crouching = owner.isShiftKeyDown();
        if (crouching && !this.ownerWasCrouching) {
            this.crouchCount++;
            this.crouchWindow = 30;
        }
        this.ownerWasCrouching = crouching;
        if (this.crouchWindow > 0 && --this.crouchWindow == 0) this.crouchCount = 0;
        if (countsAsGreeting(this.crouchCount) && this.greetCooldown == 0 && distSqr < 100.0) {
            this.crouchCount = 0;
            this.greetCooldown = 60;
            this.lookAtOwnerTicks = 40;
            this.celebrate(2, true);
            if (this.greetBondCooldown == 0) {
                // saying hi counts once a minute, so crouch-spamming can't farm friendship
                this.greetBondCooldown = 1200;
                AbstractPet.friendshipGain.accept(2);
            }
        }
    }

    /** Three quick crouches in a row are the universal Minecraft "hi". */
    public static boolean countsAsGreeting(int quickCrouches) {
        return quickCrouches >= 3;
    }

    // --- level ups and the end of a fight ---

    private void tickLevelUp(Player owner) {
        int level = owner.experienceLevel;
        if (this.lastOwnerLevel >= 0 && level > this.lastOwnerLevel) {
            this.lookAtOwnerTicks = 40;
            this.celebrate(3, false);
            this.burst(ParticleTypes.HAPPY_VILLAGER, 8);
        }
        this.lastOwnerLevel = level;
    }

    /** Called by the pet when a fight around the owner is over. */
    void onFightOver() {
        if (!AbstractPet.lifelike.getAsBoolean()) return;
        this.celebrate(2, false);
        this.burst(ParticleTypes.HAPPY_VILLAGER, 6);
    }

    // --- worry ---

    private void tickOwnerHurt(LivingEntity owner) {
        int hurt = owner.hurtTime;
        if (hurt > this.lastOwnerHurtTime && hurt > 0) {
            this.lookAtOwnerTicks = Math.max(this.lookAtOwnerTicks, 50);
            if (this.napping) this.standUp(true);
        }
        this.lastOwnerHurtTime = hurt;
    }

    // --- shake off water ---

    private void tickShakeOff() {
        boolean inWater = this.pet.isInWater();
        if (this.wasInWater && !inWater && this.pet.followYOffset() <= 0.0F) {
            this.burst(ParticleTypes.SPLASH, 12);
        }
        this.wasInWater = inWater;
    }

    // --- tricks ---

    /** Performs a trick now: the "Pet Trick" key, or now and then when you pet it. */
    public void doTrick(Trick trick) {
        if (!this.pet.isAlive()) return;
        switch (trick) {
            case SPIN:
                this.spinTicks = 20;
                this.hop(0.25);
                break;
            case DANCE:
                // two full turns while bouncing, with music notes
                this.spinTicks = 40;
                this.pendingHops = 3;
                this.hopDelay = 0;
                this.burst(ParticleTypes.NOTE, 4);
                this.playHappySound();
                break;
            case SIT:
                if (this.pet.followYOffset() > 0.0F || !this.pet.onGround()) {
                    this.celebrate(2, true);
                    break;
                }
                this.trickSitTicks = 50;
                this.pet.getNavigation().stop();
                this.pet.setOrderedToSit(true);
                this.pet.setInSittingPose(true);
                this.burst(ParticleTypes.HEART, 2);
                break;
            default:
                this.celebrate(2, true);
                break;
        }
    }

    /** A random trick out of the ones your friendship level has unlocked. */
    public void doRandomTrick() {
        int level = AbstractPet.friendshipLevel.getAsInt();
        java.util.List<Trick> open = new java.util.ArrayList<>();
        for (Trick t : Trick.values()) {
            if (t.unlocked(level)) open.add(t);
        }
        this.doTrick(open.get(this.pet.getRandom().nextInt(open.size())));
    }

    /** A new friendship level: a big happy celebration. */
    public void celebrateBond() {
        this.lookAtOwnerTicks = 60;
        this.celebrate(3, true);
        this.burst(ParticleTypes.HAPPY_VILLAGER, 10);
    }

    /** Right-click petting: hearts, a happy sound and sometimes a trick. */
    void onPetted() {
        if (this.pettingCooldown == 0) {
            this.pettingCooldown = 40;
            AbstractPet.friendshipGain.accept(3);
        }
        this.lookAtOwnerTicks = 30;
        this.burst(ParticleTypes.HEART, 3);
        this.playHappySound();
        if (AbstractPet.lifelike.getAsBoolean() && this.pet.getRandom().nextInt(4) == 0) this.doRandomTrick();
        else this.hop(0.25);
    }

    private void tickTricks() {
        if (this.spinTicks > 0) {
            this.spinTicks--;
            if (this.spinTicks % 10 == 5 && this.pendingHops > 0) this.burst(ParticleTypes.NOTE, 1);
            float yaw = this.pet.getYRot() + 18.0F;
            this.pet.setYRot(yaw);
            this.pet.setYHeadRot(yaw);
            this.pet.yBodyRot = yaw;
        }
        if (this.trickSitTicks > 0 && --this.trickSitTicks == 0 && !this.napping) {
            this.standUp(true);
        }
        if (this.pendingHops > 0 && --this.hopDelay <= 0) {
            if (this.hop(0.32)) {
                this.pendingHops--;
                this.hopDelay = 8;
            }
        }
    }

    // --- shared bits ---

    /** A burst of happy hops and hearts. */
    private void celebrate(int hops, boolean hearts) {
        if (this.napping) this.standUp(false);
        this.pendingHops = Math.max(this.pendingHops, hops);
        this.hopDelay = 0;
        if (hearts) this.burst(ParticleTypes.HEART, 2 + hops);
        this.playHappySound();
    }

    /** Hops if on the ground (flyers bob up instead); returns whether it hopped. */
    private boolean hop(double strength) {
        Vec3 motion = this.pet.getDeltaMovement();
        if (this.pet.followYOffset() > 0.0F || this.pet.isInWater()) {
            this.pet.setDeltaMovement(motion.x, Math.max(motion.y, strength * 0.5), motion.z);
            return true;
        }
        if (!this.pet.onGround()) return false;
        this.pet.setDeltaMovement(motion.x, strength, motion.z);
        return true;
    }

    private void burst(ParticleOptions particle, int count) {
        double w = this.pet.getBbWidth();
        double h = this.pet.getBbHeight();
        for (int i = 0; i < count; i++) {
            double ox = (this.pet.getRandom().nextDouble() - 0.5) * w * 1.6;
            double oz = (this.pet.getRandom().nextDouble() - 0.5) * w * 1.6;
            double oy = h * (0.6 + this.pet.getRandom().nextDouble() * 0.6);
            this.pet.level().addParticle(particle, this.pet.getX() + ox, this.pet.getY() + oy, this.pet.getZ() + oz,
                    0.0, 0.05, 0.0);
        }
    }

    private void playHappySound() {
        this.playSound(1.0F, 1.15F + this.pet.getRandom().nextFloat() * 0.2F);
    }

    private void playSound(float volumeScale, float pitch) {
        float volume = (float) AbstractPet.soundVolume.getAsDouble() * volumeScale;
        if (volume <= 0.0F || this.pet.getAmbientSound() == null) return;
        this.pet.level().playLocalSound(this.pet, this.pet.getAmbientSound(), SoundSource.NEUTRAL, volume, pitch);
    }

    /**
     * Idle pottering: while the owner stands still, the pet strolls to a nearby spot around
     * them now and then and sniffs the ground there.
     */
    static final class PotterGoal extends Goal {
        private final AbstractPet pet;
        private int ticks;
        private int sniffTicks;
        private int cooldown = 60;

        PotterGoal(AbstractPet pet) {
            this.pet = pet;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.cooldown > 0) {
                this.cooldown--;
                return false;
            }
            LivingEntity owner = this.pet.getOwner();
            if (owner == null || !AbstractPet.lifelike.getAsBoolean() || !this.pet.life().ownerIdle()
                    || this.pet.life().rainy()
                    || this.pet.isOrderedToSit() || this.pet.isPerched() || this.pet.isOrbMode()
                    || this.pet.distanceToSqr(owner) > 49.0 || this.pet.getRandom().nextInt(60) != 0) {
                return false;
            }
            double angle = this.pet.getRandom().nextDouble() * Math.PI * 2.0;
            double radius = 1.5 + this.pet.getRandom().nextDouble() * (this.pet.stopDistance() + 1.5);
            double x = owner.getX() + Mth.cos((float) angle) * radius;
            double z = owner.getZ() + Mth.sin((float) angle) * radius;
            double y = owner.getY() + this.pet.followYOffset();
            try {
                return this.pet.getNavigation().moveTo(x, y, z, 0.6);
            } catch (RuntimeException e) {
                return false;
            }
        }

        @Override
        public void start() {
            this.ticks = 0;
            this.sniffTicks = 0;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity owner = this.pet.getOwner();
            return owner != null && this.ticks < 160 && this.pet.life().ownerIdle()
                    && (this.sniffTicks == 0 || this.sniffTicks < 40);
        }

        @Override
        public void tick() {
            this.ticks++;
            if (this.pet.getNavigation().isDone()) {
                this.sniffTicks++;
                // nose to the ground, a little in front
                double yaw = Math.toRadians(this.pet.getYRot());
                this.pet.getLookControl().setLookAt(
                        this.pet.getX() - Math.sin(yaw), this.pet.getY() - 0.5, this.pet.getZ() + Math.cos(yaw));
            }
        }

        @Override
        public void stop() {
            this.pet.getNavigation().stop();
            this.cooldown = 80 + this.pet.getRandom().nextInt(160);
            if (this.sniffTicks >= 40) this.pet.life().maybePounce();
        }
    }

    /**
     * Fetch: when the owner drops or throws an item nearby, the pet trots over, sniffs it,
     * and comes back pleased. It never picks anything up; it only looks.
     */
    static final class FetchGoal extends Goal {
        private final AbstractPet pet;
        private net.minecraft.world.entity.item.ItemEntity item;
        private int ticks;
        private int sniffTicks;
        private int cooldown = 40;

        FetchGoal(AbstractPet pet) {
            this.pet = pet;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.cooldown > 0) {
                this.cooldown--;
                return false;
            }
            if (this.pet.tickCount % 10 != 0) return false;
            LivingEntity owner = this.pet.getOwner();
            if (owner == null || !AbstractPet.lifelike.getAsBoolean() || this.pet.isOrderedToSit()
                    || this.pet.isPerched() || this.pet.isOrbMode() || this.pet.followYOffset() > 0.0F) {
                return false;
            }
            for (net.minecraft.world.entity.item.ItemEntity found : this.pet.level().getEntitiesOfClass(
                    net.minecraft.world.entity.item.ItemEntity.class, owner.getBoundingBox().inflate(8.0))) {
                // freshly dropped, and not somewhere the pet would have to swim or climb for
                if (found.tickCount < 30 && found.distanceToSqr(owner) > 2.0 && !found.isInWater()
                        && Math.abs(found.getY() - this.pet.getY()) < 3.0) {
                    try {
                        if (this.pet.getNavigation().moveTo(found, 1.1)) {
                            this.item = found;
                            return true;
                        }
                    } catch (RuntimeException e) {
                        return false;
                    }
                }
            }
            return false;
        }

        @Override
        public void start() {
            this.ticks = 0;
            this.sniffTicks = 0;
        }

        @Override
        public boolean canContinueToUse() {
            return this.item != null && !this.item.isRemoved() && this.ticks < 120 && this.sniffTicks < 30
                    && this.pet.getOwner() != null && this.pet.distanceToSqr(this.pet.getOwner()) < 400.0;
        }

        @Override
        public void tick() {
            this.ticks++;
            this.pet.getLookControl().setLookAt(this.item.getX(), this.item.getY(), this.item.getZ());
            if (this.pet.distanceToSqr(this.item) < 2.25) {
                this.pet.getNavigation().stop();
                this.sniffTicks++;
                if (this.sniffTicks == 29) this.pet.life().onFetched();
            } else if (this.ticks % 10 == 0) {
                try {
                    this.pet.getNavigation().moveTo(this.item, 1.1);
                } catch (RuntimeException ignored) {
                    // no path this time; the goal times out by itself
                }
            }
        }

        @Override
        public void stop() {
            this.item = null;
            this.pet.getNavigation().stop();
            this.cooldown = 100;
        }
    }
}
