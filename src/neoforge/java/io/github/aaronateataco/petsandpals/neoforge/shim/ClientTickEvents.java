package io.github.aaronateataco.petsandpals.neoforge.shim;

import net.minecraft.client.Minecraft;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Fabric's END_CLIENT_TICK, fired from NeoForge's ClientTickEvent.Post. */
public final class ClientTickEvents {
    public static final Event END_CLIENT_TICK = new Event();

    @FunctionalInterface
    public interface EndTick {
        void onEndTick(Minecraft client);
    }

    public static final class Event {
        private final List<EndTick> listeners = new CopyOnWriteArrayList<>();

        public void register(EndTick listener) {
            this.listeners.add(listener);
        }

        public void fire(Minecraft client) {
            for (EndTick listener : this.listeners) listener.onEndTick(client);
        }
    }
}
