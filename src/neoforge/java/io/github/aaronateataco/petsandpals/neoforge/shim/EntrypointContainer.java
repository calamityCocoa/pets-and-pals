package io.github.aaronateataco.petsandpals.neoforge.shim;

/** Fabric's entrypoint container shape (never filled on NeoForge). */
public interface EntrypointContainer<T> {
    T getEntrypoint();

    FabricLoader.ModContainer getProvider();
}
