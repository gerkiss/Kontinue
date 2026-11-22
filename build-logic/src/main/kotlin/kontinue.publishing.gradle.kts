import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinJvm
import com.vanniktech.maven.publish.SourcesJar

plugins {
    id("com.vanniktech.maven.publish")
    id("kontinue.documentation")
}

// Signing needs a key: in memory where a CI secret provides one, or through the local gpg
// otherwise. Without either, publishToMavenLocal still works, and Central rejects the upload.
val inMemorySigningKey = providers.gradleProperty("signingInMemoryKey")
val gpgSigningKeyName = providers.gradleProperty("signing.gnupg.keyName")
val signingKeyGiven = inMemorySigningKey.isPresent || gpgSigningKeyName.isPresent

mavenPublishing {
    // An upload waits on Central until it is published by hand on central.sonatype.com.
    publishToMavenCentral(automaticRelease = false)

    if (signingKeyGiven) signAllPublications()

    // The javadoc tool cannot read Kotlin, so the javadoc jar carries the Dokka HTML instead.
    configure(
        KotlinJvm(
            javadocJar = JavadocJar.Dokka("dokkaGeneratePublicationHtml"),
            sourcesJar = SourcesJar.Sources()
        )
    )

    coordinates(artifactId = "kontinue-${project.name}")

    pom {
        name = "kontinue-${project.name}"
        description = "Cursor (keyset) pagination for Kotlin & Exposed. " +
            "No OFFSET: cursor pages that stay stable while the data changes."
        url = "https://github.com/gerkiss/Kontinue"
        inceptionYear = "2026"

        licenses {
            license {
                name = "The Apache License, Version 2.0"
                url = "https://www.apache.org/licenses/LICENSE-2.0.txt"
                distribution = "repo"
            }
        }

        developers {
            developer {
                id = "gerkiss"
                name = "Gergő Kiss"
                url = "https://github.com/gerkiss"
            }
        }

        scm {
            url = "https://github.com/gerkiss/Kontinue"
            connection = "scm:git:https://github.com/gerkiss/Kontinue.git"
            developerConnection = "scm:git:ssh://git@github.com/gerkiss/Kontinue.git"
        }
    }
}

if (signingKeyGiven && !inMemorySigningKey.isPresent) {
    the<SigningExtension>().useGpgCmd()
}
