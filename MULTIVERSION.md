# Building for several Minecraft versions

Pets&Pals uses [Stonecutter](https://stonecutter.kikugie.dev/) so one source tree builds for
every supported Minecraft version.

| Version | Status |
|---|---|
| 26.4.1 (also 26.4) | builds |
| 26.3 | builds |
| 26.2 | builds (the version the source is written against) |
| 26.1.2 (26.1.x) | builds; the sulfur cube pet shows as a small slime |
| 1.16.5 | builds and starts on CI; Java 8 class files via Jabel (`java_version=8`, JDK 17 compiler), Java 9+ collection calls renamed to Java8Compat; compat/legacy116 shims EntityRendererProvider/NoopRenderer; log4j instead of slf4j |
| 1.17.1 | builds and starts on CI; one merged jar (Loom can't split client sources before 1.18: Stonecutter's generated client sources compile into main); old mod ids `fabric` and `cloth-config2` |
| 1.18.2 | builds and starts on CI; adapters for Button.builder/Tooltip (gui/legacy118) and client commands v1 (compat/legacy118); Cloth screen instead of YACL |
| 1.19.4 | builds and starts on CI; same legacy pet drawing as 1.20.6; menus draw through gui/legacy/LegacyGraphics (no GuiGraphics before 1.20) |
| 1.20.6 | builds and starts on CI; pets are drawn as their vanilla mob (rendering/legacy), newer mobs use an older stand-in |
| 1.21.11 | builds; sulfur cube shows as a small slime, golden dandelion as a dandelion |

## Layout
- `settings.gradle.kts` lists the versions; `stonecutter.gradle.kts` holds the active one.
- `versions/<mc>/gradle.properties` has that version's dependency versions.
- `build.gradle` is shared. It applies the remapping Loom on obfuscated versions (before 26.1).

## Building
- One version: `./gradlew :26.4.1:build` (jar in `versions/26.4.1/build/libs/`).
- CI builds each version as its own job; a `v*` tag releases one jar per version.

## Version-specific code
Mark it with Stonecutter comments. The active version (26.2) is the one left uncommented:

```java
//? if >=26.3 {
/*poseStack.rotate(rotation);
*///?} else {
poseStack.mulPose(rotation);
//?}
```

Classes and methods that 26.1 renamed (GuiGraphicsExtractor, the Adult*Model split, Fabric's
ModelLayerRegistry/ClientCommands/KeyMappingHelper, ...) are rewritten to their old names for
versions before 26.1 by Stonecutter regex replacements at the top of `build.gradle`; add new
renames there.

Prefer putting differences in the shim classes rather than at every call site:
`ClientCompat` (screens, rendering, commands, GUI), `SoundCompat` (mob sounds) and `PetMath`.

To edit code as another version in your IDE, run the Gradle task
`Set active project to <version>`, then switch back to 26.2 before committing.
