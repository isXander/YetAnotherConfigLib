pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.neoforged.net/releases/")
        maven("https://maven.kikugie.dev/releases")
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.9.8"
}

stonecutter {
    kotlinController = true
    centralScript = "build.gradle.kts"

    create(rootProject) {
        fun mc(mcVersion: String, name: String = mcVersion, loaders: Iterable<String>) {
            for (loader in loaders) {
                version("$name-$loader", mcVersion)
            }
        }

        mc("26.1", loaders = listOf("fabric", "neoforge"))
        mc("26.2", loaders = listOf("fabric", "neoforge"))
        mc("26.3", loaders = listOf("fabric", "neoforge"))
        mc("26.4", loaders = listOf("fabric"))

        vcsVersion = "26.4-fabric"
    }
}
rootProject.name = "YetAnotherConfigLib"
