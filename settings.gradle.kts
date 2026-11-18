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

include(":core")
include(":exposed")
include(":ktor")
