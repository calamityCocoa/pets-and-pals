package io.github.aaronateataco.petsandpals;

import io.github.aaronateataco.petsandpals.rendering.vanilla.allay.ClientAllayRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.armadillo.ClientArmadilloRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.axolotl.ClientAxolotlRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.bat.ClientBatRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.bee.ClientBeeRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.blaze.ClientBlazeRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.bogged.ClientBoggedRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.breeze.ClientBreezeRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.camel.ClientCamelRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.cat.ClientCatRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.cavespider.ClientCaveSpiderModel;
import io.github.aaronateataco.petsandpals.rendering.vanilla.cavespider.ClientCaveSpiderRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.chicken.ClientChickenModel;
import io.github.aaronateataco.petsandpals.rendering.vanilla.chicken.ClientChickenRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.cod.ClientCodRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.coppergolem.ClientCopperGolemRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.cow.ClientCowModel;
import io.github.aaronateataco.petsandpals.rendering.vanilla.cow.ClientCowRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.creaking.ClientCreakingRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.creeper.ClientCreeperRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.dolphin.ClientDolphinRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.donkey.ClientDonkeyRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.drowned.ClientDrownedRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.elderguardian.ClientElderGuardianRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.enderdragon.ClientEnderDragonRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.enderman.ClientEndermanRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.endermite.ClientEndermiteRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.evoker.ClientEvokerModel;
import io.github.aaronateataco.petsandpals.rendering.vanilla.evoker.ClientEvokerRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.fox.ClientFoxModel;
import io.github.aaronateataco.petsandpals.rendering.vanilla.fox.ClientFoxRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.frog.ClientFrogRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.ghast.ClientGhastRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.goat.ClientGoatModel;
import io.github.aaronateataco.petsandpals.rendering.vanilla.goat.ClientGoatRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.guardian.ClientGuardianRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.happyghast.ClientHappyGhastRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.hoglin.ClientHoglinModel;
import io.github.aaronateataco.petsandpals.rendering.vanilla.hoglin.ClientHoglinRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.horse.ClientHorseRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.husk.ClientHuskRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.irongolem.ClientIronGolemRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.llama.ClientLlamaRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.magmacube.ClientMagmaCubeRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.mooshroom.ClientMooshroomRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.nautilus.ClientNautilusRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.panda.ClientPandaRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.parched.ClientParchedRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.parrot.ClientParrotRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.phantom.ClientPhantomRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.pig.ClientPigRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.piglin.ClientPiglinRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.pillager.ClientPillagerModel;
import io.github.aaronateataco.petsandpals.rendering.vanilla.pillager.ClientPillagerRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.polarbear.ClientPolarBearRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.pufferfish.ClientPufferFishRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.rabbit.ClientRabbitModel;
import io.github.aaronateataco.petsandpals.rendering.vanilla.rabbit.ClientRabbitRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.ravager.ClientRavagerRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.salmon.ClientSalmonModel;
import io.github.aaronateataco.petsandpals.rendering.vanilla.salmon.ClientSalmonRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.sheep.ClientSheepModel;
import io.github.aaronateataco.petsandpals.rendering.vanilla.sheep.ClientSheepRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.sheep.ClientSheepWoolLayer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.shulker.ClientShulkerRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.silverfish.ClientSilverfishRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.skeleton.ClientSkeletonRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.slime.ClientSlimeRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.sniffer.ClientSnifferRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.snowgolem.ClientSnowGolemRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.spider.ClientSpiderRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.squid.ClientSquidRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.stray.ClientStrayRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.strider.ClientStriderRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.sulfur_cube.ClientSulfurCubeRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.tadpole.ClientTadpoleRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.tropicalfish.ClientTropicalFishRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.turtle.ClientTurtleRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.vex.ClientVexRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.villager.ClientVillagerRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.vindicator.ClientVindicatorRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.wanderingtrader.ClientWanderingTraderRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.warden.ClientWardenRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.witch.ClientWitchRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.wither.ClientWitherRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.witherskeleton.ClientWitherSkeletonRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.wolf.ClientWolfRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.zombie.ClientZombieRenderer;
import io.github.aaronateataco.petsandpals.rendering.vanilla.zombievillager.ClientZombieVillagerModel;
import io.github.aaronateataco.petsandpals.rendering.vanilla.zombievillager.ClientZombieVillagerRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.ambient.BatModel;
import net.minecraft.client.model.animal.allay.AllayModel;
import net.minecraft.client.model.animal.armadillo.AdultArmadilloModel;
import net.minecraft.client.model.animal.axolotl.AdultAxolotlModel;
import net.minecraft.client.model.animal.bee.AdultBeeModel;
import net.minecraft.client.model.animal.camel.AdultCamelModel;
import net.minecraft.client.model.animal.dolphin.DolphinModel;
import net.minecraft.client.model.animal.fish.CodModel;
import net.minecraft.client.model.animal.fish.PufferfishBigModel;
import net.minecraft.client.model.animal.frog.FrogModel;
import net.minecraft.client.model.animal.frog.TadpoleModel;
import net.minecraft.client.model.animal.golem.CopperGolemModel;
import net.minecraft.client.model.animal.golem.IronGolemModel;
import net.minecraft.client.model.animal.golem.SnowGolemModel;
import net.minecraft.client.model.animal.nautilus.NautilusModel;
import net.minecraft.client.model.animal.panda.PandaModel;
import net.minecraft.client.model.animal.parrot.ParrotModel;
import net.minecraft.client.model.animal.sniffer.SnifferModel;
import net.minecraft.client.model.animal.squid.SquidModel;
import net.minecraft.client.model.animal.turtle.AdultTurtleModel;
import net.minecraft.client.model.monster.blaze.BlazeModel;
import net.minecraft.client.model.monster.breeze.BreezeModel;
import net.minecraft.client.model.monster.creaking.CreakingModel;
import net.minecraft.client.model.monster.dragon.EnderDragonModel;
import net.minecraft.client.model.monster.enderman.EndermanModel;
import net.minecraft.client.model.monster.endermite.EndermiteModel;
import net.minecraft.client.model.monster.ghast.GhastModel;
import net.minecraft.client.model.monster.guardian.GuardianModel;
import net.minecraft.client.model.monster.phantom.PhantomModel;
import net.minecraft.client.model.monster.ravager.RavagerModel;
import net.minecraft.client.model.monster.shulker.ShulkerModel;
import net.minecraft.client.model.monster.silverfish.SilverfishModel;
import net.minecraft.client.model.monster.skeleton.BoggedModel;
import net.minecraft.client.model.monster.skeleton.SkeletonModel;
import net.minecraft.client.model.monster.slime.MagmaCubeModel;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.model.monster.spider.SpiderModel;
import net.minecraft.client.model.monster.strider.AdultStriderModel;
import net.minecraft.client.model.monster.vex.VexModel;
import net.minecraft.client.model.monster.warden.WardenModel;
import net.minecraft.client.model.monster.witch.WitchModel;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

