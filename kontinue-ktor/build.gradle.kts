plugins {
    alias(libs.plugins.kontinue.library)
    alias(libs.plugins.kontinue.codeQuality)
    alias(libs.plugins.kontinue.coverage)
    alias(libs.plugins.kontinue.publishing)
    alias(libs.plugins.kontinue.documentation)
}

dependencies {
    api(projects.kontinueCore)
    api(libs.ktor.server.core)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(testFixtures(projects.kontinueCore))

    testImplementation(libs.ktor.server.test.host)
    testRuntimeOnly(libs.logback.classic)
}
