pluginManagement {
    includeBuild("build-logic")
}

rootProject.name = "Kontinue"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

include(":demo")
include(":benchmark")

include(":kontinue-core")
include(":kontinue-exposed")
include(":kontinue-ktor")
