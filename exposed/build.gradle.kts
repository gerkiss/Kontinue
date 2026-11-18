import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    alias(libs.plugins.jvm)
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

kotlin {
    explicitApi()
    jvmToolchain(17)
    coreLibrariesVersion = "2.2.0"
    compilerOptions {
        languageVersion = KotlinVersion.KOTLIN_2_2
        apiVersion = KotlinVersion.KOTLIN_2_2
    }

    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.files("config/detekt/detekt.yml"))
}

kover {
    reports {
        verify {
            rule {
                minBound(95)
            }
        }
    }
}

dependencies {
    api(projects.core)
    api(libs.exposed.core)
    api(libs.exposed.jdbc)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(testFixtures(projects.core))

    // Concrete date and time column types, needed only to prove that the codecs keyed on the
    // abstract bases in exposed-core cover every implementation of them. Test scope on purpose:
    // consumers of this library are not dragged into a datetime flavour they did not choose.
    testImplementation(libs.exposed.kotlin.datetime)
    testImplementation(libs.exposed.java.time)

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
