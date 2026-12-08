# Releasing

1. Update the `version` in `gradle.properties` to the release version.

2. Change the `Unreleased` header in the `CHANGELOG.md` to the release version and date.

3. Update the `README.md` so the installation section reflects the new release version.

4. Commit

   ```
   $ git commit -am "Prepare version X.Y.Z"
   ```

5. Tag

   ```
   $ git tag -am "Version X.Y.Z" X.Y.Z
   ```

6. Prepare the next development version:
   1. Update the `version` in `gradle.properties` to the next "SNAPSHOT" version.
   2. Add a new `Unreleased` section to the top of the `CHANGELOG.md`.

7. Commit

   ```
   $ git commit -am "Prepare next development version"
   ```

8. Push!

   ```
   $ git push --follow-tags
   ```

9. Once the [Release](.github/workflows/release.yml) workflow has finished, publish the validated
   deployment on [Maven Central](https://central.sonatype.com/publishing/deployments). The workflow
   has already created the GitHub release, with the changelog entry as its notes.
