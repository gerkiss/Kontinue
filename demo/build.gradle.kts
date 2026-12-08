plugins {
    alias(libs.plugins.kontinue.kotlin)
    alias(libs.plugins.kontinue.codeQuality)
    alias(libs.plugins.ktor)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.koin.compiler)
}

kotlin {
    sourceSets.all {
        languageSettings {
            optIn("kotlin.uuid.ExperimentalUuidApi")
            optIn("kotlin.time.ExperimentalTime")
        }
    }
}

koinCompiler {
    strictSafety = true
}

application {
    mainClass = "io.ktor.server.netty.EngineMain"
}

dependencies {
    // Pagination
    implementation(projects.kontinueCore)
    implementation(projects.kontinueExposed)
    implementation(projects.kontinueKtor)

    // Ktor
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.callLogging)
    implementation(libs.ktor.server.contentNegotiation)
    implementation(libs.ktor.server.statusPages)
    implementation(libs.ktor.serialization.kotlinx.json)

    // Logback
    runtimeOnly(libs.logback.classic)

    // Koin
    implementation(libs.koin.ktor)
    implementation(libs.koin.annotations)

    // Database
    implementation(libs.exposed.core)
    implementation(libs.exposed.jdbc)
    implementation(libs.exposed.kotlin.datetime)

    // Database Drivers
    runtimeOnly(libs.h2)
    implementation(libs.hikariCP)

    // DateTime
    implementation(libs.kotlinx.datetime)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.ktor.client.contentNegotiation)
}
