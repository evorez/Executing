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
        versionCode = 20
        versionName = "1.1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorCredentialsSupport()

        // Sprint 1: brand/launcher labels are placeholders so the development build can be
        // distinguishable without duplicating the manifest.
        manifestPlaceholders["appLabel"] = "Executing"
        manifestPlaceholders["appIcon"] = "@mipmap/ic_launcher"
        manifestPlaceholders["appRoundIcon"] = "@mipmap/ic_launcher_round"

        // Google OAuth *web* client id used by Credential Manager. Supplied by the owner via
        // gradle.properties or -PexecutingGoogleWebClientId=... . Left blank on purpose so an
        // unconfigured build fails closed on the sign-in screen instead of degrading to guest.
        val googleWebClientId = (project.findProperty("executingGoogleWebClientId") as String?)
            ?.takeIf { it.isNotBlank() }
            ?: ""
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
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

    buildTypes {
        release {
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
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            if (debugStorePath != null) {
                signingConfig = signingConfigs.getByName("ciDebug")
            }
        }
        // Sprint 1: independent development application.
        //  - separate package id  -> installs side by side with the official build
        //  - separate storage     -> its own databases, preferences and provider authority
        //  - separate label/icon  -> instantly recognisable on the launcher
        // It never inherits the official signing identity and never receives the release key.
        create("dev") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            isDebuggable = true
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("debug")
            manifestPlaceholders["appLabel"] = "Executing Dev"
            manifestPlaceholders["appIcon"] = "@drawable/ic_launcher_dev"
            manifestPlaceholders["appRoundIcon"] = "@drawable/ic_launcher_dev"
            matchingFallbacks += listOf("debug")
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

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    // Sprint 1: Google Sign-In through Credential Manager (mandatory account gate).
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.identity.googleid)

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
