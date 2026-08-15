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

    implementation(libs.exposed.core)
    implementation(libs.exposed.jdbc)
    implementation(libs.h2)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(testFixtures(projects.core))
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