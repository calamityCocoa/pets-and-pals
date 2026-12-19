package io.github.aaronateataco.petsandpals.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Ambient sounds whose API changes between Minecraft versions.
 * Version branches are picked by Stonecutter (see MULTIVERSION.md).
 */
public final class SoundCompat {
    private SoundCompat() {}

    public static SoundEvent cat() {
        //? if >=26.4 {
        /*return SoundEvents.CAT_SOUNDS.get(net.minecraft.world.entity.animal.feline.CatSoundVariants.SoundSet.CLASSIC).adultSounds().ambientSound().map(net.minecraft.core.Holder::value).orElse(null);
        *///?} else if >=26.1 {
        return SoundEvents.CAT_SOUNDS.get(net.minecraft.world.entity.animal.feline.CatSoundVariants.SoundSet.CLASSIC).adultSounds().ambientSound().value();
        //?} else {
        /*return SoundEvents.CAT_AMBIENT;
        *///?}
    }

    public static SoundEvent chicken() {
        //? if >=26.4 {
        /*return SoundEvents.CHICKEN_SOUNDS.get(net.minecraft.world.entity.animal.chicken.ChickenSoundVariants.SoundSet.CLASSIC).adultSounds().ambientSound().map(net.minecraft.core.Holder::value).orElse(null);
        *///?} else if >=26.1 {
        return SoundEvents.CHICKEN_SOUNDS.get(net.minecraft.world.entity.animal.chicken.ChickenSoundVariants.SoundSet.CLASSIC).adultSounds().ambientSound().value();
        //?} else {
        /*return SoundEvents.CHICKEN_AMBIENT;
        *///?}
    }

    public static SoundEvent cow() {
        //? if >=26.4 {
        /*return SoundEvents.COW_SOUNDS.get(net.minecraft.world.entity.animal.cow.CowSoundVariants.SoundSet.CLASSIC).ambientSound().map(net.minecraft.core.Holder::value).orElse(null);
        *///?} else if >=26.1 {
        return SoundEvents.COW_SOUNDS.get(net.minecraft.world.entity.animal.cow.CowSoundVariants.SoundSet.CLASSIC).ambientSound().value();
        //?} else {
        /*return SoundEvents.COW_AMBIENT;
        *///?}
    }

    public static SoundEvent pig() {
        //? if >=26.4 {
        /*return SoundEvents.PIG_SOUNDS.get(net.minecraft.world.entity.animal.pig.PigSoundVariants.SoundSet.CLASSIC).adultSounds().ambientSound().map(net.minecraft.core.Holder::value).orElse(null);
        *///?} else if >=26.1 {
        return SoundEvents.PIG_SOUNDS.get(net.minecraft.world.entity.animal.pig.PigSoundVariants.SoundSet.CLASSIC).adultSounds().ambientSound().value();
        //?} else {
        /*return SoundEvents.PIG_AMBIENT;
        *///?}
    }

    public static SoundEvent wolf() {
        //? if >=26.4 {
        /*return SoundEvents.WOLF_SOUNDS.get(net.minecraft.world.entity.animal.wolf.WolfSoundVariants.SoundSet.CLASSIC).adultSounds().ambientSound().map(net.minecraft.core.Holder::value).orElse(null);
        *///?} else if >=26.1 {
        return SoundEvents.WOLF_SOUNDS.get(net.minecraft.world.entity.animal.wolf.WolfSoundVariants.SoundSet.CLASSIC).adultSounds().ambientSound().value();
        //?} else if >=1.21.11 {
        /*return SoundEvents.WOLF_SOUNDS.get(net.minecraft.world.entity.animal.wolf.WolfSoundVariants.SoundSet.CLASSIC).ambientSound().value();
        *///?} else {
        /*return SoundEvents.WOLF_AMBIENT;
        *///?}
    }

    /** The sulfur cube only exists from 26.2; older versions fall back to the slime. */
    public static SoundEvent sulfurCube() {
        //? if >=26.2 {
        return SoundEvents.SULFUR_CUBE_BOUNCE;
        //?} else {
        /*return SoundEvents.SLIME_JUMP_SMALL;
        *///?}
    }
    /** Mob added after 1.20.6; older versions borrow a similar sound. */
    public static SoundEvent copperGolem() {
        //? if >=1.21.11 {
        return SoundEvents.COPPER_GOLEM_SPIN;
        //?} else {
        /*return SoundEvents.IRON_GOLEM_STEP;
        *///?}
    }

