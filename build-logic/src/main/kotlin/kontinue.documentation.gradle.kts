plugins {
    id("org.jetbrains.dokka")
}

dokka {
    moduleName = "kontinue-${project.name}"

    dokkaPublications.configureEach {
        failOnWarning = true
    }

    dokkaSourceSets.configureEach {
        sourceLink {
            localDirectory = layout.projectDirectory.dir("src/main/kotlin")
            remoteUrl("https://github.com/gerkiss/Kontinue/tree/main/${project.name}/src/main/kotlin")
        }
    }
}
