pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        // Google's official Maven Central mirror: Maven Central itself rate-limits (HTTP 429) GitHub's runners
        maven("https://maven-central.storage-download.googleapis.com/maven2/") { name = "MavenCentralMirror" }
        gradlePluginPortal()
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.1"
}

// One codebase, one subproject per Minecraft version (versions/<mc>/).
// Version-specific code is marked with //? comments, see MULTIVERSION.md.
stonecutter {
    centralScript = "build.gradle"
    create(rootProject) {
        versions("1.16.5", "1.17.1", "1.18.2", "1.19.4", "1.20.6", "1.21.11", "26.1.2", "26.2", "26.3", "26.4.1")
        // NeoForge builds of the same source: <mc>-neoforge projects with their own build script
        // (`//? if neoforge` / `//? if fabric` in the code, see MULTIVERSION.md)
        for (mc in listOf("26.1.2", "26.2", "26.3", "26.4.1")) version("$mc-neoforge", mc).buildscript = "build.neoforge.gradle"
        vcsVersion = "26.2"
    }
}

rootProject.name = "pets-and-pals"
