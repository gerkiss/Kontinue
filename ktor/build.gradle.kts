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
    api(libs.ktor.server.core)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(testFixtures(projects.core))

    testImplementation(libs.ktor.server.test.host)
    testRuntimeOnly(libs.logback.classic)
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
