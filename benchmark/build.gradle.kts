plugins {
    alias(libs.plugins.jvm)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    application
}

kotlin {
    jvmToolchain(17)
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.files("config/detekt/detekt.yml"))
}

application {
    mainClass = "io.github.gerkiss.kontinue.benchmark.MainKt"

    // The in-memory H2 database holds every benchmark table at once.
    applicationDefaultJvmArgs = listOf("-Xmx2g")
}

dependencies {
    implementation(projects.core)
    implementation(projects.exposed)
    implementation(libs.exposed.core)
    implementation(libs.exposed.jdbc)

    // Database drivers: the benchmark connects to whichever databases benchmark.properties enables.
    runtimeOnly(libs.h2)
    runtimeOnly(libs.postgresql)
    runtimeOnly(libs.mysql.connector.j)

    runtimeOnly(libs.logback.classic)

    testImplementation(libs.kotlin.test.junit)
}
