package io.github.aaronateataco.petsandpals.neoforge.shim;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Fabric's client command callback, fired from NeoForge's RegisterClientCommandsEvent. */
@FunctionalInterface
public interface ClientCommandRegistrationCallback {
    Event EVENT = new Event();

    void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext registryAccess);

    final class Event {
        private final List<ClientCommandRegistrationCallback> listeners = new CopyOnWriteArrayList<>();

        public void register(ClientCommandRegistrationCallback listener) {
            this.listeners.add(listener);
        }

        public void fire(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
            for (ClientCommandRegistrationCallback listener : this.listeners) listener.register(dispatcher, context);
        }
    }
}
