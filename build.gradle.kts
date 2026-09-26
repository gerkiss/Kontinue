plugins {
    alias(libs.plugins.jvm).apply(false)
    alias(libs.plugins.kover)
}

dependencies {
    kover(projects.core)
    kover(projects.exposed)
    kover(projects.ktor)
}
