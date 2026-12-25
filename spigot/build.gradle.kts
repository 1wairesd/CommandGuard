plugins {
    `java-library`
    id("com.gradleup.shadow")
    id("com.modrinth.minotaur")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

dependencies {
    implementation(project(":common"))
    compileOnly(project(":api"))

    compileOnly("org.spigotmc:spigot-api:1.21.4-R0.1-SNAPSHOT")
    compileOnly("net.dmulloy2:ProtocolLib:5.4.0")
    compileOnly("com.viaversion:viaversion-api:4.3.1")

    compileOnly("org.jetbrains:annotations:24.0.0")

    implementation("org.bstats:bstats-bukkit:3.2.1")
}

tasks {
    processResources {
        // expand() inside filesMatching is not tracked as a task input, so declare it explicitly;
        // otherwise plugin.yml keeps the previous version when only gradle.properties changes.
        inputs.property("version", project.version)
        filesMatching("plugin.yml") {
            expand("version" to project.version)
        }
    }

    shadowJar {
        archiveClassifier.set("")
        archiveBaseName.set("${rootProject.name}-Spigot")

        relocate("org.simpleyaml", "com.wairovel.commandguard.libs.simpleyaml")
        relocate("org.yaml.snakeyaml", "com.wairovel.commandguard.libs.snakeyaml")
        relocate("org.bstats", "com.wairovel.commandguard.libs.bstats")

        exclude("org/jetbrains/**")
        exclude("org/intellij/**")
    }

    build {
        dependsOn(shadowJar)
    }

    jar {
        enabled = false
    }

    compileJava {
        options.encoding = "UTF-8"
    }
}

// Modrinth publish config — run with: ./gradlew :spigot:modrinth
// Requires MODRINTH_TOKEN env var; pass -Pprerelease=true for beta versions.
modrinth {
    token.set(providers.environmentVariable("MODRINTH_TOKEN").orElse(""))
    projectId.set("commandguard")
    versionNumber.set(project.version.toString())
    versionType.set(
        if (project.findProperty("prerelease") == "true") "beta" else "release"
    )
    uploadFile.set(tasks.shadowJar)
    @Suppress("UNCHECKED_CAST")
    gameVersions.addAll(rootProject.extra["modrinthGameVersions"] as List<String>)
    loaders.addAll("paper", "spigot", "purpur")
    changelog.set(
        providers.environmentVariable("MODRINTH_CHANGELOG")
            .orElse("https://github.com/1wairesd/CommandGuard/releases")
    )
}
