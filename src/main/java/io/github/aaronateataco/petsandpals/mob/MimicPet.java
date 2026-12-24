package io.github.aaronateataco.petsandpals.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Turns any mob, from any mod, into a pet without that mod knowing about Pets&Pals.
 *
 * <p>This entity is an invisible stand-in that does all the walking, using the same
 * follow AI as every built-in pet. Riding along with it is a "skin": a client-only copy
 * of the real mob, spawned from the mob's own {@link EntityType}. The skin is moved the
 * same way the game moves mobs it hears about from a server, so it plays its own walk
 * animation, and it's drawn by its own mod's renderer. That means resource packs that
 * restyle the real mob (EMF/ETF, Fresh Animations, freshly-modded) restyle the pet too.
 *
 * <p>It has the same moods, tricks and body language as the built-in pets (see MimicBody on the
 * client) and the voice of the mob it shows.
 *
 * <p>Limits for now: every mimic walks (no flying or swimming AI).
 */
public class MimicPet extends GroundPet {

    /** Which pet each copy of a mob belongs to. Compared by identity: an entity's hash follows its id. */
    private static final java.util.Map<Entity, MimicPet> WEARERS =
            new com.google.common.collect.MapMaker().weakKeys().weakValues().makeMap();

    private @Nullable EntityType<?> mimicType;
    private @Nullable LivingEntity skin;
    private boolean skinFailed = false;
    /** Set for a pet from a pet pack: its species id. The pack model is drawn instead of a skin. */
    private @Nullable String packId;
    private float packWidth = 0.6F, packHeight = 0.8F;

    public MimicPet(EntityType<? extends @NotNull TamableAnimal> type, Level level) {
        super(type, level);
    }

    /** Builds a stand-in for {@code mimicType}. The skin appears on its first tick in the world. */
    public static MimicPet create(EntityType<? extends @NotNull MimicPet> carrierType, Level level, EntityType<?> mimicType) {
        MimicPet pet = new MimicPet(carrierType, level);
        pet.mimicType = mimicType;
        // the hitbox decides where pathfinding thinks the pet fits, so match the real mob
        pet.refreshDimensions();
        if (DefaultAttributes.hasSupplier(mimicType)) {
            try {
                @SuppressWarnings("unchecked")
                var supplier = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) mimicType);
                AttributeInstance speed = pet.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null && supplier.hasAttribute(Attributes.MOVEMENT_SPEED)) {
                    speed.setBaseValue(supplier.getBaseValue(Attributes.MOVEMENT_SPEED));
                }
            } catch (RuntimeException ignored) {
                // odd modded attribute setups: keep the default walking speed
            }
        }
        return pet;
    }

    /**
     * Builds a stand-in for a pet-pack pet (see {@code petpack.PetPacks}). It has no skin:
     * its renderer draws the pack's model, which is data only.
     */
    public static MimicPet createPack(EntityType<? extends @NotNull MimicPet> carrierType, Level level,
                                      String packId, float width, float height) {
        MimicPet pet = new MimicPet(carrierType, level);
        pet.packId = packId;
        pet.packWidth = width;
        pet.packHeight = height;
        pet.refreshDimensions();
        return pet;
    }

    /** The pet-pack species this stand-in shows, or null for an "any mob" pet. */
    public @Nullable String packId() {
        return this.packId;
    }

    public @Nullable EntityType<?> mimicType() {
        return this.mimicType;
    }

    /** The client-only copy of the real mob that players actually see, once it exists. */
    public @Nullable LivingEntity skin() {
        return this.skin;
    }

    /** The pet that {@code mob} is the visible part of, or null for any other entity. */
    public static @Nullable MimicPet wearing(Entity mob) {
        return WEARERS.isEmpty() ? null : WEARERS.get(mob);
    }

    @Override
    public @NotNull EntityDimensions getDefaultDimensions(@NotNull Pose pose) {
        if (this.packId != null) return EntityDimensions.scalable(this.packWidth, this.packHeight);
        return this.mimicType != null ? this.mimicType.getDimensions() : super.getDefaultDimensions(pose);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() || this.isRemoved()) return;
        if (this.skin == null && !this.skinFailed && this.mimicType != null && !this.isInvisible()) {
            this.spawnSkin();
        }
        LivingEntity skin = this.skin;
        if (skin == null) return;
        if (skin.isRemoved()) {
            this.skin = null;
            return;
        }
        // same path a server-driven mob takes on the client, so the skin's own walk
        // animation, body turning and head turning all run as if it were the real thing
        //? if >=1.21.11 {
        skin.moveOrInterpolateTo(this.position(), this.getYRot(), this.getXRot());
        //?} else if >=1.20.3 {
        /*skin.lerpTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot(), 3);
        *///?} else {
        /*skin.lerpTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot(), 3, false);
        *///?}
        //? if >=26.4 {
        /*skin.setYHeadRot(this.getYHeadRot());
        *///?} else {
        skin.lerpHeadTo(this.getYHeadRot(), 3);
        //?}
        // the skin is a real mob with its own renderer, so the camera rule reaches it this way
        skin.setInvisible(this.isInvisible() || this.isCameraHidden());
        if (!java.util.Objects.equals(skin.getCustomName(), this.getCustomName())) {
            skin.setCustomName(this.getCustomName());
        }
        // an empty default name would otherwise show an always-on blank name plate
        boolean named = this.getCustomName() != null && !this.getCustomName().getString().isEmpty();
        //? if <1.21.2 {
        /*// the name tag is posed along with the mob here, so don't let it tumble in a flip
        named = named && !this.body().isFlipping();
        *///?}
        skin.setCustomNameVisible(named);
        // cats, wolves, parrots and their like know how to sit; the rest hunker down (see hasSittingPose)
        if (skin instanceof TamableAnimal) ((TamableAnimal) skin).setInSittingPose(this.isInSittingPose());
    }

    private void spawnSkin() {
        try {
            Level level = this.level();
            Entity created = this.mimicType.create(level, EntitySpawnReason.LOAD);
            if (!(created instanceof LivingEntity living) || created instanceof AbstractPet) {
                if (created != null) created.discard();
                this.skinFailed = true;
                return;
            }
            living.snapTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
            living.setNoGravity(true);
            living.setSilent(true);
            this.skin = living;
            WEARERS.put(living, this);
            clientEntitySpawner.accept(living);
        } catch (RuntimeException | LinkageError e) {
            // some modded mobs can't exist without a server (a missing server-only class is a
            // LinkageError, which used to escape and crash the game); the pet stays invisible
            this.skinFailed = true;
            this.skin = null;
        }
    }

    /** True if this mob type couldn't be built on the client, so it can't be a pet. */
    public boolean skinFailed() {
        return this.skinFailed;
    }

    @Override
    public void remove(@NotNull RemovalReason reason) {
        if (this.skin != null) {
            this.skin.discard();
            this.skin = null;
        }
        super.remove(reason);
    }

    @Override
    protected int stopDistance() {
        return 2;
    }

    @Override
    protected float heartHeight() {
        return this.getBbHeight() + 0.3f;
    }

    @Override
    protected boolean hasSittingPose() {
        return this.skin instanceof TamableAnimal;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (this.skin == null) return null;
        try {
            return mobVoice.apply(this.skin);
        } catch (RuntimeException | LinkageError e) {
            return null; // a modded mob that can't tell without a server
        }
    }
}
