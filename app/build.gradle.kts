plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "app.tend"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        // -PdevBuild=true makes "Tend dev", a test build from the dev branch; -PexpBuild=<idea> makes "Tend exp",
        // for trying the exp/<idea> branch. Each installs next to Tend with its own data.
        val testBuild = when {
            providers.gradleProperty("expBuild").isPresent -> "exp"
            providers.gradleProperty("devBuild").isPresent -> "dev"
            else -> null
        }
        applicationId = if (testBuild == null) "app.tend" else "app.tend.$testBuild"
        manifestPlaceholders["appName"] = if (testBuild == null) "Tend" else "Tend $testBuild"
        minSdk = 26
        targetSdk = 37
        // versionName comes only from tendVersion in gradle.properties; CI sets the code from its run number.
        versionCode = providers.environmentVariable("TEND_VERSION_CODE").orNull?.toInt() ?: 1
        val tendVersion = providers.gradleProperty("tendVersion").get().also {
            require(Regex("""\d+\.\d+\.\d+(-[0-9A-Za-z.]+)?""").matches(it)) {
                "tendVersion '$it' is not MAJOR.MINOR.PATCH with an optional -label"
            }
        }
        // Tend exp names its idea in the version (Settings shows it), so you can tell which experiment is installed.
        val idea = providers.gradleProperty("expBuild").orNull?.takeIf { testBuild == "exp" && it != "true" }?.also {
            require(Regex("[a-z0-9-]+").matches(it)) { "expBuild '$it' must be the idea's name: lowercase letters, digits and -" }
        }
        versionName = if (testBuild == null) tendVersion
        else "${tendVersion.substringBefore('-')}-$testBuild" + (idea?.let { ".$it" } ?: "")
        // What's new reads the CHANGELOG section of the version being worked on, also in dev builds.
        buildConfigField("String", "TEND_VERSION", "\"$tendVersion\"")
        // Shown next to the version in Settings, so a build can be traced to its commit.
        val commit = providers.exec {
            commandLine("git", "rev-parse", "--short=7", "HEAD")
            isIgnoreExitValue = true
        }.standardOutput.asText.get().trim().ifEmpty { "unknown" }
        buildConfigField("String", "COMMIT", "\"$commit\"")
    }

    // The real upload key only ever arrives through environment variables (CI secrets), never the repo.
    val keystorePath = providers.environmentVariable("TEND_KEYSTORE_PATH").orNull
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = providers.environmentVariable("TEND_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("TEND_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("TEND_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Without the release key (local builds) fall back to the debug key; the release workflow rejects that.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    buildFeatures { compose = true; buildConfig = true }
    testOptions.unitTests.isIncludeAndroidResources = true // the screen tests need the app's own icons and theme

    lint {
        warningsAsErrors = true
        // Dependabot proposes updates; lint would otherwise fail the build whenever a new version appears.
        disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
    }
}

kotlin { compilerOptions { allWarningsAsErrors = true } }

// Every APK build runs the unit tests, and fails if any break.
tasks.configureEach {
    when (name) {
        "assembleDebug" -> dependsOn("testDebugUnitTest")
        // AGP 9 only generates unit tests for the debug variant; they cover the same code.
        "assembleRelease" -> dependsOn("testDebugUnitTest", "lintRelease")
    }
}

// Room writes each database version's schema here, so schema changes show up in review
// and migrations can be tested against the old versions.
ksp { arg("room.schemaLocation", "$projectDir/schemas") }

// Robolectric would download its Android itself, past Gradle's checksums, so it gets a folder with the checked one.
// The folder is in Gradle's home, not build/: Robolectric can't load its native parts from a path with a space in it.
val robolectricAndroid = configurations.create("robolectricAndroid") { isTransitive = false }
val robolectricFolder = tasks.register<Sync>("robolectricFolder") {
    from(robolectricAndroid)
    into(gradle.gradleUserHomeDir.resolve("tend-robolectric"))
}
tasks.withType<Test>().configureEach {
    dependsOn(robolectricFolder)
    outputs.dir(layout.buildDirectory.dir("screens")) // the pictures ScreensTest draws
    systemProperty("robolectric.offline", "true")
    systemProperty("robolectric.dependency.dir", gradle.gradleUserHomeDir.resolve("tend-robolectric").path)
    systemProperty("robolectric.graphicsMode", "NATIVE")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons.extended)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.coil.compose)
    implementation(libs.kage)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    robolectricAndroid(libs.robolectric.android)
    // Same patched build-tool versions as the root buildscript, for the lint runner and Room's KSP processor.
    constraints {
        implementation(libs.kage.bcprov)
        libs.bundles.build.tool.patches.get().forEach {
            ksp(it)
            add("androidLintTool", it)
        }
    }
}

// About shows "What's new" from CHANGELOG.md, so the app and the repo never disagree.
abstract class BundleChangelog : DefaultTask() {
    @get:InputFile abstract val changelog: RegularFileProperty
    @get:OutputDirectory abstract val assets: DirectoryProperty

    @TaskAction fun copy() {
        changelog.get().asFile.copyTo(assets.get().file("CHANGELOG.md").asFile, overwrite = true)
    }
}

val bundleChangelog = tasks.register<BundleChangelog>("bundleChangelog") {
    changelog.set(rootProject.layout.projectDirectory.file("CHANGELOG.md"))
}

androidComponents {
    onVariants { variant -> variant.sources.assets?.addGeneratedSourceDirectory(bundleChangelog, BundleChangelog::assets) }
}
