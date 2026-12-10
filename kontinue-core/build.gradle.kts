plugins {
    alias(libs.plugins.kontinue.library)
    alias(libs.plugins.kontinue.codeQuality)
    alias(libs.plugins.kontinue.coverage)
    alias(libs.plugins.kontinue.publishing)
    alias(libs.plugins.kontinue.documentation)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.java.test.fixtures)
}

kover {
    // The fixtures are test scaffolding, so their own coverage says nothing about the library.
    currentProject {
        sources {
            excludedSourceSets.add("testFixtures")
        }
    }
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    // The version Exposed itself brings. A newer non-compat one would drop the deprecated
    // kotlinx.datetime.Instant that exposed-kotlin-datetime still links against.
    implementation(libs.kotlinx.datetime.compat)

    testImplementation(libs.kotlin.test.junit)
    testFixturesImplementation(libs.kotlin.test.junit)
}

// Test fixtures exist for this project's own tests, not as a supported API, so they
// are kept out of the published module.
(components["java"] as AdhocComponentWithVariants).run {
    withVariantsFromConfiguration(configurations["testFixturesApiElements"]) { skip() }
    withVariantsFromConfiguration(configurations["testFixturesRuntimeElements"]) { skip() }
    withVariantsFromConfiguration(configurations["testFixturesSourcesElements"]) { skip() }
}
