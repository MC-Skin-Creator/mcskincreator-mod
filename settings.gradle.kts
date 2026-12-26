pluginManagement {
    repositories {
        mavenCentral()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
        maven("https://maven.neoforged.net/releases") { name = "NeoForged" }
        maven("https://maven.quiltmc.org/repository/release/") { name = "Quilt" }
        maven("https://maven.minecraftforge.net/") { name = "MinecraftForge" }
        // Last: asked for a plugin it does not have, it sends to Maven Central, whose "429 Too
        // Many Requests" stops Gradle before the repository that has it.
        gradlePluginPortal()
    }

    // The NeoForge targets' build plugin, pinned here because their buildscript is
    // applied per node and cannot carry a version of its own.
    plugins {
        id("net.neoforged.moddev") version "2.0.148"

        // The Forge targets' build plugins, pinned for the same reason: ForgeGradle 7,
        // Forge's own Jar-in-Jar, which ForgeGradle leaves to a separate plugin, and
        // Renamer, which turns the 1.20.1 jar back to the obfuscated names that Forge
        // runs that version under.
        id("net.minecraftforge.gradle") version "7.0.40"
        id("net.minecraftforge.jarjar") version "0.2.3"
        id("net.minecraftforge.renamer") version "1.1.7"
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.9.8"

    // Picks the Loom variant matching each Minecraft version. Loom 1.18+ targets the
    // 26.x game versions and refuses to run below a Java 25 JVM, so one plugin version
    // cannot serve both targets on its own.
    id("dev.kikugie.loom-back-compat") version "0.4.2"

    // Lets Gradle download the JDK a target needs instead of failing on a missing one.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        // Fabric targets: named after the game version alone, as they always were.
        versions("1.20.1", "1.20.2", "1.20.4", "1.20.6", "1.21.1", "1.21.3", "1.21.4", "1.21.5",
                "1.21.8", "1.21.10", "1.21.11")
        version("26.1.x", "26.1.2")
        version("26.2.x", "26.2")
        version("26.3.x", "26.3")
        version("26.4.x", "26.4.1")

        // NeoForge targets: the same game versions, the same sources, another build
        // script. The -neoforge suffix is what stonecutter.gradle.kts reads the loader
        // from.
        val loaderNodes = listOf(
            "1.20.1" to "1.20.1",
            "1.20.2" to "1.20.2",
            "1.20.4" to "1.20.4",
            "1.20.6" to "1.20.6",
            "1.21.1" to "1.21.1",
            "1.21.3" to "1.21.3",
            "1.21.4" to "1.21.4",
            "1.21.5" to "1.21.5",
            "1.21.8" to "1.21.8",
            "1.21.10" to "1.21.10",
            "1.21.11" to "1.21.11",
            "26.1.x" to "26.1.2",
            "26.2.x" to "26.2",
            "26.3.x" to "26.3",
            "26.4.x" to "26.4.1",
        )
        // From 1.20.6 only. 1.20.1's NeoForge is Forge 47 under another name, and the
        // Forge node below is what its players run. 1.20.2 and 1.20.4 had a NeoForge of
        // their own, but with the older metadata format, before the one this build
        // writes; their players have Fabric, Quilt and Forge.
        val noNeoForge = setOf("1.20.1", "1.20.2", "1.20.4")
        for ((name, minecraft) in loaderNodes.filter { it.first !in noNeoForge }) {
            version("$name-neoforge", minecraft).buildscript("build.neoforge.gradle.kts")
        }

        // Quilt targets: the same game versions again, built by Quilt Loom. The
        // -quilt suffix is read the same way as -neoforge.
        for ((name, minecraft) in loaderNodes) {
            version("$name-quilt", minecraft).buildscript("build.quilt.gradle.kts")
        }

        // Forge targets: the same again, built by ForgeGradle. The -forge suffix is
        // read the same way; "-neoforge" does not end in "-forge", so the two never
        // answer to each other's name.
        for ((name, minecraft) in loaderNodes) {
            version("$name-forge", minecraft).buildscript("build.forge.gradle.kts")
        }

        vcsVersion = "1.21.11"
    }
}

rootProject.name = "mcskincreator-mod"
