plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktlint)
    application
}

// Benennt das Release-Archiv (kuvertdruck-0.1.1.zip) und damit die URL, auf die
// die Homebrew-Formel zeigt. Hier und nicht aus dem Git-Tag, damit der Build
// nicht von der Historie abhängt.
version = "0.1.1"

kotlin {
    jvmToolchain(21)
}

application {
    mainClass = "de.fluchitconsulting.kuvertdruck.MainKt"
}

// Die Fassung als Ressource, damit `kuvertdruck --version` sie nennt. Nicht das
// Manifest: Das liefert außerhalb des JARs null, also in jedem Test.
val generateVersionResource =
    tasks.register("generateVersionResource") {
        val target = layout.buildDirectory.dir("generated/version")
        val current = version.toString()
        inputs.property("version", current)
        outputs.dir(target)
        doLast {
            target
                .get()
                .asFile
                .resolve("kuvertdruck.version")
                .writeText(current + "\n")
        }
    }

sourceSets {
    main {
        resources.srcDir(generateVersionResource)
    }
}

// Lizenz und Vermerke gehören ins ausgelieferte Archiv (Apache-2.0 §4).
distributions {
    main {
        contents {
            from("LICENSE", "NOTICE")
        }
    }
}

ktlint {
    version = libs.versions.ktlintCli.get()
}

dependencies {
    implementation(libs.clikt)
    implementation(libs.pdfbox)
    implementation(libs.kaml)

    testImplementation(libs.kotest.runner)
    testImplementation(libs.kotest.assertions)
    testImplementation(libs.kotest.property)
    testImplementation(libs.konsist)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
    // Damit ein Test nachhalten kann, dass --version die Fassung aus diesem Build nennt.
    systemProperty("projectVersion", version)

    // Probedrucke liest der Test über Path, also am Eingabesatz vorbei: Ohne diese Zeile gälte test
    // nach dem Ablegen eines Probedrucks als UP-TO-DATE und liefe nicht.
    inputs
        .files(fileTree("privat/musterboegen"))
        .withPropertyName("probedrucke")
        .withPathSensitivity(PathSensitivity.RELATIVE)

    // Für ./gradlew test -Pkotest.tags=Probedrucke, den Aufruf aus CLAUDE.md.
    providers.gradleProperty("kotest.tags").orNull?.let { systemProperty("kotest.tags", it) }
}