import static io.github.aaronateataco.petsandpals.PetsInitializer.LOGGER;

/**
 * Another {@code initializer} class. This class does a couple of things:
 * <p> - Assigns renderers to the entities defined in {@link PetsInitializer}
 * <p> - Bakes models into the layers
 * <p> - Creates the keybind to open the config screen, by default {@code p}
 * <p> Suppresses: Deprecation warnings, as {@link EntityRenderers} is marked as
 * {@code deprecated}. I will likely have to find a suitable replacement sometime, but for now,
 * suppressing the warnings will work.
 *
 * @see PetsInitializer
 * @see Central
 */
public class PetsClientInitializer implements ClientModInitializer {

    public static List<String> ADDONS = new ArrayList<>();

    /**
     * Misc rendering stuff
     */
    @Override
    public void onInitializeClient() {

        this.createKeyBinding();
        this.createInteractionGuards();

        ClientCompat.registerRenderer(PetsInitializer.PET_ORB,
                io.github.aaronateataco.petsandpals.rendering.PetOrbRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.PET_RAFT,
                context -> (net.minecraft.client.renderer.entity.EntityRenderer) new io.github.aaronateataco.petsandpals.rendering.PetRaftRenderer(context));
        // Vanilla falling-block renderer draws the spawn-animation ghost block for free.
        ClientCompat.registerRenderer(PetsInitializer.PET_DWELLING,
                context -> (net.minecraft.client.renderer.entity.EntityRenderer) new net.minecraft.client.renderer.entity.FallingBlockRenderer(context));
        // the stand-in itself draws nothing: its "skin" (the real mob) is what you see
        ClientCompat.registerRenderer(PetsInitializer.MIMIC_PET,
                context -> (net.minecraft.client.renderer.entity.EntityRenderer) new net.minecraft.client.renderer.entity.NoopRenderer<>(context));
        ClientCompat.registerRenderer(PetsInitializer.SHEEP, ClientSheepRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.CAT, ClientCatRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.ALLAY, ClientAllayRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.ARMADILLO, ClientArmadilloRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.AXOLOTL, ClientAxolotlRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.BAT, ClientBatRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.CAMEL, ClientCamelRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.CHICKEN, ClientChickenRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.COD, ClientCodRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.COPPER_GOLEM, ClientCopperGolemRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.COW, ClientCowRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.DONKEY, ClientDonkeyRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.FROG, ClientFrogRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.HORSE, ClientHorseRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.MOOSHROOM, ClientMooshroomRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.PARROT, ClientParrotRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.PIG, ClientPigRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.RABBIT, ClientRabbitRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.SALMON, ClientSalmonRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.SNIFFER, ClientSnifferRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.SNOW_GOLEM, ClientSnowGolemRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.SQUID, ClientSquidRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.STRIDER, ClientStriderRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.TADPOLE, ClientTadpoleRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.TROPICAL_FISH, ClientTropicalFishRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.TURTLE, ClientTurtleRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.VILLAGER, ClientVillagerRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.WANDERING_TRADER, ClientWanderingTraderRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.BEE, ClientBeeRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.CAVE_SPIDER, ClientCaveSpiderRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.DOLPHIN, ClientDolphinRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.ENDERMAN, ClientEndermanRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.FOX, ClientFoxRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.GOAT, ClientGoatRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.IRON_GOLEM, ClientIronGolemRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.LLAMA, ClientLlamaRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.NAUTILUS, ClientNautilusRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.PANDA, ClientPandaRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.PIGLIN, ClientPiglinRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.POLAR_BEAR, ClientPolarBearRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.PUFFERFISH, ClientPufferFishRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.SPIDER, ClientSpiderRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.WOLF, ClientWolfRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.ELDER_GUARDIAN_COOKIE, ClientElderGuardianRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.HAPPY_GHAST, ClientHappyGhastRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.BLAZE, ClientBlazeRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.BOGGED, ClientBoggedRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.BREEZE, ClientBreezeRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.CREAKING, ClientCreakingRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.CREEPER, ClientCreeperRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.DROWNED, ClientDrownedRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.ENDERMITE, ClientEndermiteRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.EVOKER, ClientEvokerRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.GHAST, ClientGhastRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.GUARDIAN, ClientGuardianRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.HOGLIN, ClientHoglinRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.HUSK, ClientHuskRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.MAGMA_CUBE, ClientMagmaCubeRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.PARCHED, ClientParchedRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.PHANTOM, ClientPhantomRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.PILLAGER, ClientPillagerRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.RAVAGER, ClientRavagerRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.SHULKER, ClientShulkerRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.SILVERFISH, ClientSilverfishRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.SKELETON, ClientSkeletonRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.SLIME, ClientSlimeRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.STRAY, ClientStrayRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.VEX, ClientVexRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.VINDICATOR, ClientVindicatorRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.WARDEN, ClientWardenRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.WITCH, ClientWitchRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.WITHER_SKELETON, ClientWitherSkeletonRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.ZOMBIE, ClientZombieRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.ZOMBIE_VILLAGER, ClientZombieVillagerRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.ENDER_DRAGON, ClientEnderDragonRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.WITHER, ClientWitherRenderer::new);
        ClientCompat.registerRenderer(PetsInitializer.SULPHUR_CUBE, ClientSulfurCubeRenderer::new);

        ModelLayerRegistry.registerModelLayer(ClientSheepRenderer.SHEEP_LOCATION, ClientSheepModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientSheepWoolLayer.SHEEP_WOOL_LOCATION, ClientSheepModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientCatRenderer.CAT_LOCATION, ClientCatRenderer::createCatBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientAllayRenderer.ALLAY_TEXTURE, AllayModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientArmadilloRenderer.ARMADILLO_LOCATION, AdultArmadilloModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientAxolotlRenderer.AXOLOTL_LOCATION, AdultAxolotlModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientBatRenderer.BAT_LOCATION, BatModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientCamelRenderer.CAMEL_LOCATION, AdultCamelModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientChickenRenderer.CHICKEN_LOCATION, ClientChickenModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientCodRenderer.COD_LOCATION, CodModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientCopperGolemRenderer.COPPER_GOLEM_LOCATION, CopperGolemModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientCowRenderer.COW_LOCATION, ClientCowModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientDonkeyRenderer.DONKEY_LOCATION, ClientDonkeyRenderer::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientFrogRenderer.FROG_LOCATION, FrogModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientHorseRenderer.HORSE_LOCATION, ClientHorseRenderer::createBaseHorseLayer);
        ModelLayerRegistry.registerModelLayer(ClientMooshroomRenderer.MOOSHROOM_LOCATION, ClientCowModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientParrotRenderer.PARROT_LOCATION, ParrotModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientPigRenderer.PIG_LOCATION, ClientPigRenderer::createBasePigModel);
        ModelLayerRegistry.registerModelLayer(ClientRabbitRenderer.RABBIT_LOCATION, ClientRabbitRenderer::createBaseRabbitLayer);
        ModelLayerRegistry.registerModelLayer(ClientSalmonRenderer.SALMON_LOCATION, ClientSalmonModel::getTexturedModelData);
        ModelLayerRegistry.registerModelLayer(ClientSnifferRenderer.SNIFFER_LOCATION, SnifferModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientSnowGolemRenderer.SNOW_GOLEM, SnowGolemModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientSquidRenderer.SQUID_LOCATION, SquidModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientStriderRenderer.STRIDER_LOCATION, AdultStriderModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientTadpoleRenderer.TADPOLE_LOCATION, TadpoleModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientTurtleRenderer.TURTLE_LOCATION, AdultTurtleModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientVillagerRenderer.VILLAGER_LOCATION, ClientVillagerRenderer::createBaseVillagerLayer);
        ModelLayerRegistry.registerModelLayer(ClientWanderingTraderRenderer.WANDERING_TRADER_LOCATION, ClientVillagerRenderer::createBaseVillagerLayer);
        ModelLayerRegistry.registerModelLayer(ClientBeeRenderer.BEE_LOCATION, AdultBeeModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientCaveSpiderRenderer.CAVE_SPIDER_LOCATION, ClientCaveSpiderModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientDolphinRenderer.DOLPHIN_LOCATION, DolphinModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientEndermanRenderer.ENDERMAN_LOCATION, EndermanModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientFoxRenderer.FOX_LOCATION, ClientFoxModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientGoatRenderer.GOAT_LOCATION, ClientGoatModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientIronGolemRenderer.IRON_GOLEM_LOCATION, IronGolemModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientLlamaRenderer.LLAMA_LOCATION, ClientLlamaRenderer::createLlamaLayer);
        ModelLayerRegistry.registerModelLayer(ClientNautilusRenderer.NAUTILUS_LOCATION, NautilusModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientPandaRenderer.PANDA_LOCAITON, PandaModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientPiglinRenderer.PIGLIN_LOCATION, ClientPiglinRenderer::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientPolarBearRenderer.POLAR_BEAR_LOCATION, ClientPolarBearRenderer::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientPufferFishRenderer.PUFFERFISH_LOCATION, PufferfishBigModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientSpiderRenderer.SPIDER_LOCATION, SpiderModel::createSpiderBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientWolfRenderer.WOLF_LOCATION, ClientWolfRenderer::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientElderGuardianRenderer.ELDER_GUARDIAN_LOCATION, GuardianModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientHappyGhastRenderer.GHAST_LOCATION, ClientHappyGhastRenderer::createGhastBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientBlazeRenderer.BLAZE_LOCATION, BlazeModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientBoggedRenderer.BOGGED_LOCATION, BoggedModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientBreezeRenderer.BREEZE_LOCATION, BreezeModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientCreakingRenderer.CREAKING_LOCATION, CreakingModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientCreeperRenderer.CREEPER_LOCATION, ClientCreeperRenderer::createBaseCreeperLayer);
        ModelLayerRegistry.registerModelLayer(ClientDrownedRenderer.DROWNED_LOCATION, ClientDrownedRenderer::createBaseDrownedLayer);
        ModelLayerRegistry.registerModelLayer(ClientEndermiteRenderer.ENDERMITE_LOCATION, EndermiteModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientEvokerRenderer.EVOKER_LOCATION, ClientEvokerModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientGhastRenderer.GHAST_LOCATION, GhastModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientGuardianRenderer.GUARDIAN_LOCATION, GuardianModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientHoglinRenderer.HOGLIN_LOCATION, ClientHoglinModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientHuskRenderer.HUSK_LOCATION, ClientZombieRenderer::createBaseZombieLayer);
        ModelLayerRegistry.registerModelLayer(ClientMagmaCubeRenderer.MAGMA_CUBE_LOCATION, MagmaCubeModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientParchedRenderer.PARCHED_LOCATION, SkeletonModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientPhantomRenderer.PHANTOM_LOCATION, PhantomModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientPillagerRenderer.PILLAGER_LOCATION, ClientPillagerModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientRavagerRenderer.RAVAGER_LOCATION, RavagerModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientShulkerRenderer.SHULKER_LOCATION, ShulkerModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientSilverfishRenderer.SILVERFISH_LOCATION, SilverfishModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientSkeletonRenderer.SKELETON_LOCATION, SkeletonModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientSlimeRenderer.SLIME_LOCATION, SlimeModel::createInnerBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientStrayRenderer.STRAY_LOCATION, SkeletonModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientVexRenderer.VEX_LOCATION, VexModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientVindicatorRenderer.VINDICATOR_LOCATION, ClientEvokerModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientWardenRenderer.WARDEN_LOCATION, WardenModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientWitchRenderer.WITCH_LOCATION, WitchModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientWitherSkeletonRenderer.WITHER_SKELETON_LOCATION, SkeletonModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientZombieRenderer.ZOMBIE_LOCATION, ClientZombieRenderer::createBaseZombieLayer);
        ModelLayerRegistry.registerModelLayer(ClientZombieVillagerRenderer.ZOMBIE_VILLAGER_LOCATION, ClientZombieVillagerModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientEnderDragonRenderer.ENDER_DRAGON_LOCATION, EnderDragonModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(ClientWitherRenderer.WITHER_LOCATION, ClientWitherRenderer::createBaseWitherLayer);
        //? if >=26.2 {
        ModelLayerRegistry.registerModelLayer(ClientSulfurCubeRenderer.SULFUR_CUBE_LOCATION, net.minecraft.client.model.monster.slime.SulfurCubeModel::createOuterBodyLayer);
        //?} else {
        /*ModelLayerRegistry.registerModelLayer(ClientSulfurCubeRenderer.SULFUR_CUBE_LOCATION, SlimeModel::createOuterBodyLayer);
        *///?}

        ClientLifecycleEvents.CLIENT_STARTED.register((mc) -> {
            LOGGER.info("Pets&Pals addons loaded:{}", ADDONS);
        });
    }

    /**
     * Registers the key binding and an {@code END_CLIENT_TICK} event to check if the key
     * is pressed
     */
    /** The "Turn Pet On/Off" and "Call Pet to You" keys; public so the in-game tests can press them. */
    public static KeyMapping TOGGLE_PET_KEY;
    public static KeyMapping CALL_PET_KEY;

    void createKeyBinding() {
        KeyMapping.Category category = new KeyMapping.Category(Identifier.fromNamespaceAndPath(PetsInitializer.MOD_ID, "petsandpals.keymapping"));
        KeyMapping keyMapping = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                // a namespaced key, so it can't clash with another mod's "Open Pets Menu" (Fabric
                // refuses two key mappings with the same name and the game won't start)
                "key.pets-and-pals.open_menu",
                // InputConstants, not the LWJGL key constants: 26.3 replaces that input library
                com.mojang.blaze3d.platform.InputConstants.KEY_SEMICOLON, category));

