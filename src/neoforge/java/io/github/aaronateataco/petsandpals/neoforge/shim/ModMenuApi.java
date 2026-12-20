package io.github.aaronateataco.petsandpals.neoforge.shim;

/** Mod Menu's entrypoint shape (see {@code PetsConfigScreen}). */
public interface ModMenuApi {
    default ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> null;
    }
}
