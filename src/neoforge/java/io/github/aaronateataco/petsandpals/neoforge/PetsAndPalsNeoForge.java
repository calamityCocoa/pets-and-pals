package io.github.aaronateataco.petsandpals.neoforge;

import io.github.aaronateataco.petsandpals.Central;
import io.github.aaronateataco.petsandpals.PetsClientInitializer;
import io.github.aaronateataco.petsandpals.PetsConfigScreen;
import io.github.aaronateataco.petsandpals.PetsInitializer;
import io.github.aaronateataco.petsandpals.neoforge.shim.AttackEntityCallback;
import io.github.aaronateataco.petsandpals.neoforge.shim.ClientCommandRegistrationCallback;
import io.github.aaronateataco.petsandpals.neoforge.shim.ClientLifecycleEvents;
import io.github.aaronateataco.petsandpals.neoforge.shim.ClientPlayConnectionEvents;
import io.github.aaronateataco.petsandpals.neoforge.shim.ClientTickEvents;
import io.github.aaronateataco.petsandpals.neoforge.shim.FabricDefaultAttributeRegistry;
import io.github.aaronateataco.petsandpals.neoforge.shim.KeyMappingHelper;
import io.github.aaronateataco.petsandpals.neoforge.shim.ModelLayerRegistry;
import io.github.aaronateataco.petsandpals.neoforge.shim.UseEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * NeoForge entry point. The mod itself is written against Fabric; this runs its three Fabric
 * initializers and forwards NeoForge's events to the look-alike Fabric events in {@code shim}.
 */
@Mod(value = PetsAndPalsNeoForge.MOD_ID, dist = Dist.CLIENT)
public final class PetsAndPalsNeoForge {
    /** NeoForge mod ids can't contain '-'; assets and registry ids keep "pets-and-pals". */
    public static final String MOD_ID = "pets_and_pals";

    private static boolean initialized;
    private static boolean started;

    public PetsAndPalsNeoForge(IEventBus modBus, ModContainer container) {
        // The entity types and the raft block are registered straight into the vanilla
        // registries when PetsInitializer loads; NeoForge only unfreezes them during RegisterEvent.
        modBus.addListener(RegisterEvent.class, event -> {
            initialize();
            //? if >=26.4 {
            /*// renderers are registry entries from 26.4 on; this event is the only time that registry is open
            if (event.getRegistryKey().equals(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER.key())) {
                io.github.aaronateataco.petsandpals.neoforge.shim.EntityRendererRegistry.PENDING.forEach((type, provider) ->
                        net.minecraft.core.Registry.register((net.minecraft.core.Registry) net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type), provider));
            }
            *///?}
        });
        // Central needs the Minecraft instance, which doesn't exist yet during RegisterEvent
        modBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(() -> {
            new Central().onInitializeClient();
            PetsInitializer.LOGGER.info("Pets&Pals is running on NeoForge");
        }));
        modBus.addListener(EntityAttributeCreationEvent.class, event ->
                FabricDefaultAttributeRegistry.PENDING.forEach((type, attributes) -> event.put(type, attributes.get())));
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            KeyMappingHelper.eventFired = true;
            Set<KeyMapping.Category> categories = new LinkedHashSet<>();
            for (KeyMapping mapping : KeyMappingHelper.PENDING) categories.add(mapping.getCategory());
            categories.forEach(event::registerCategory);
            KeyMappingHelper.PENDING.forEach(event::register);
            KeyMappingHelper.PENDING.clear();
        });
        modBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class, event ->
                ModelLayerRegistry.PENDING.forEach(event::registerLayerDefinition));

        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> {
            Minecraft client = Minecraft.getInstance();
            if (!started) {
                started = true;
                ClientLifecycleEvents.CLIENT_STARTED.fire(client);
            }
            ClientTickEvents.END_CLIENT_TICK.fire(client);
        });
        NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class, event ->
                ClientCommandRegistrationCallback.EVENT.fire(event.getDispatcher(), event.getBuildContext()));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event ->
                ClientPlayConnectionEvents.JOIN.fire(Minecraft.getInstance().getConnection(), Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event ->
                ClientPlayConnectionEvents.DISCONNECT.fire(Minecraft.getInstance().getConnection(), Minecraft.getInstance()));
        // Before the game sends the server anything for a click, so our client-only pets
        // never show up in an interaction packet (see PetsClientInitializer#createInteractionGuards).
        NeoForge.EVENT_BUS.addListener(InputEvent.InteractionKeyMappingTriggered.class, event -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null || client.level == null || !(client.hitResult instanceof EntityHitResult hit)) return;
            InteractionResult result = InteractionResult.PASS;
            if (event.isAttack()) {
                result = AttackEntityCallback.EVENT.fire(client.player, client.level, event.getHand(), hit.getEntity(), hit);
            } else if (event.isUseItem()) {
                result = UseEntityCallback.EVENT.fire(client.player, client.level, event.getHand(), hit.getEntity(), hit);
            }
            if (result != InteractionResult.PASS) {
                event.setSwingHand(false);
                event.setCanceled(true);
            }
        });

        // the mod list's "Config" button opens the Menagerie, like Mod Menu's on Fabric
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) ->
                PetsConfigScreen.getInstance().getModConfigScreenFactory().create(parent));
    }

    private static synchronized void initialize() {
        if (initialized) return;
        initialized = true;
        new PetsInitializer().onInitialize();
        // key mappings, renderers and model layers: before NeoForge's events for them
        new PetsClientInitializer().onInitializeClient();
    }
}
