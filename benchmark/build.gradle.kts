plugins {
    alias(libs.plugins.kontinue.kotlin)
    alias(libs.plugins.kontinue.codeQuality)
    application
}

application {
    mainClass = "io.github.gerkiss.kontinue.benchmark.MainKt"

    // The in-memory H2 database holds every benchmark table at once.
    applicationDefaultJvmArgs = listOf("-Xmx2g")
}

dependencies {
    implementation(projects.kontinueCore)
    implementation(projects.kontinueExposed)
    implementation(libs.exposed.core)
    implementation(libs.exposed.jdbc)

    // Database drivers: the benchmark connects to whichever databases benchmark.properties enables.
    runtimeOnly(libs.h2)
    runtimeOnly(libs.postgresql)
    runtimeOnly(libs.mysql.connector.j)
    runtimeOnly(libs.sqlite.jdbc)

    runtimeOnly(libs.logback.classic)

    testImplementation(libs.kotlin.test.junit)
}
