plugins {
    `java-library`
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(11))
    }
}

dependencies {
    api(project(":api"))

    compileOnly("org.jetbrains:annotations:24.0.0")

    api("me.carleslc.Simple-YAML:Simple-Yaml:1.8")
    api("org.yaml:snakeyaml:2.0")
}
