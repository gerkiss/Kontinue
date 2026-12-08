plugins {
    alias(libs.plugins.kontinue.library)
    alias(libs.plugins.kontinue.codeQuality)
    alias(libs.plugins.kontinue.coverage)
    alias(libs.plugins.kontinue.publishing)
    alias(libs.plugins.kontinue.documentation)
}

dependencies {
    api(projects.kontinueCore)
    api(libs.exposed.core)
    api(libs.exposed.jdbc)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(testFixtures(projects.kontinueCore))

    // Concrete date and time column types, needed only to prove that the codecs keyed on the
    // abstract bases in exposed-core cover every implementation of them. Test scope on purpose:
    // consumers of this library are not dragged into a datetime flavour they did not choose.
    testImplementation(libs.exposed.kotlin.datetime)
    testImplementation(libs.exposed.java.time)

    testRuntimeOnly(libs.h2)
    testRuntimeOnly(libs.sqlite.jdbc)
    testRuntimeOnly(libs.logback.classic)
}
