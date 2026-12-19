package io.github.aaronateataco.petsandpals.compat.legacy116;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.Entity;

/**
 * Minecraft 1.16 only: renderers were built from the EntityRenderDispatcher, and the
 * renderer "provider + context" pair arrived in 1.17. This stands in for it so the
 * renderer code stays the same on every version.
 */
@FunctionalInterface
public interface EntityRendererProvider<T extends Entity> {
    EntityRenderer<T> create(Context context);

    final class Context {
        public final EntityRenderDispatcher dispatcher;

        public Context(EntityRenderDispatcher dispatcher) {
            this.dispatcher = dispatcher;
        }

        public ItemRenderer getItemRenderer() {
            return Minecraft.getInstance().getItemRenderer();
        }
    }
}
