plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "in.evorez.executing"
    compileSdk = 35

    defaultConfig {
        applicationId = "in.evorez.executing"
        minSdk = 26
        targetSdk = 35
        versionCode = 38
        versionName = "1.0.3.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorCredentialsSupport()
    }

    val debugStorePath = System.getenv("EXECUTING_DEBUG_STORE_FILE")?.takeIf {
        it.isNotBlank() && file(it).exists()
    }
    val releaseStorePath = System.getenv("EXECUTING_RELEASE_STORE_FILE")?.takeIf {
        it.isNotBlank() && file(it).exists()
    }
    val qaStorePath = System.getenv("EXECUTING_QA_STORE_FILE")?.takeIf {
        it.isNotBlank() && file(it).exists()
    }
    // Strict signing isolation: release uses ONLY EXECUTING_RELEASE_*; qaRelease uses ONLY EXECUTING_QA_*.
    if (debugStorePath != null || releaseStorePath != null || qaStorePath != null) {
        signingConfigs {
            if (debugStorePath != null) {
                create("ciDebug") {
                    storeFile = file(debugStorePath)
                    storePassword = System.getenv("EXECUTING_DEBUG_STORE_PASSWORD") ?: "android"
                    keyAlias = System.getenv("EXECUTING_DEBUG_KEY_ALIAS") ?: "androiddebugkey"
                    keyPassword = System.getenv("EXECUTING_DEBUG_KEY_PASSWORD") ?: storePassword
                }
            }
            if (releaseStorePath != null) {
                create("ciRelease") {
                    storeFile = file(releaseStorePath)
                    storePassword = System.getenv("EXECUTING_RELEASE_STORE_PASSWORD") ?: ""
                    keyAlias = System.getenv("EXECUTING_RELEASE_KEY_ALIAS") ?: ""
                    keyPassword = System.getenv("EXECUTING_RELEASE_KEY_PASSWORD") ?: storePassword
                }
            }
            if (qaStorePath != null) {
                create("ciQa") {
                    storeFile = file(qaStorePath)
                    storePassword = System.getenv("EXECUTING_QA_STORE_PASSWORD") ?: ""
                    keyAlias = System.getenv("EXECUTING_QA_KEY_ALIAS") ?: ""
                    keyPassword = System.getenv("EXECUTING_QA_KEY_PASSWORD") ?: storePassword
                }
            }
        }
    }

    // Separate OAuth clients per variant. The packaged string in res/values stays the stable
    // client; a dev or qa build can point at its own Web Client ID through a Gradle property
    // (-PexecutingWebClientIdDev=...) without ever editing the release one. Blank means "use the
    // packaged string", so a build with no properties behaves exactly as it did before.
    val stableWebClientId = providers.gradleProperty("executingWebClientId").orElse("").get()
    val devWebClientId = providers.gradleProperty("executingWebClientIdDev").orElse("").get()

    buildTypes {
        release {
            buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$stableWebClientId\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (releaseStorePath != null) {
                signingConfig = signingConfigs.getByName("ciRelease")
            }
        }
        create("qaRelease") {
            initWith(getByName("release"))
            buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$devWebClientId\"")
            applicationIdSuffix = ".qa"
            versionNameSuffix = "-qa"
            matchingFallbacks += listOf("release")
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            if (qaStorePath != null) {
                signingConfig = signingConfigs.getByName("ciQa")
            } else {
                signingConfig = null
            }
        }
        debug {
            buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$devWebClientId\"")
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            if (debugStorePath != null) {
                signingConfig = signingConfigs.getByName("ciDebug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                // Phase 00 preview render pipeline: forward the gallery output dir to the forked
                // test JVM so rendered PNGs land where the workflow collects them.
                (project.findProperty("previewOutputDir") as? String)?.let { dir ->
                    test.systemProperty("preview.output.dir", dir)
                }
                val roboDir = System.getenv("ROBOLECTRIC_DEPENDENCY_DIR")
                if (!roboDir.isNullOrBlank() &&
                    file("$roboDir/android-all-instrumented-15-robolectric-12650502-i7.jar").exists()
                ) {
                    test.systemProperty("robolectric.offline", "true")
                    test.systemProperty("robolectric.dependency.dir", roboDir)
                }
            }
        }
    }

    // Room exports schemas to app/schemas (see the ksp block). Instrumentation tests can only
    // read them if that directory is an androidTest asset source, which it was not — that is why
    // MigrationTestHelper could never work even after a successful build. Added 2026-12-24.
    sourceSets {
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
    }

    lint {
        // CI already runs :app:lintRelease and parses the XML report itself, so lint must not
        // abort the build; the findings are the signal, not the exit code.
        abortOnError = false
        warningsAsErrors = false
        checkDependencies = true
        htmlReport = true
        xmlReport = true
        // Deliberately switched on — these catch real defects rather than style drift.
        enable += setOf(
            "UnusedResources",
            "ObsoleteSdkInt",
            "KtxExtensionAvailable",
            "ExportedReceiver",
            "ExportedService",
            "MissingPermission",
            "Recycle",
            "CommitPrefEdits"
        )
        // Off on purpose: 781 strings are still untranslated (roadmap "Since V4"), and dependency
        // version prompts are noise inside a release gate.
        disable += setOf(
            "MissingTranslation",
            "ExtraTranslation",
            "GradleDependency",
            "AndroidGradlePluginVersion",
            "NewerVersionAvailable"
        )
    }
}

fun com.android.build.api.dsl.ApplicationDefaultConfig.vectorCredentialsSupport() {
    vectorDrawables.useSupportLibrary = true
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
}

tasks.configureEach {
    if (name == "kspReleaseKotlin") {
        mustRunAfter("kspDebugKotlin")
    }
    if (name == "compileReleaseKotlin") {
        mustRunAfter("compileDebugKotlin")
    }
    if (name == "kspReleaseUnitTestKotlin") {
        mustRunAfter("kspDebugUnitTestKotlin")
    }
    if (name == "compileReleaseUnitTestKotlin") {
        mustRunAfter("compileDebugUnitTestKotlin")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation("androidx.fragment:fragment-ktx:1.8.9")

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.animation)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    implementation(libs.androidx.biometric)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.identity.googleid)
    implementation(libs.google.play.services.auth)

    implementation(libs.billing.ktx)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.google.truth)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.robolectric)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.google.truth)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
