rootProject.name = "Pagination"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

include(":demo")

include(":core")
include(":exposed")
include(":ktor")