package io.github.aaronateataco.petsandpals.compat.legacy118;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v1.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v1.FabricClientCommandSource;

/**
 * Fabric's client command callback (command API v2) arrived with 1.19. Before that, client
 * commands went straight onto {@link ClientCommandManager#DISPATCHER}; this keeps the v2 shape.
 */
public final class ClientCommandRegistrationCallback {
    public static final ClientCommandRegistrationCallback EVENT = new ClientCommandRegistrationCallback();

    @FunctionalInterface
    public interface Registration {
        void register(CommandDispatcher<FabricClientCommandSource> dispatcher, Object registryAccess);
    }

    public void register(Registration registration) {
        registration.register(ClientCommandManager.DISPATCHER, null);
    }
}
