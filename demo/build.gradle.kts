plugins {
    alias(libs.plugins.jvm)
    alias(libs.plugins.ktor)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.koin.compiler)
}

koinCompiler {
    strictSafety = true
}

group = "io.github.gerkiss"
version = "0.1.0"

kotlin {
    sourceSets.all {
        languageSettings {
            optIn("kotlin.uuid.ExperimentalUuidApi")
            optIn("kotlin.time.ExperimentalTime")
        }
    }
}

application {
    mainClass = "io.ktor.server.netty.EngineMain"
}

dependencies {
    // Pagination
    implementation(projects.core)
    implementation(projects.exposed)
    implementation(projects.ktor)

    // Ktor
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.callLogging)
    implementation(libs.ktor.server.contentNegotiation)
    implementation(libs.ktor.serialization.kotlinx.json)

    // Logback
    implementation(libs.logback.classic)

    // Koin
    implementation(libs.koin.ktor)
    implementation(libs.koin.annotations)

    // Database
    implementation(libs.exposed.core)
    implementation(libs.exposed.dao)
    implementation(libs.exposed.jdbc)
    implementation(libs.exposed.kotlin.datetime)

    // Database Drivers
    implementation(libs.h2)
    implementation(libs.hikariCP)

    // DateTime
    implementation(libs.kotlinx.datetime)
}