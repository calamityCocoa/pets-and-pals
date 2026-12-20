# Pet packs

*Since 0.53.0.*

A pet pack is a zip file in `.minecraft/pets/` that holds pet **models and textures**.
Pets&Pals reads the files ending in `.pet`, `.jar` and `.zip` there, at start-up or when you run `/petpacks reload`. Each pet it finds is added to the
Menagerie and to `/petspecies`, like any other pet.

## Pets from other mods

Many mob mods store their models as Bedrock/GeckoLib geometry (`assets/<mod>/geo/*.geo.json`)
next to their textures. Drop such a mod's `.jar` into `pets/`. Renaming it to `.pet` is optional and
works the same way. Pets&Pals picks up each model that has a texture with the same name. The
mod itself is never loaded, so it doesn't matter which Minecraft version it was made for.

Mods whose models are written in Java code (most vanilla-style mods) have no model data to read.
Install those mods normally in `mods/` and use `/petentity <mob>` or the Menagerie's "Any mob..."
slot instead.

## Baking a mob

On Minecraft 1.21.11 and newer, `/petpacks bake <mob>` (for example `/petpacks bake friendsandfoes:moobloom`) records how that mob looks, idles and walks, using its own mod on your own game, and saves it as `pets/baked-<mob>.pet`. The new pet appears in the Menagerie at once.

A baked file holds only a texture and numbers (the model's boxes and 16 poses each for idle and walking), so you can copy it to an older Minecraft version, or a game without that mod, and the pet still works. Mobs drawn with custom code instead of a normal model (and extra layers such as glowing eyes or armour) are left out.

## Making your own

Model your pet in [Blockbench](https://www.blockbench.net/) as a *Bedrock Entity* or *GeckoLib*
model, export the geometry (`.geo.json`) and the texture (`.png`), and zip them with a `pet.json`:

```json
{
  "name": "Desert Friends",
  "pets": [
    {
      "id": "fennec",
      "name": "Fennec Fox",
      "model": "fennec.geo.json",
      "texture": "fennec.png",
      "animation": "fennec.animation.json",
      "skins": { "snow": "fennec_snow.png" },
      "scale": 1.0,
      "habitat": "land"
    }
  ]
}
```

- `model` and `texture` are paths inside the zip. Both are required.
- `scale` can be from 0.1 to 4. `habitat` is `land`, `sky` or `sea` (the Menagerie tab).
- `animation` (optional) is a Bedrock/GeckoLib `.animation.json`. Pets&Pals plays an animation
  with `walk` in its name while the pet moves (`fly` or `swim` for sky and sea pets) and one with
  `idle` while it stands. Keyframes and simple Molang (`math.sin(query.anim_time * 90) * 5`) work.
- `skins` (optional) are extra textures you can pick with `/petskin` or in the Menagerie.
- Without an animation, bones named like `head`, `left_leg`, `arm`, `tail` and `wing` animate
  by themselves: legs and arms swing as the pet walks, the head turns, tails sway and wings flap.

In a mod's jar (no `pet.json`), `<model>.animation.json` is used as the animation and textures
named `<model>_<word>.png` become skins (Cobblemon's shiny textures, for example). Pets are read
only when you first use them, so even a jar with a thousand models loads instantly.

## Safety

Packs can come from anywhere, so Pets&Pals treats them as untrusted data:

- **No code is ever run.** Packs are opened with `java.util.zip`. No class loader is created,
  and `.class` files and everything else apart from `.json` and `.png` are never read.
- **Paths are checked.** Entry names with `..`, absolute paths, drive letters, backslashes or control
  characters are refused. Nothing in a pack is ever written to disk.
- **Sizes are capped before reading.** JSON is capped at 2 MB, a PNG file at 4 MB, and one pack
  at 32 MB in total. Each read stops at its cap, whatever size the zip claims, and entries that
  compress suspiciously well (zip bombs) are skipped.
- **Images are checked before decoding.** A PNG's header must say 1024×1024 or smaller.
- **Models are validated.** JSON nesting is limited to 32 levels, a model to 256 bones and
  2048 cubes, and every number must be finite and in range. Bone parent loops are broken.
- **Animations are arithmetic only.** Molang is read by a small parser that only knows numbers,
  `+ - * /`, comparisons and a few `math.*` functions. Expressions are capped at 512 characters and
  32 levels of nesting, and anything else (variables, queries) reads as 0.
- **Baked files are numbers only.** A baked model may have 256 parts, 12288 faces and 32 frames
  per animation, and every number is checked the same way.
- **Names are cleaned.** Formatting codes and control characters are removed, and names are
  limited to 48 characters.

When something is skipped, the reason is listed under `/petpacks` and in the log.
