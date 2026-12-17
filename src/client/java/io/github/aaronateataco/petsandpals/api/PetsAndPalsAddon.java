package io.github.aaronateataco.petsandpals.api;

/**
 * Entrypoint for Pets&Pals addons. List your implementation in your {@code fabric.mod.json}:
 *
 * <pre>{@code
 * "entrypoints": {
 *   "pets-and-pals": ["com.example.myaddon.MyPets"]
 * }
 * }</pre>
 *
 * Pets&Pals calls {@link #registerPets(PetsAndPalsApi.Registrar)} once on the client, after
 * its own config has loaded and before any pet is summoned.
 *
 * @since 0.35.0
 */
@FunctionalInterface
public interface PetsAndPalsAddon {
    void registerPets(PetsAndPalsApi.Registrar registrar);
}
