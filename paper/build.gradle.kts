import org.gradle.api.tasks.testing.logging.TestExceptionFormat

// The server half of the mod, for Paper: ./gradlew -p paper build
//
// One jar for every version from 1.20.1 on: it is built against the oldest API and uses
// nothing of the game itself. What it shares with the mod - the message, the check of a
// signed skin, the limits - is compiled from the mod's own sources, not copied.
plugins {
    java
}

fun fromMod(key: String): String = rootDir.resolve("../stonecutter.properties.toml").readLines()
    .first { it.startsWith("$key = ") }.substringAfter('"').substringBefore('"')

// mcskincreator-0.6.0+paper.jar
version = "${fromMod("mod.version")}+paper"
base.archivesName = "mcskincreator"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

sourceSets.main {
    java {
        srcDir("../src/main/java")
        include("fr/clixmods/mcsc/mod/server/SkinRefreshPlugin.java")
        include("fr/clixmods/mcsc/mod/server/SessionServer.java")
        include("fr/clixmods/mcsc/mod/server/SkinRequest.java")
        include("fr/clixmods/mcsc/mod/server/SignedSkin.java")
        include("fr/clixmods/mcsc/mod/server/LookupPlan.java")
        include("fr/clixmods/mcsc/mod/skin/SkinModel.java")
    }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.20.1-R0.1-SNAPSHOT")

    testImplementation("io.papermc.paper:paper-api:1.20.1-R0.1-SNAPSHOT")
    testImplementation(platform("org.junit:junit-bom:${fromMod("deps.junit")}"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    // Paper 1.20.1 runs on Java 17.
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

tasks {
    compileJava {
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
        val version = fromMod("mod.version")
        inputs.property("version", version)
        filesMatching("plugin.yml") { expand("version" to version) }
    }

    jar {
        from("../LICENSE") { rename { "${it}_mcskincreator" } }
    }
}