    /** Mob added after 1.20.6; older versions borrow a similar sound. */
    public static SoundEvent happyGhast() {
        //? if >=1.21.11 {
        return SoundEvents.HAPPY_GHAST_AMBIENT;
        //?} else {
        /*return SoundEvents.GHAST_AMBIENT;
        *///?}
    }

    /** Mob added after 1.20.6; older versions borrow a similar sound. */
    public static SoundEvent nautilus() {
        //? if >=1.21.11 {
        return SoundEvents.NAUTILUS_AMBIENT;
        //?} else {
        /*return SoundEvents.DOLPHIN_AMBIENT;
        *///?}
    }

    /** Mob added after 1.20.6; older versions borrow a similar sound. */
    public static SoundEvent parched() {
        //? if >=1.21.11 {
        return SoundEvents.PARCHED_AMBIENT;
        //?} else {
        /*return SoundEvents.SKELETON_AMBIENT;
        *///?}
    }

    /** Mob added after 1.20.6; older versions borrow a similar sound. */
    public static SoundEvent creaking() {
        //? if >=1.21.11 {
        return SoundEvents.CREAKING_AMBIENT;
        //?} else {
        /*return SoundEvents.WOOD_STEP;
        *///?}
    }
    /** Mob added in 1.20.5/1.21; older versions borrow a similar sound. */
    public static SoundEvent armadillo() {
        //? if >=1.20.5 {
        return SoundEvents.ARMADILLO_AMBIENT;
        //?} else {
        /*return SoundEvents.RABBIT_AMBIENT;
        *///?}
    }

    /** Mob added in 1.20.5/1.21; older versions borrow a similar sound. */
    public static SoundEvent breeze() {
        //? if >=1.20.5 {
        return SoundEvents.BREEZE_IDLE_AIR;
        //?} else {
        /*return SoundEvents.BLAZE_AMBIENT;
        *///?}
    }

    /** Mob added in 1.20.5/1.21; older versions borrow a similar sound. */
    public static SoundEvent bogged() {
        //? if >=1.20.5 {
        return SoundEvents.BOGGED_AMBIENT;
        //?} else {
        /*return SoundEvents.SKELETON_AMBIENT;
        *///?}
    }
    /** Mob added in 1.19; older versions borrow a similar sound. */
    public static SoundEvent tadpole() {
        //? if >=1.19 {
        return SoundEvents.TADPOLE_FLOP;
        //?} else {
        /*return SoundEvents.COD_FLOP;
        *///?}
    }

    /** Mob added in 1.19; older versions borrow a similar sound. */
    public static SoundEvent frog() {
        //? if >=1.19 {
        return SoundEvents.FROG_AMBIENT;
        //?} else {
        /*return SoundEvents.SLIME_SQUISH_SMALL;
        *///?}
    }

    /** Amethyst arrived in 1.17; 1.16 uses the experience orb chime. */
    public static SoundEvent chime() {
        //? if >=1.17 {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
        //?} else {
        /*return SoundEvents.EXPERIENCE_ORB_PICKUP;
        *///?}
    }

    /** Mob added in 1.19; older versions borrow a similar sound. */
    public static SoundEvent allay() {
        //? if >=1.19 {
        return SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
        //?} else {
        /*return SoundEvents.VEX_AMBIENT;
        *///?}
    }

    /** Mob added in 1.19; older versions borrow a similar sound. */
    public static SoundEvent warden() {
        //? if >=1.19 {
        return SoundEvents.WARDEN_AMBIENT;
        //?} else {
        /*return SoundEvents.RAVAGER_AMBIENT;
        *///?}
    }

    /** Mob added in 1.19.4; older versions borrow a similar sound. */
    public static SoundEvent sniffer() {
        //? if >=1.19.4 {
        return SoundEvents.SNIFFER_IDLE;
        //?} else {
        /*return SoundEvents.HOGLIN_AMBIENT;
        *///?}
    }

    /** Mob added in 1.19.4; older versions borrow a similar sound. */
    public static SoundEvent camel() {
        //? if >=1.19.4 {
        return SoundEvents.CAMEL_AMBIENT;
        //?} else {
        /*return SoundEvents.LLAMA_AMBIENT;
        *///?}
    }
}
