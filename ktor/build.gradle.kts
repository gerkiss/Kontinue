plugins {
    alias(libs.plugins.jvm)
    id("maven-publish")
}

group = "me.gkiss01.pagination"
version = "1.0.0"

kotlin {
    explicitApi()
}

dependencies {
    implementation(projects.core)

    implementation(libs.ktor.server.core)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.ktor.server.test.host)
}

java {
    withSourcesJar()
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifactId = "ktor"
        }
    }
}