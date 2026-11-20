plugins {
    alias(libs.plugins.jvm).apply(false)
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.dokka)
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
