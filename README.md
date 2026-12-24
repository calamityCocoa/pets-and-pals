# Pets&Pals

[![Latest release](https://img.shields.io/github/v/release/calamityCocoa/pets-and-pals?label=release&color=2ea44f)](https://github.com/calamityCocoa/pets-and-pals/releases/latest)
[![Latest beta](https://img.shields.io/github/v/release/calamityCocoa/pets-and-pals?include_prereleases&filter=*-beta&label=beta&color=dbab09)](https://github.com/calamityCocoa/pets-and-pals/releases?q=beta&expanded=true)
[![Latest alpha](https://img.shields.io/github/v/release/calamityCocoa/pets-and-pals?include_prereleases&filter=*-alpha&label=alpha&color=e36209)](https://github.com/calamityCocoa/pets-and-pals/releases?q=alpha&expanded=true)

**Pets&Pals** brings your own client-side companions into your game — pets with real presence that walk at your side, react to the world, and follow you anywhere. Ten pets are ready to go (fox, cat, wolf, rabbit, panda, chicken, parrot, axolotl, bee and copper golem), any other mob in your game can be adopted as an experimental pet, and you can add your own with pet packs. And it works no matter whether you are on a multiplayer server or your own singleplayer world.

Pets&Pals comes with its own configuration screen **and** custom commands to easily toggle between pets, change whether the mod is enabled at all, and switch up the appearance of your pets with **skins** and **names**.

> **Pets&Pals is a fork of [Pets Mod](https://github.com/downloadableduck/petsmod) by downloadableduck and The Pets Team** — full credit to them for the original mod this project is built on (which itself grew out of [DuckMod](https://modrinth.com/mod/duck--mod)). This fork is a ground-up redesign: real pathfinding-driven movement and animation, minimap compatibility, a proper addon API, a new companion-catalog UI, multi-version support, and opt-in networked pet visibility.

![The Menagerie, Pets&Pals' companion catalog](docs/screenshots/menagerie.png)

## Download

Pick the channel you want, then download the jar whose name ends in your Minecraft version (for example `pets-and-pals-0.47.0+mc26.2.jar` for Minecraft 26.2) and drop it in your `mods` folder.

| Channel | What it is | Get it |
|---|---|---|
| **Release** (stable) | Built from the `main` branch. Tested and recommended for everyone. | [**Download the latest release**](https://github.com/calamityCocoa/pets-and-pals/releases/latest) |
| **Beta** | Built from the `beta` branch. The next release while it is being tested. Should be fine, may have small bugs. | [Latest beta](https://github.com/calamityCocoa/pets-and-pals/releases?q=beta&expanded=true) |
| **Alpha** | Built from the `alpha` branch. The newest work, straight from development. Expect bugs. | [Latest alpha](https://github.com/calamityCocoa/pets-and-pals/releases?q=alpha&expanded=true) |

Every version ever published is on the [releases page](https://github.com/calamityCocoa/pets-and-pals/releases). Beta and alpha builds are tagged `v<version>-beta` and `v<version>-alpha`, and full releases `v<version>`.

## Supported Minecraft versions

Pets&Pals runs on Fabric, and on NeoForge for Minecraft 26.1 to 26.4. Each Minecraft version and loader gets its own jar, built from the same code.

| Minecraft | Jar ends in | Java | Notes |
|---|---|---|---|
| 26.4 (26.4.1) | `+mc26.4.1.jar` | 25 | Full feature set |
| 26.3 | `+mc26.3.jar` | 25 | Full feature set |
| 26.2 | `+mc26.2.jar` | 25 | Full feature set |
| 26.1 (26.1.2) | `+mc26.1.2.jar` | 25 | Full feature set |
| 1.21.11 | `+mc1.21.11.jar` | 21 | Full feature set |
| 1.20.6 | `+mc1.20.6.jar` | 21 | Menagerie included; only mobs that exist in 1.20.6 |
| 1.19.4 | `+mc1.19.4.jar` | 17 | Menagerie included; only mobs that exist in 1.19.4 |
| 1.18.2 | `+mc1.18.2.jar` | 17 | Only mobs that exist in 1.18.2; settings use Cloth Config, so YACL isn't needed |
| 1.17.1 | `+mc1.17.1.jar` | 16 | Only mobs that exist in 1.17.1; settings use Cloth Config |
| 1.16.5 | `+mc1.16.5.jar` | 8 | Only mobs that exist in 1.16.5; settings use Cloth Config |

**NeoForge:** use the jar ending in `+mc<version>-neoforge.jar` (26.1.2, 26.2, 26.3 or 26.4.1). It needs [Cloth Config API](https://modrinth.com/mod/cloth-config) and [YACL](https://modrinth.com/mod/yacl) for NeoForge; Fabric API and Mod Menu aren't needed (NeoForge's own mod list has the Config button). Addons made for the Fabric version don't load on NeoForge yet.

Missing your version or loader? Open an issue and say which one.

## Screenshots

These come straight from the mod's automated in-game tests, which start a real Minecraft client on every supported version.

![Your pet at your side in a meadow](docs/screenshots/pet-in-world.png)

![The Menagerie's Locker tab, with saved looks](docs/screenshots/menagerie-locker.png)

**Locker**: hats, neckwear, dyes and your saved looks, each with your pet wearing it

| | |
|---|---|
| ![The Menagerie's Style tab](docs/screenshots/menagerie-style.png) | ![The Menagerie's Settings tab](docs/screenshots/menagerie-settings.png) |
| **Style**: name tag, skin, age and your pet's raft, previewed live on the stage | **Settings**: speed, volume, how it treats your real pets, and any mob as a pet |

Four of the built-in pets:

| | |
|---|---|
| ![A fox pet in a meadow](docs/screenshots/pet-fox.png) | ![A cat pet in a meadow](docs/screenshots/pet-cat.png) |
| **Fox** | **Cat** |
| ![A bee pet in a meadow](docs/screenshots/pet-bee.png) | ![A copper golem pet in a meadow](docs/screenshots/pet-copper-golem.png) |
| **Bee** | **Copper golem** |

## Features
- Ten polished pets, with more on the way
- Any other mob, from the game or your other mods, as an experimental pet ("Any mob..." in the Menagerie)
- Your own pets from pet packs
- Moods, body language, friendship and tricks
- Completely client-sided and will work on ANY server, such as Hypixel, Mineplex, or MCC Island
- Custom names
- Skins for mobs that have multiple variants, such as foxes and cats

## Pet packs
Put a `.pet`, `.jar` or `.zip` file with pet models in `.minecraft/pets/` and its pets join the Menagerie. That includes a GeckoLib/Bedrock mob mod's jar, whatever Minecraft version the mod was made for. Pets&Pals only reads models and textures from these files and never runs code from them. Run `/petpacks` to see what loaded. On 1.21.11 and newer, `/petpacks bake <mob>` saves any mob in your game, from any mod, as a `.pet` file that works on every version without that mod. See [PET PACKS.md](PET%20PACKS.md) to make your own in Blockbench.

## Customization
Make your pets your own with **skins** and **names**! You can access these in two ways: by using our configuration menu or using `/petskin` and `/petname`. Both of these will switch up your pet's appearance in real time and make it yours!

There is no need to do this multiple times - all of this information is stored in a config file located in `.minecraft/config` and will be read every time you enter a new world.

To switch between pets, simply run `/petspecies <pet>`.

> **TIP:** Pet names are stored for each individual pet - if you have both a blaze and a duck, you can name them each individually!

## Interactions
- **Right-click** your pet to pet it, whatever you're holding.
- **Right-click with its favourite food** to give it a nibble (your food isn't used up). Foxes love sweet berries, cats love fish, bees love flowers and copper golems like honeycomb.
- **Crouch and right-click** to open the pet menu: tricks, Come here and the Menagerie.

## Friendship and tricks
Every pet has its own bond with you that grows as you pet it, say hi and spend time together: New friend, Pal, Buddy, Best friend, Soulmate. Each level has a trick (Hop, Sit, Spin, Dance, Flip). Ask for one from the Menagerie's **Bond** tab, or with the **Pet Trick** key (unbound by default, set it in Controls).

Each level also earns outfits: hats, scarves, bandanas and more, in any of the 16 dyes. Try them on in the Menagerie's **Locker** tab. The winter hat is free for everyone in December.

## The locker
Dressed your pet just right? Save it as a look in the **Locker** tab: its kind, skin, age, outfit and raft in one card. Click a card to wear that look, star the ones you like best, and bind **Next Pet Look** in Controls to go through your favourites without opening a menu. Your player skin isn't touched, so it works next to skin mods such as SkinShuffle and Essential.

## Personality
With **Lively moods** on (Menagerie > Settings, on by default) your pet behaves like a little companion: it potters around you when you stand still and naps when you stay put for a while or go to bed, looks back when you look at it, says hi back when you crouch three times, cheers when you level up, find treasure or finish a fight with monsters, dances when you put a disc in a jukebox, droops when you are nearly dead, shakes off water, sticks close in the rain, and trots over to sniff items you drop. It's all cosmetic and only on your screen.

## Redesign Roadmap
See `RESEARCH.md` for the Phase 0 research behind the redesign. The phases, in order:
1. Real movement & animation (PathNavigation-driven following — no more floating or teleporting pets)
2. Minimap compatibility (Xaero's radar icons; JourneyMap when testable)
3. Menagerie UI (a companion catalog, not a settings list)
4. Addon API + user-created pets + generic "any mod's entity as a pet" support
5. Opt-in networked pet visibility (friends can see your pets)
6. Multi-version ports (done: 1.16.5 through 26.4)
7. Lovable companions, the gaps left against the best game sidekicks, in order:
   1. Outfits: hats and neckwear, earned through friendship (done for the ten ready pets; pet packs and "any mob" pets still to come)
   2. More polished pets, a few at a time, each with its own idle animation and secret (the ten ready pets have theirs; more pets to come)
   3. Body language for "any mob" pets too (done)
   4. A one-minute first-time welcome: choose, name and meet your first pet
   5. Emote wheel: hold a key to pick a trick without opening a menu
   6. Fewer required mods (settings without YACL)
   7. Share my pet online, tested between two real players, with tricks and reactions shown to friends
8. Publish on Modrinth

## Playing alongside other pet mods
Pets&Pals is built to share the stage with other pet mods, like [Mochi Pets](https://modrinth.com/mod/adorable-mochi-pets):
- **Real pets stay real.** Your tamed wolves, cats and other mods' pets keep doing their thing. When one of them comes close, your Pets&Pals pet turns to say hi with a few hearts. Prefer one companion at a time? `/petcompanions stepaside` has your Pets&Pals pet step out while a real pet of yours is nearby, and come back once it's gone.
- **Any mod's mob as a cosmetic pet.** `/petentity <mob id>` turns any mob from any mod into a Pets&Pals pet, drawn with that mod's own model, animations and textures.
- **Commands that never collide.** Every command also works under `/pals` (for example `/pals skin`, `/pals species`, `/pals tp`). If a server has its own `/pet` or `/petname`, run `/pals shortnames off` and rejoin, and the server's commands are yours again. Anything Pets&Pals doesn't understand after `/pet` is passed on to the server.
- **The original Pets Mod.** You can install both, but you'll have two pets. Pets&Pals notices, leaves `/pet`, `/petskin` and the rest to Pets Mod, and keeps its own commands under `/pals`.
- **Dreams Menu.** With [Dreams Menu](https://modrinth.com/mod/dreams-menu) installed (Minecraft 1.21.11 and newer), your pet joins you, the wolf and the fox on its title screen, in the skin and outfit you picked. Click it to pet it, or turn it off with Title pet in the Menagerie's Settings tab. Dreams Menu is MrDmCreeepeR's own mod; Pets&Pals contains no part of it.
- **Entity Culling.** Pets&Pals tells Entity Culling to leave its pets alone, so your pet doesn't vanish or freeze behind a wall.

## Branches and release channels

- `main` is stable. Every version bump on it publishes a full GitHub release (`v<version>`).
- `beta` is for testing the next release. Each version bump publishes a pre-release (`v<version>-beta`).
- `alpha` is the newest, roughest work. Each version bump publishes a pre-release (`v<version>-alpha`).

New work goes into `alpha`, moves to `beta` once it is solid, and is merged into `main` to ship. The old unmerged Shop line (0.40.1, formerly the `26.1` branch) is kept as the tag `archive/26.1-shop`.

## Requirements
This mod requires [Fabric API](https://modrinth.com/mod/fabric-api), [Cloth Config API](https://modrinth.com/mod/cloth-config), [YACL](https://modrinth.com/mod/yacl) (YetAnotherConfigLib) and [Mod Menu](https://modrinth.com/mod/modmenu). It's a lot, I know, but hopefully you already have most of them installed! (On Minecraft 1.18.2 and older, YACL isn't needed. On NeoForge you only need Cloth Config and YACL.)

## Privacy & Compliance
Pets&Pals is a purely client-side, cosmetic mod:
- **No data collection.** The mod has no telemetry or analytics, and stores nothing but your local settings file and your `pets` folder. Pet packs are read from your own `pets` folder, as data only. The one network feature, **Share my pet online**, is off until you turn it on. When it's on, the Pets&Pals relay gets your Minecraft name and UUID (checked with Mojang), a hash of the server address (never the address), your pet's species, look and name, and any pet-pack file under 1 MB that your pet uses. Pets are forgotten when you leave, shared files are deleted after 30 days, and nothing is logged. See `relay/README.md`.
- **Minecraft EULA & Usage Guidelines.** The mod is free, gives no gameplay advantage (pets are visual companions with no combat, mining, or movement benefits to the player), sells nothing, and ships no Mojang assets - it only references the game's own resources at runtime, as mods are permitted to do.
- **Server rules.** Because pets exist only on your client and are invisible to servers (and to other players, unless you both turn on Share my pet online), they don't affect server gameplay. As with any client mod, individual servers set their own allowed-modifications policies - if a server has a strict mods list, check it before playing.

## FAQ
**Is this mod paid/are some features paid?**
No, and they never will be! This mod will forever remain free for everyone to use.

**How does this relate to the original Pets Mod?**
Pets&Pals started as a full redesign of Pets Mod (CC0-licensed) and is published as its own standalone mod, with credit to the original. Existing Pets Mod addons target the original mod's `pets-mod` id; a proper addon API now exists (see `ADDON API.md`), and the old hooks keep working while addons move over.

**How can I contribute?**
Play the mod! If you have an issue, please report it on GitHub — we look forward to making this mod the best - and clearest of bugs - that it can be!

## License
Pets&Pals is © 2026 calamityCocoa. You may play it, put it in modpacks and make videos with it; see [LICENSE](LICENSE) for the full terms. Code and assets inherited from the original [Pets Mod](https://github.com/downloadableduck/petsmod) by downloadableduck and The Pets Team stay under CC0 1.0 (public domain), with full credit and thanks to them.
