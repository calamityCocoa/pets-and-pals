package io.github.aaronateataco.petsandpals;

import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;

/**
 * Stores all the values that are serialized into a JSON config located at {@code ./minecraft/config/pets-and-pals.json}
 * These values include whether the pet is on, whether the pet is a baby, and the names
 * and skins for each pet. For the actual rendering of the config screen, see {@link PetsConfigScreen}.
 *
 * @see io.github.aaronateataco.petsandpals.Central
 * @see io.github.aaronateataco.petsandpals.Central#CONFIG
 * @see me.shedaniel.autoconfig.ConfigData
 */
// "pets-and-pals", not the generic "petsconfig" the original Pets Mod used: with both mods
// installed they read and rewrote one file with different layouts
@Config(name = PetsConfig.FILE_NAME)
public class PetsConfig implements ConfigData {
    public Boolean petOn;
    public String activePet;
    public float petSpeed = 1.0f;
    public Float petVolume = 1.0f;
    public String raftWood = "spruce";
    public String cushionColor = "none";
    public String penguinName;
    public String duckName;
    public String racoonName;
    public String racoonSkin;
    public String duckSkin;
    public String sheepName;
    public String catSkin;
    public String catName;
    public String allayName;
    public String armadilloName;
    public String axolotlName;
    public String axolotlSkin;
    public String batName;
    public String camelName;
    public String camelSkin;
    public String chickenName;
    public String chickenSkin;
    public String codName;
    public String copperGolemName;
    public String copperGolemSkin;
    public String cowName;
    public String cowSkin;
    public String donkeyName;
    public String frogName;
    public String frogSkin;
    public String horseName;
    public String horseSkin;
    public String mooshroomName;
    public String mooshroomSkin;
    public String muleName;
    public String parrotName;
    public String parrotSkin;
    public String pigName;
    public String pigSkin;
    public String rabbitName;
    public String rabbitSkin;
    public String salmonName;
    public String sheepSkin;
    public String snifferName;
    public String snowGolemName;
    public String snowGolemSkin;
    public String squidName;
    public String squidSkin;
    public String striderName;
    public String striderSkin;
    public String tadpoleName;
    public String tropicalFishName;
    public String tropicalFishSkin;
    public String turtleName;
    public String villagerName;
    public String villagerSkin;
    public String wanderingTraderName;

    public String beeName;
    public String beeSkin;
    public String caveSpiderName;
    public String dolphinName;
    public String endermanName;
    public String foxName;
    public String foxSkin;
    public String goatName;
    public String ironGolemName;
    public String llamaName;
    public String llamaSkin;
    public String nautilusName;
    public String nautilusSkin;
    public String pandaName;
    public String pandaSkin;
    public String piglinName;
    public String piglinSkin;
    public String polarBearName;
    public String pufferFishName;
    public String spiderName;
    public String wolfName;
    public String wolfSkin;

    public String blazeName;
    public String breezeName;
    public String creakingName;
    public String creeperName;
    public String creeperSkin;
    public String elderGuardianName;
    public String endermiteName;
    public String evokerName;
    public String ghastName;
    public String happyGhastName;
    public String guardianName;
    public String hoglinName;
    public String hoglinSkin;
    public String magmaCubeName;
    public String magmaCubeSkin;
    public String phantomName;
    public String pillagerName;
    public String ravagerName;
    public String shulkerName;
    public String shulkerSkin;
    public String silverfishName;
    public String skeletonName;
    public String boggedName;
    public String parchedName;
    public String strayName;
    public String witherSkeletonName;
    public String slimeName;
    public String slimeSkin;
    public String vexName;
    public String vindicatorName;
    public String wardenName;
    public String witchName;
    public String zombieName;
    public String huskName;
    public String drownedName;
    public String zombieVillagerName;
    public String zombieVillagerSkin;

    public String enderDragonName;
    public String witherName;
    public String witherSkin;

    public String angryGhastName;
    public String batatoName;
    public String diamondChickenName;
    public String loveGolemName;
    public String megaSpudName;
    public String moonCowName;
    public String nerdCreeperName;
    public String pinkWitherName;
    public String plaguewhaleSlabName;
    public String poisonousPotatoZombieName;
    public String potatoHuskName;
    public String rayTracingName;
    public String redstoneBugName;
    public String smilingCreeperName;
    public String toxfinSlabName;
    public String traitorSkin;
    public String traitorName;
    public String dumboOctopusName;
    public String dumboOctopusSkin;
    public String koiName;
    public String stingrayName;

    public String headSkin;
    public String headName;

    public boolean isBaby;
    /** Epoch millis when the current baby pet grows up; 0 means not tracked (adult, or pre-existing config). */
    public long babyGrowAt;
    /** Golden dandelion applied: baby stays a baby, ignoring {@link #babyGrowAt}. */
    public boolean babyLocked;

    public String sulfurCubeName;
    public String sulfurCubeSkin;

    /**
     * Names and skins for addon pets (see {@link io.github.aaronateataco.petsandpals.api.PetsAndPalsApi}),
     * keyed by species id such as {@code "myaddon:fennec_fox"}. Built-in pets still use the fields above.
     */
    public java.util.Map<String, String> addonPetNames = new java.util.HashMap<>();
    public java.util.Map<String, String> addonPetSkins = new java.util.HashMap<>();
    /** Mob ids picked with {@code /petentity}, e.g. {@code "friendsandfoes:moobloom"}. */
    public java.util.List<String> entityPets = new java.util.ArrayList<>();
    /** How to act around your real (tamed, server-side) pets: "greet" or "stepaside". */
    public String realPetMode = "greet";
    /**
     * Whether commands also get their short names ({@code /pet}, {@code /petskin}, ...) next to
     * {@code /pals ...}. Turn off on servers whose own {@code /pet} commands they'd hide.
     */
    public Boolean shortCommands = true;
    /** "Lively moods": idle pottering, naps, reactions (hi, eye contact, cheers) and tricks. */
    public Boolean lifelike = true;
    /** "Share my pet": show your pet to, and see the pets of, players on the same server who turned it on too. Off by default. */
    public Boolean sharePet = false;
    /** The pet-sharing relay to use; blank means the public one. */
    public String relayUrl = "";
    /** Show the pet on Dreams Menu's title screen, when that mod is installed. */
    public Boolean titlePet = true;
    /** Friendship points per pet, as {@code "fox=120;cat=30"} (see Friendship). */
    public String friendship = "";
    /** What each pet wears, as {@code "wolf=straw_hat-bandana-red"} (see Outfit). */
    public String outfits = "";
    /** The locker's saved looks, one per line (see PetLook). */
    public java.util.List<String> looks = new java.util.ArrayList<>();

    public static final String FILE_NAME = "pets-and-pals";
    static final String LEGACY_FILE_NAME = "petsconfig";

    /**
     * Copies settings from the old {@code petsconfig.json} the first time this version runs, so
     * nobody loses their pets' names and skins. The old file is left alone for the original mod.
     */
    static void migrateLegacyFile() {
        java.nio.file.Path dir = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
        java.nio.file.Path current = dir.resolve(FILE_NAME + ".json");
        java.nio.file.Path legacy = dir.resolve(LEGACY_FILE_NAME + ".json");
        if (java.nio.file.Files.exists(current) || !java.nio.file.Files.exists(legacy)) return;
        try {
            java.nio.file.Files.copy(legacy, current);
        } catch (java.io.IOException e) {
            PetsInitializer.LOGGER.warn("Couldn't copy settings from {}", legacy, e);
        }
    }
}
