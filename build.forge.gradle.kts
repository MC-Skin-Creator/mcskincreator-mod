import org.gradle.api.tasks.testing.logging.TestExceptionFormat

// The Forge targets' build script: the same sources as build.gradle.kts, built by
// ForgeGradle 7 instead of Loom. What does not depend on the loader - the Java level,
// the engine repository, the tests, the jar name - is kept word for word the same as
// there, so a change to one of those belongs in all three files.
plugins {
    id("net.minecraftforge.gradle")
    // ForgeGradle 7 leaves Jar-in-Jar to Forge's separate plugin.
    id("net.minecraftforge.jarjar")
    // And reobfuscation to another: see `obfuscatedRuntime` below.
    id("net.minecraftforge.renamer")
}

// The loader is in the file name and not in the version, like on NeoForge: the Fabric
// release globs match "+mc<version>.jar", and a Forge jar must not answer to them.
// mcskincreator-0.1.0+mc1.21.11-forge.jar
version = "${property("mod.version")}+mc${sc.current.version}-forge"
base.archivesName = property("mod.id") as String

// Mojang's requirement per game version, not a preference of ours.
val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    else -> JavaVersion.VERSION_17
}

// The mixins that pose the character for the in-world view, written into the mixin
// config. From 1.21.2 one on the render state the renderer fills in - AvatarRenderer's
// from 1.21.9, PlayerRenderer's before - another on the model, for the two poses whose arms
// no render state describes, and up to 1.21.5 an accessor for the player renderers, which
// the editor's figure is drawn with there. Before 1.21.2 there are no
// render states, and two take their place: the renderer turns and lays the body down,
// the model bends the limbs.
val poseMixins: String = when {
    sc.current.parsed >= "1.21.6" -> listOf("AvatarRendererMixin", "HumanoidModelMixin")
    sc.current.parsed >= "1.21.2" -> listOf("AvatarRendererMixin", "HumanoidModelMixin", "EntityRenderDispatcherAccessor")
    else -> listOf("PlayerRendererMixin", "PlayerModelMixin")
}.joinToString(", ") { "\"$it\"" }

// Forge ships Sponge's Mixin 0.8.7, whose compatibility levels stop at JAVA_21: it has
// no JAVA_25 to read. Java 25 mixin classes only make it log a warning - the game's own
// classes are Java 25 on 26.x - so the level is capped, not the bytecode. Forge before 52
// (1.21) ships Mixin 0.8.5, which stops at JAVA_18 and refuses a config that asks for more.
val mixinJava: String = minOf(requiredJava.majorVersion.toInt(), if (sc.current.parsed < "1.21") 17 else 21).toString()

minecraft {
    // 1.21.x still ships obfuscated; 26.x is unobfuscated and takes no mappings at all.
    // Forge runs the game under Mojang's names on both, which are the names the sources
    // are written in, so the jar needs no remapping.
    if (sc.current.parsed < "26.1") {
        mappings("official", sc.current.version)
    }

    runs {
        register("client") {
            workingDir.set(rootProject.layout.projectDirectory.dir("run"))
            // The jar names the mixin config in its manifest, which the development game
            // has none of: without this it starts, with none of the mod's mixins.
            args("--mixin.config", "mcskincreator.mixins.json")
        }
    }
}

repositories {
    // Where ForgeGradle puts the game and Forge once it has set them up, and where
    // their libraries come from.
    minecraft.mavenizer(this)
    maven(fg.forgeMaven)
    maven(fg.minecraftLibsMaven)
    mavenCentral()

    // See build.gradle.kts: the texture engine lives on GitHub Packages. Declared as an Ivy
    // repository with Maven's layout, and not as a Maven one: ForgeGradle hands every Maven
    // repository to its Mavenizer, without the credentials nor the filter below. That one asks
    // GitHub for Forge's own libraries, is refused, and keeps an empty file in place of each,
    // on which the set-up then fails. A cache of Minecraft already set up hides it.
    ivy("https://maven.pkg.github.com/MC-Skin-Creator/mcskincreator-engine") {
        name = "mcscEngine"
        patternLayout {
            artifact("[organisation]/[module]/[revision]/[artifact]-[revision](-[classifier]).[ext]")
            setM2compatible(true)
        }
        metadataSources { artifact() }
        credentials {
            username = providers.gradleProperty("gpr.user")
                    .orElse(providers.environmentVariable("GITHUB_ACTOR")).orNull
            password = providers.gradleProperty("gpr.token")
                    .orElse(providers.environmentVariable("GITHUB_TOKEN")).orNull
        }
        content { includeGroup("fr.clixmods.mcsc") }
    }
}

// The jar that ships is the one with the engine inside: jarJar takes the plain jar's
// name, and the plain jar steps aside as "-slim".
jarJar.register {
    archiveClassifier = null
}

// Forge runs the game under Mojang's names from 1.20.6 on, and under its own obfuscated
// SRG names before. The sources are written in Mojang's names on every target, so on an
// older Forge the jar is renamed to SRG before it ships, and the mixins carry a refmap
// that tells Mixin the SRG name of every method they name - which nothing else needs,
// since Loom rewrites those annotations itself and NeoForge and the newer Forge run
// under the names the annotations already use.
val obfuscatedRuntime = sc.current.parsed < "1.20.5"
// Written into the mixin config on those targets only, for the same reason.
val refmap = "mcskincreator.refmap.json"
// The task whose jar is the one that ships: jarJar's, renamed where Forge needs it.
val shippedJar: String = if (obfuscatedRuntime) "renameJarJar" else "jarJar"
// Forge reads a mod's resources - its translations among them - only if the jar carries a
// pack.mcmeta. Without one it logs "Missing metadata in pack" and stops on a warning screen
// before the title screen, the mod's strings show as their keys, and from Forge 56 (1.21.6)
// no client event ever reaches it. So every Forge table of the TOML names its game's
// resource pack format, and a table without one fails the build.
val packFormat: String = property("mod.pack_format").toString()

