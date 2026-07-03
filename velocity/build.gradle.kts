plugins {
    `java-library`
    id("com.gradleup.shadow")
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
}

tasks {
    shadowJar {
        archiveClassifier.set("")
        archiveBaseName.set("${rootProject.name}-Velocity")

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
