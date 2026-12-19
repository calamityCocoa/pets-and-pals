package io.github.aaronateataco.petsandpals.neoforge.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Fabric's JOIN / DISCONNECT, fired from NeoForge's ClientPlayerNetworkEvent. */
public final class ClientPlayConnectionEvents {
    public static final JoinEvent JOIN = new JoinEvent();
    public static final DisconnectEvent DISCONNECT = new DisconnectEvent();

    @FunctionalInterface
    public interface Join {
        void onPlayReady(ClientPacketListener handler, Object sender, Minecraft client);
    }

    @FunctionalInterface
    public interface Disconnect {
        void onPlayDisconnect(ClientPacketListener handler, Minecraft client);
    }

    public static final class JoinEvent {
        private final List<Join> listeners = new CopyOnWriteArrayList<>();

        public void register(Join listener) {
            this.listeners.add(listener);
        }

        public void fire(ClientPacketListener handler, Minecraft client) {
            for (Join listener : this.listeners) listener.onPlayReady(handler, null, client);
        }
    }

    public static final class DisconnectEvent {
        private final List<Disconnect> listeners = new CopyOnWriteArrayList<>();

        public void register(Disconnect listener) {
            this.listeners.add(listener);
        }

        public void fire(ClientPacketListener handler, Minecraft client) {
            for (Disconnect listener : this.listeners) listener.onPlayDisconnect(handler, client);
        }
    }
}