dependencies {
    // The game and Forge together. implementation also puts them on the test
    // classpath, where the tests read Component and PlayerModelType, like on the other
    // loaders.
    implementation(minecraft.dependency("net.minecraftforge:forge:${sc.current.version}-${property("deps.forge")}"))

    // The texture engine, inside the mod jar through Forge's Jar-in-Jar, for the same
    // reason as include() on Fabric: without it the mod compiles and then dies in game
    // on a NoClassDefFoundError.
    val engine = "fr.clixmods.mcsc:mcsc-engine:${property("deps.mcsc_engine")}"
    implementation(engine)
    "jarJar"(engine)

    testImplementation(platform("org.junit:junit-bom:${property("deps.junit")}"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// After the dependencies: the SRG mappings are the Minecraft dependency's, and asking
// for them before it is declared fails the whole configuration.
if (obfuscatedRuntime) {
    renamer.mappings(minecraft.dependency.toSrg)
    val mixin = renamer.enableMixinRefmaps {
        refMap.set(refmap)
        config("mcskincreator.mixins.json")
    }
    // jarJar copies the plain jar, which Renamer has given the refmap; the copy is then
    // renamed, the mixins' own extra names included.
    renamer.classes(tasks.named<Jar>("jarJar")) {
        mappings(mixin.generatedMappings)
        output.set(layout.buildDirectory.file("libs/srg/${base.archivesName.get()}-$version.jar"))
    }
    dependencies {
        annotationProcessor("org.spongepowered:mixin:0.8.7:processor")
    }
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava

    toolchain {
        languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion)
    }
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }

    test {
        useJUnitPlatform()

        testLogging {
            events("failed")
            exceptionFormat = TestExceptionFormat.FULL
        }
    }

    processResources {
        fun MutableMap<String, String>.register(key: String, property: String) {
            val value: String = sc.properties[property]
            inputs.property(key, value)
            set(key, value)
        }

        val props = buildMap {
            register("id", "mod.id")
            register("name", "mod.name")
            register("version", "mod.version")
            register("minecraft", "mod.mc_compat")
            register("forge", "deps.forge_compat")
            put("java", mixinJava)
            put("poseMixins", poseMixins)
            put("refmap", if (obfuscatedRuntime) "\"refmap\": \"$refmap\"," else "")
        }

        inputs.property("java", mixinJava)
        inputs.property("poseMixins", poseMixins)
        inputs.property("obfuscatedRuntime", obfuscatedRuntime)
        filesMatching(listOf("META-INF/mods.toml", "mcskincreator.mixins.json")) { expand(props) }
        // The other loaders' metadata has nothing to say to Forge, and Quilt's mixin
        // config stands in for an event Forge already has.
        exclude("fabric.mod.json", "META-INF/neoforge.mods.toml", "quilt.mod.json",
                "mcskincreator.quilt.mixins.json")

        val description: String = sc.properties["mod.name"]
        inputs.property("packFormat", packFormat)
        val output = destinationDir
        doLast {
            // From format 65 (1.21.9) the game reads the range of formats a pack supports,
            // and a pack_format alone is refused.
            val format = packFormat.toInt()
            // A server reads the same file as a data pack's, and wants the older fields as well
            // up to format 81 - which a client refuses in a file that starts after 64. So
            // between the two (1.21.9 to 1.21.11) the range starts at 64, with both.
            val range = when {
                format in 65..81 -> "\"min_format\": 64, \"max_format\": $format, " +
                        "\"pack_format\": 64, \"supported_formats\": [64, $format]"
                format > 81 -> "\"min_format\": $format, \"max_format\": $format"
                else -> "\"pack_format\": $format"
            }
            output.resolve("pack.mcmeta").writeText(
                "{\"pack\": {\"description\": \"$description\", $range}}\n")
        }
    }

    jar {
        archiveClassifier = "slim"
    }

    withType<Jar>().configureEach {
        // Forge reads mixin configs from the manifest rather than from mods.toml. Set
        // on the jarJar task as well as the plain jar, so the jar that ships has it
        // whether or not jarJar copies the plain jar's manifest.
        manifest.attributes("MixinConfigs" to "mcskincreator.mixins.json")
    }

    // Not the jarJar task: it already carries everything the plain jar does, and a
    // second LICENSE would be a duplicate entry.
    withType<Jar>().matching { it.name != "jarJar" }.configureEach {
        val id = project.property("mod.id")
        inputs.property("mod_id", id)
        from(rootProject.file("LICENSE")) { rename { "${it}_$id" } }
    }

    named("assemble") { dependsOn(shippedJar) }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds the mod jar and copies it to build/libs/{mod version}/"

        inputs.property("version", project.property("mod.version"))
        // The jarJar task's output, engine included - never the -slim jar - and renamed
        // to SRG where Forge runs under those names.
        from(named(shippedJar))
        into(rootProject.layout.buildDirectory.file("libs/${project.property("mod.version")}"))
    }
}
