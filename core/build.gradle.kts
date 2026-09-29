import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    alias(libs.plugins.jvm)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.java.test.fixtures)
}

kotlin {
    explicitApi()
    jvmToolchain(17)

    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.files("config/detekt/detekt.yml"))
}

kover {
    // The fixtures are test scaffolding, so their own coverage says nothing about the library.
    currentProject {
        sources {
            excludedSourceSets.add("testFixtures")
        }
    }

    reports {
        verify {
            rule {
                minBound(95)
            }
        }
    }
}

dependencies {
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.kotlin.test.junit)
    testFixturesImplementation(libs.kotlin.test.junit)
}

java {
    withSourcesJar()
}

// Test fixtures exist for this project's own tests, not as a supported API, so they
// are kept out of the published module.
(components["java"] as AdhocComponentWithVariants).run {
    withVariantsFromConfiguration(configurations["testFixturesApiElements"]) { skip() }
    withVariantsFromConfiguration(configurations["testFixturesRuntimeElements"]) { skip() }
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifactId = "kontinue-core"
        }
    }
}
