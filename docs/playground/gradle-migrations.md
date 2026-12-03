# Updating the dependencies of this project

First, update `gradle/libs.versions.toml`.

Then, upgrade Gradle itself.

Then, upgrade the `KOTLINX_COROUTINES` variable in `versions/src/main/kotlin/Versions.kt`.

Then, upgrade the versions at the start of `plugin/src/main/kotlin/OpenSavvyPluginPlugin.kt`.

Then, run a full build (run the pre-commit hook) to verify full compatibility.
