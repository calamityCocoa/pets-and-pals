# Pets&Pals

**Pets&Pals** brings your own client-side companions into your game — pets with real presence that walk at your side, react to the world, and follow you anywhere. From squids to iron golems to even penguins, Pets&Pals offers nearly every mob from vanilla Minecraft, and more! And it works no matter whether you are on a multiplayer server or your own singleplayer world.

Pets&Pals comes with its own configuration screen **and** custom commands to easily toggle between pets, change whether the mod is enabled at all, and switch up the appearance of your pets with **skins** and **names**.

> **Pets&Pals is a fork of [Pets Mod](https://github.com/downloadableduck/petsmod) by downloadableduck and The Pets Team** — full credit to them for the original mod this project is built on (which itself grew out of [DuckMod](https://modrinth.com/mod/duck--mod)). This fork is a ground-up redesign: real pathfinding-driven movement and animation, minimap compatibility, a proper addon API, a new companion-catalog UI, multi-version support, and opt-in networked pet visibility.

## Features
- Almost EVERY vanilla Minecraft mob
- Three CUSTOM mobs tailored specifically for this mod, complete with custom ambient sounds
- Custom interactions
- Completely client-sided and will work on ANY server, such as Hypixel, Mineplex, or MCC Island
- Custom names
- Skins for mobs that have multiple variants such as frogs, villagers, or cows

## Customization
Make your pets your own with **skins** and **names**! You can access these in two ways: by using our configuration menu or using `/petskin` and `/petname`. Both of these will switch up your pet's appearance in real time and make it yours!

There is no need to do this multiple times - all of this information is stored in a config file located in `.minecraft/config` and will be read every time you enter a new world.

To switch between pets, simply run `/petspecies <pet>`.

> **TIP:** Pet names are stored for each individual pet - if you have both a blaze and a duck, you can name them each individually!

## Interactions
Simply shift and right click on a mob with an **empty hand** to pick it up, and shift and jump to drop it again!

## Redesign Roadmap
See `RESEARCH.md` for the Phase 0 research behind the redesign. The phases, in order:
1. Real movement & animation (PathNavigation-driven following — no more floating or teleporting pets)
2. Minimap compatibility (Xaero's radar icons; JourneyMap when testable)
3. Menagerie UI (a companion catalog, not a settings list)
4. Addon API + user-created pets + generic "any mod's entity as a pet" support
5. Opt-in networked pet visibility (friends can see your pets)
6. Multi-version ports (1.21.11+ and the 26.x line first; older majors back to 1.16.5 as stretch)
7. Publish on Modrinth

## Playing alongside other pet mods
Pets&Pals is built to share the stage with other pet mods, like [Mochi Pets](https://modrinth.com/mod/adorable-mochi-pets):
- **Real pets stay real.** Your tamed wolves, cats and other mods' pets keep doing their thing. When one of them comes close, your Pets&Pals pet turns to say hi with a few hearts. Prefer one companion at a time? `/petcompanions stepaside` has your Pets&Pals pet step out while a real pet of yours is nearby, and come back once it's gone.
- **Any mod's mob as a cosmetic pet.** `/petentity <mob id>` turns any mob from any mod into a Pets&Pals pet, drawn with that mod's own model, animations and textures.
- **Commands that never collide.** Every command also works under `/pals` (for example `/pals skin`, `/pals species`, `/pals tp`). If a server has its own `/pet` or `/petname`, run `/pals shortnames off` and rejoin, and the server's commands are yours again. Anything Pets&Pals doesn't understand after `/pet` is passed on to the server.
- **The original Pets Mod.** You can install both, but you'll have two pets. Pets&Pals notices, leaves `/pet`, `/petskin` and the rest to Pets Mod, and keeps its own commands under `/pals`.
- **Entity Culling.** Pets&Pals tells Entity Culling to leave its pets alone, so your pet doesn't vanish or freeze behind a wall.

## Branches and release channels

- `main` is stable. Every version bump on it publishes a full GitHub release (`v<version>`).
- `beta` is for testing the next release. Each version bump publishes a pre-release (`v<version>-beta`).
- `alpha` is the newest, roughest work. Each version bump publishes a pre-release (`v<version>-alpha`).

New work goes into `alpha`, moves to `beta` once it is solid, and is merged into `main` to ship. The old unmerged Shop line (0.40.1, formerly the `26.1` branch) is kept under the `archive/26.1-shop` name.

## Requirements
This mod requires [Fabric API](https://modrinth.com/mod/fabric-api), [Cloth Config API](https://modrinth.com/mod/cloth-config), [YACL](https://modrinth.com/mod/yacl) (YetAnotherConfigLib) and [Mod Menu](https://modrinth.com/mod/modmenu). It's a lot, I know, but hopefully you already have most of them installed!

## Privacy & Compliance
Pets&Pals is a purely client-side, cosmetic mod:
- **No data collection.** The mod has no telemetry, no analytics, no network calls of its own, and stores nothing but your local settings file. There is no personal data to process, so there is nothing to consent to under GDPR or similar privacy laws.
- **Minecraft EULA & Usage Guidelines.** The mod is free, gives no gameplay advantage (pets are visual companions with no combat, mining, or movement benefits to the player), sells nothing, and ships no Mojang assets - it only references the game's own resources at runtime, as mods are permitted to do.
- **Server rules.** Because pets exist only on your client and are invisible to servers and other players, they don't affect server gameplay. As with any client mod, individual servers set their own allowed-modifications policies - if a server has a strict mods list, check it before playing.

## FAQ
**Is this mod paid/are some features paid?**
No, and they never will be! This mod will forever remain free for everyone to use.

**How does this relate to the original Pets Mod?**
Pets&Pals started as a full redesign of Pets Mod (CC0-licensed) and is published as its own standalone mod, with credit to the original. Existing Pets Mod addons target the original mod's `pets-mod` id; a proper addon API now exists (see `ADDON API.md`), and the old hooks keep working while addons move over.

**How can I contribute?**
Play the mod! If you have an issue, please report it on GitHub — we look forward to making this mod the best - and clearest of bugs - that it can be!
