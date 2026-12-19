package io.github.aaronateataco.petsandpals.neoforge.shim;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Fabric's attack callback. Fired from NeoForge's InputEvent.InteractionKeyMappingTriggered, which
 * comes before the game sends the server anything, so cancelling it sends no packet.
 */
@FunctionalInterface
public interface AttackEntityCallback {
    Event EVENT = new Event();

    InteractionResult interact(Player player, Level level, InteractionHand hand, Entity entity, EntityHitResult hit);

    final class Event {
        private final List<AttackEntityCallback> listeners = new CopyOnWriteArrayList<>();

        public void register(AttackEntityCallback listener) {
            this.listeners.add(listener);
        }

        public InteractionResult fire(Player player, Level level, InteractionHand hand, Entity entity, EntityHitResult hit) {
            for (AttackEntityCallback listener : this.listeners) {
                InteractionResult result = listener.interact(player, level, hand, entity, hit);
                if (result != InteractionResult.PASS) return result;
            }
            return InteractionResult.PASS;
        }
    }
}
