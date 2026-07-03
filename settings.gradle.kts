plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "CommandGuard"

include(
    "api", "common", "spigot", "velocity"
)