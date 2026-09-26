plugins {
    alias(libs.plugins.jvm).apply(false)
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

dependencies {
    kover(projects.core)
    kover(projects.exposed)
    kover(projects.ktor)
}