        // unbound by default so they can't fight another mod's keys; set them in Controls
        KeyMapping toggleKey = TOGGLE_PET_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.pets-and-pals.toggle_pet", com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue(), category));
        KeyMapping callKey = CALL_PET_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.pets-and-pals.call_pet", com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue(), category));

        ClientTickEvents.END_CLIENT_TICK.register((client) -> {
            if (keyMapping.consumeClick()) {
                ClientCompat.setScreen(client, PetsConfigScreen.getInstance().getModConfigScreenFactory().create(ClientCompat.screen(client)));
            }
            while (toggleKey.consumeClick()) {
                if (client.player == null) continue;
                boolean on = Central.togglePet();
                ClientCompat.tell(client.player, net.minecraft.network.chat.Component.literal("§b[Pets&Pals] §7Pet " + (on ? "§aon" : "§coff")));
            }
            while (callKey.consumeClick()) {
                if (client.player == null) continue;
                if (Boolean.TRUE.equals(Central.CONFIG.petOn)) {
                    Central.callPet();
                    ClientCompat.tell(client.player, net.minecraft.network.chat.Component.literal("§b[Pets&Pals] §7Your pet is back at your side"));
                } else {
                    ClientCompat.tell(client.player, net.minecraft.network.chat.Component.literal("§b[Pets&Pals] §7Your pet is off"));
                }
            }
        });
    }

    /**
     * Our pets only exist on this client, with negative ids. Hitting or right-clicking one used to
     * send the server an interaction packet for an entity it has never heard of, which strict
     * anti-cheats can flag. Handle those clicks here and send nothing.
     */
    void createInteractionGuards() {
        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                level.isClientSide() && entity.getId() < 0
                        ? net.minecraft.world.InteractionResult.FAIL
                        : net.minecraft.world.InteractionResult.PASS);
        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!level.isClientSide() || entity.getId() >= 0) return net.minecraft.world.InteractionResult.PASS;
            // Fabric asks once per click (from Minecraft.startUseItem). FAIL cancels the click
            // without a packet; SUCCESS or CONSUME would send one, so we act here and return FAIL.
            if (entity instanceof io.github.aaronateataco.petsandpals.mob.AbstractPet pet) {
                if (pet.mobInteract(player, hand).consumesAction()) ClientCompat.swing(player, hand);
            }
            return net.minecraft.world.InteractionResult.FAIL;
        });
    }
}
