import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    alias(libs.plugins.jvm)
    alias(libs.plugins.maven.publish)
}

kotlin {
    explicitApi()
    jvmToolchain(17)

    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()
}

dependencies {
    api(projects.core)
    api(libs.exposed.core)
    api(libs.exposed.jdbc)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(testFixtures(projects.core))
    testRuntimeOnly(libs.h2)
    testRuntimeOnly(libs.logback.classic)
}

java {
    withSourcesJar()
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifactId = "kontinue-exposed"
        }
    }
}