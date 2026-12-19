package io.github.aaronateataco.petsandpals.neoforge.shim;

import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** The parts of Fabric's {@code FabricLoader} the mod uses, answered by NeoForge's mod list. */
public final class FabricLoader {
    private static final FabricLoader INSTANCE = new FabricLoader();

    public static FabricLoader getInstance() {
        return INSTANCE;
    }

    public boolean isModLoaded(String id) {
        ModList mods = ModList.get();
        // NeoForge mod ids can't hold '-', so "entity-culling" style ids are also tried with '_'
        return mods != null && (mods.isLoaded(id) || mods.isLoaded(id.replace('-', '_')));
    }

    public Path getConfigDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    public Optional<ModContainer> getModContainer(String id) {
        ModList mods = ModList.get();
        if (mods == null) return Optional.empty();
        Optional<? extends net.neoforged.fml.ModContainer> found = mods.getModContainerById(id);
        if (found.isEmpty()) found = mods.getModContainerById(id.replace('-', '_'));
        return found.map(c -> new ModContainer(c.getModId(), c.getModInfo().getDisplayName()));
    }

    /** Addons register through Fabric entrypoints, which NeoForge doesn't have (yet). */
    public <T> List<EntrypointContainer<T>> getEntrypointContainers(String key, Class<T> type) {
        return List.of();
    }

    public record ModContainer(String id, String name) {
        public ModMetadata getMetadata() {
            return new ModMetadata(this.id, this.name);
        }
    }

    public record ModMetadata(String getId, String getName) {
    }
}
