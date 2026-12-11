plugins {
    // Lädt bei Bedarf das JDK aus jvmToolchain herunter, egal welches Java lokal installiert ist.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "kuvertdruck"
