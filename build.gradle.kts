// Raises vulnerable libraries that AGP brings onto the build classpath (never into the APK)
// to the patched versions in libs.versions.toml (build-tool-patches).
buildscript {
    dependencies {
        constraints {
            libs.bundles.build.tool.patches.get().forEach { classpath(it) }
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
