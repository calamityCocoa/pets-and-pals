package io.github.aaronateataco.petsandpals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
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

        // Vanilla falling-block renderer draws the spawn-animation ghost block for free.
        ClientCompat.registerRenderer(PetsInitializer.PET_DWELLING,
                context -> (net.minecraft.client.renderer.entity.EntityRenderer) new net.minecraft.client.renderer.entity.FallingBlockRenderer(context));
        // the stand-in draws nothing for an "any mob" pet (its skin, the real mob, is what you
        // see), and the pack's model for a pet-pack pet
        //? if >=1.21.2 {
        ClientCompat.registerRenderer(PetsInitializer.MIMIC_PET,
                context -> (net.minecraft.client.renderer.entity.EntityRenderer) new io.github.aaronateataco.petsandpals.rendering.PackPetRenderer(context));
        //?} else {
        /*ClientCompat.registerRenderer(PetsInitializer.MIMIC_PET,
                context -> (net.minecraft.client.renderer.entity.EntityRenderer) new io.github.aaronateataco.petsandpals.rendering.legacy.LegacyPackPetRenderer(context));
        *///?}
        //? if >=1.21.2 {
        io.github.aaronateataco.petsandpals.rendering.PetRenderers.registerAll();
        //?} else {
        /*io.github.aaronateataco.petsandpals.rendering.legacy.LegacyPetRenderers.registerAll();
        *///?}

        ClientLifecycleEvents.CLIENT_STARTED.register((mc) -> {
            LOGGER.info("Pets&Pals addons loaded:{}", ADDONS);
        });
        if (Boolean.getBoolean("petsandpals.smokeTest")) this.registerSmokeTest();
        if (Boolean.getBoolean("petsandpals.selfTest")) io.github.aaronateataco.petsandpals.selftest.SelfTest.register();
    }

    /**
     * CI start-up check for versions too old for Fabric's client game tests: once the title
     * menu has been up for a few seconds, log a marker and quit.
     */
    private void registerSmokeTest() {
        int[] titleTicks = {0};
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // the first launch shows an accessibility screen before the title screen, so any
            // menu counts once resource loading (the overlay) has finished
            if (ClientCompat.screen(client) == null) return;
            //? if <1.21.2 {
            /*if (client.getOverlay() != null) return;
            *///?}
            titleTicks[0]++;
            // then open the Menagerie for a few seconds, so its drawing code runs too
            if (titleTicks[0] == 100) {
                ClientCompat.setScreen(client, new io.github.aaronateataco.petsandpals.gui.MenagerieScreen(null));
            } else if (titleTicks[0] == 190) {
                ClientCompat.screenshot(client);
            } else if (titleTicks[0] == 200) {
                LOGGER.info("PETS_SMOKE_OK: client is up and drew {} with {} Pets&Pals entity types",
                        ClientCompat.screen(client).getClass().getSimpleName(),
                        net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.keySet().stream()
                                .filter(id -> id.getNamespace().equals(PetsInitializer.MOD_ID)).count());
                client.stop();
            }
        });
    }

    /**
     * Registers the key binding and an {@code END_CLIENT_TICK} event to check if the key
     * is pressed
     */
    /** The "Turn Pet On/Off" and "Call Pet to You" keys; public so the in-game tests can press them. */
    public static KeyMapping TOGGLE_PET_KEY;
    public static KeyMapping CALL_PET_KEY;
    public static KeyMapping TRICK_KEY;
    public static KeyMapping NEXT_LOOK_KEY;

    void createKeyBinding() {
        //? if >=1.21.9 {
        KeyMapping.Category category = new KeyMapping.Category(Identifier.fromNamespaceAndPath(PetsInitializer.MOD_ID, "petsandpals.keymapping"));
        //?} else {
        /*// key categories were plain translation keys before 1.21.9
        String category = "key.category.pets-and-pals.petsandpals.keymapping";
        *///?}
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
        KeyMapping trickKey = TRICK_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.pets-and-pals.trick", com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue(), category));
        KeyMapping nextLookKey = NEXT_LOOK_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.pets-and-pals.next_look", com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue(), category));

        ClientTickEvents.END_CLIENT_TICK.register((client) -> {
            if (keyMapping.consumeClick()) {
                ClientCompat.setScreen(client, PetsConfigScreen.getInstance().getModConfigScreenFactory().create(ClientCompat.screen(client)));
            }
            while (toggleKey.consumeClick()) {
                if (client.player == null) continue;
                boolean on = Central.togglePet();
                ClientCompat.tell(client.player, net.minecraft.network.chat.Component.literal("§b[Pets&Pals] §7Pet " + (on ? "§aon" : "§coff")));
            }
            while (trickKey.consumeClick()) {
                if (client.player != null && ClientCompat.screen(client) == null) Central.openPetMenu();
            }
            while (nextLookKey.consumeClick()) {
                if (client.player == null) continue;
                ClientCompat.tell(client.player, net.minecraft.network.chat.Component.literal(
                        "§b[Pets&Pals] §7" + io.github.aaronateataco.petsandpals.locker.Locker.wearNext()));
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
