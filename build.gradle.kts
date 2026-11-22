plugins {
    alias(libs.plugins.jvm).apply(false)
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt).apply(false)
    alias(libs.plugins.dokka)
    alias(libs.plugins.vanniktech.publish).apply(false)
}

dependencies {
    kover(projects.core)
    kover(projects.exposed)
    kover(projects.ktor)

    dokka(projects.core)
    dokka(projects.exposed)
    dokka(projects.ktor)
}

dokka {
    moduleName = "Kontinue"

    dokkaPublications.configureEach {
        failOnWarning = true
    }
}
