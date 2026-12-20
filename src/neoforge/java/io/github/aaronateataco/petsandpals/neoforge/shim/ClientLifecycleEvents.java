package io.github.aaronateataco.petsandpals.neoforge.shim;

import net.minecraft.client.Minecraft;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Fabric's CLIENT_STARTED, fired on the first client tick. */
public final class ClientLifecycleEvents {
    public static final Event CLIENT_STARTED = new Event();

    @FunctionalInterface
    public interface ClientStarted {
        void onClientStarted(Minecraft client);
    }

    public static final class Event {
        private final List<ClientStarted> listeners = new CopyOnWriteArrayList<>();

        public void register(ClientStarted listener) {
            this.listeners.add(listener);
        }

        public void fire(Minecraft client) {
            for (ClientStarted listener : this.listeners) listener.onClientStarted(client);
        }
    }
}
