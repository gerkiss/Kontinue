plugins {
    alias(libs.plugins.jvm).apply(false)
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt).apply(false)
    alias(libs.plugins.dokka)
    alias(libs.plugins.vanniktech.publish).apply(false)
}

dependencies {
    kover(projects.kontinueCore)
    kover(projects.kontinueExposed)
    kover(projects.kontinueKtor)

    dokka(projects.kontinueCore)
    dokka(projects.kontinueExposed)
    dokka(projects.kontinueKtor)
}

dokka {
    moduleName = "Kontinue"

    dokkaPublications.configureEach {
        failOnWarning = true
    }
}
