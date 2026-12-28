// The Paper plugin is a build of its own: it has one jar for every game version, where the
// mod's nodes are one per version and loader, and none of their plugins has anything to do here.
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "mcskincreator-paper"
