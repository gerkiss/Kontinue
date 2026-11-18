import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    id("kontinue.kotlin")
}

kotlin {
    explicitApi()

    // A consumer's compiler reads the metadata of these classes and the stdlib the POM asks for, so both stay at
    // Kotlin 2.2, and the compiler refuses any stdlib API newer than that.
    coreLibrariesVersion = "2.2.0"
    compilerOptions {
        languageVersion = KotlinVersion.KOTLIN_2_2
        apiVersion = KotlinVersion.KOTLIN_2_2
    }

    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()
}
