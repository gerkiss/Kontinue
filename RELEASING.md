# Releasing

1. Update the `version` in `gradle.properties` to the release version.

2. Update the `CHANGELOG.md`:
   1. Change the `Unreleased` header to the release version and date.
   2. Add a new `Unreleased` section to the top.

3. Update the `README.md` so the installation section reflects the new release version.

4. Commit

   ```
   $ git commit -am "Prepare version X.Y.Z"
   ```

5. Tag

   ```
   $ git tag -am "Version X.Y.Z" X.Y.Z
   ```

6. Update the `version` in `gradle.properties` to the next "SNAPSHOT" version.

7. Commit

   ```
   $ git commit -am "Prepare next development version"
   ```

8. Push!

   ```
   $ git push --follow-tags
   ```

9. Once the [Release](.github/workflows/release.yml) workflow has finished, publish the validated
   deployment on [Maven Central](https://central.sonatype.com/publishing/deployments).

10. Create a GitHub release from the tag, with the changelog entry as its notes.
