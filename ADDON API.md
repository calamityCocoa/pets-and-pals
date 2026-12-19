# Pets&Pals Addon API

*Since 0.35.0. This is Phase 4, part 1 of the redesign roadmap.*

Addons used to add pets by mixing into `Central` and `PetsConfigScreen`, mostly into
compiler-generated lambda names that change whenever those files are edited. The API
replaces that with a registry: you describe a species once and Pets&Pals handles the
commands, names, skins and summoning.

## 1. Register your entity type and renderer as usual

Your pet is still a normal entity class that extends `AbstractPet` (or one of the
built-in pets, like `ClientFox`), with its own `EntityType` and renderer. Register those
in your own mod's entrypoints, exactly as Pets&Pals does in `PetsInitializer` and
`PetsClientInitializer`.

## 2. Describe the species

```java
public class MyPets implements PetsAndPalsAddon {
    @Override
    public void registerPets(PetsAndPalsApi.Registrar registrar) {
        registrar.register(PetSpecies.builder("myaddon:fennec_fox")
                .factory(level -> new FennecFox(MyAddon.FENNEC_FOX, level))
                .displayName(Component.literal("Fennec Fox"))
                .skins("desert", "snow")
                .habitat(PetSpecies.Habitat.LAND)
                .defaultName("Sandy")
                .build());
    }
}
```

- The id must be `namespace:path` in lowercase. Use your own mod id as the namespace;
  `pets-and-pals:` is reserved.
- Only `factory` is required. Pets&Pals calls it each time the pet is summoned, then
  positions, names and tames the result itself.

## 3. Point the entrypoint at it

In your `fabric.mod.json`:

```json
"entrypoints": {
  "pets-and-pals": ["com.example.myaddon.MyPets"]
},
"depends": {
  "pets-and-pals": ">=0.35.0"
}
```

## What you get

- `/petspecies fennec fox` (or the full id, `/petspecies myaddon:fennec_fox`) switches to it,
  with tab completion.
- `/petskin` suggests and accepts your skins. Read the player's pick in your renderer with
  `PetsAndPalsApi.selectedSkin(species)`.
- `/petname` works, and the name is saved per species under its id in
  `config/pets-and-pals.json` (`addonPetNames` / `addonPetSkins`).
- If your factory throws, Pets&Pals logs it once and carries on without crashing the game.
- Your pet shows up in the Menagerie catalog (since 0.36.0), sorted in with the built-in
  pets, with a live preview, Summon, Name Tag and Skin buttons. The line under its name is
  your mod's name. `habitat` decides which Land / Sky / Sea tab it's listed under. The
  preview calls your factory once more to get a pet that isn't spawned, so keep the
  factory free of side effects.

## Any mod's mob, no addon needed

Players can turn any living mob into a pet with `/petentity <mob id>`, for example
`/petentity friendsandfoes:moobloom`. Pets&Pals spawns an invisible stand-in that does the
walking, and a client-only copy of the real mob that follows it, drawn by the mob's own
renderer. Resource packs that restyle that mob (EMF/ETF, freshly-modded) restyle the pet
too. Picked mobs are saved in `entityPets` in the config and listed in the Menagerie.

For now these pets always walk (no flying or swimming AI) and make no sounds. A mob that
can't be built on the client just stays invisible. If you want more control (skins, sounds,
your own AI), register a `PetSpecies` with the same id: addons win over `/petentity`.

## Not yet

- User-created pets (no Java needed) are the last part of Phase 4.
- The old mixin entry points (`Central.summonPet`, `despawnPet`, `refreshPetNames`) still
  exist unchanged, so existing addon jars keep working while they move over.
