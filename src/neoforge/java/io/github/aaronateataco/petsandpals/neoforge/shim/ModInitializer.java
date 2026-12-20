package io.github.aaronateataco.petsandpals.neoforge.shim;

/** Stands in for Fabric's {@code ModInitializer}; {@code PetsAndPalsNeoForge} calls it. */
public interface ModInitializer {
    void onInitialize();
}
