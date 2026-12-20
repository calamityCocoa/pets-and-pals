package io.github.aaronateataco.petsandpals.neoforge.shim;

/** Stands in for Fabric's {@code ClientModInitializer}; {@code PetsAndPalsNeoForge} calls it. */
public interface ClientModInitializer {
    void onInitializeClient();
}
