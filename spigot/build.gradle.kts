plugins {
    `java-library`
    id("com.gradleup.shadow")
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
}

tasks {
    processResources {
        filesMatching("plugin.yml") {
            expand("version" to project.version)
        }
    }

    shadowJar {
        archiveClassifier.set("")
        archiveBaseName.set("${rootProject.name}-Spigot")

        relocate("org.simpleyaml", "com.wairesdindustries.commandguard.libs.simpleyaml")
        relocate("org.yaml.snakeyaml", "com.wairesdindustries.commandguard.libs.snakeyaml")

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
