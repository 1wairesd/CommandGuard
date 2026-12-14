plugins {
    `java-library`
    id("com.gradleup.shadow")
    id("com.modrinth.minotaur")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

dependencies {
    implementation(project(":common"))
    compileOnly(project(":api"))

    compileOnly("com.velocitypowered:velocity-api:3.4.0-SNAPSHOT")
    annotationProcessor("com.velocitypowered:velocity-api:3.4.0-SNAPSHOT")

    compileOnly("org.jetbrains:annotations:24.0.0")

    implementation("org.bstats:bstats-velocity:3.2.1")
}

tasks {
    val templateSource = file("src/main/templates")
    val templateDest = layout.buildDirectory.dir("generated/sources/templates")

    val generateTemplates = register<Copy>("generateTemplates") {
        val props = mapOf("version" to project.version)
        inputs.properties(props)
        from(templateSource)
        into(templateDest)
        expand(props)
    }

    sourceSets["main"].java.srcDir(templateDest)

    compileJava {
        dependsOn(generateTemplates)
        options.encoding = "UTF-8"
    }

    shadowJar {
        archiveClassifier.set("")
        archiveBaseName.set("${rootProject.name}-Velocity")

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

// Modrinth publish config — run with: ./gradlew :velocity:modrinth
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
    loaders.addAll("velocity")
    changelog.set(
        providers.environmentVariable("MODRINTH_CHANGELOG")
            .orElse("https://github.com/1wairesd/CommandGuard/releases")
    )
}
