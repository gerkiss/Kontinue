plugins {
    java
    `maven-publish`
    id("kontinue.documentation")
}

java {
    withSourcesJar()
    withJavadocJar()
}

// The javadoc tool cannot read Kotlin, so the javadoc jar carries the Dokka HTML instead.
tasks.named<Jar>("javadocJar") {
    from(tasks.named("dokkaGeneratePublicationHtml"))
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
            artifactId = "kontinue-${project.name}"
        }
    }
}
