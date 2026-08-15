plugins {
    alias(libs.plugins.jvm)
    id("maven-publish")
}

group = "io.github.gerkiss"
version = "0.1.0"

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
            artifactId = "kontinue-ktor"
        }
    }
}