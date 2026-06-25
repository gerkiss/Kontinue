plugins {
    alias(libs.plugins.jvm)
    alias(libs.plugins.kotlinx.serialization)
    id("java-test-fixtures")
    id("maven-publish")
}

group = "me.gkiss01.pagination"
version = "1.0.0"

kotlin {
    explicitApi()
}

dependencies {
    implementation(libs.ktor.serialization.kotlinx.json)

    testImplementation(libs.kotlin.test.junit)
    testFixturesImplementation(libs.kotlin.test.junit)
}

java {
    withSourcesJar()
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifactId = "core"
        }
    }
}