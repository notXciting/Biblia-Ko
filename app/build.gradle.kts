import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Release signing lives OUTSIDE the repository (see tools/create-release-key.ps1).
// BIBLIAKO_SIGNING can point to another keystore.properties; its storeFile is
// relative to that file. Debug builds don't need any of this.
val signingFile = File(
    System.getenv("BIBLIAKO_SIGNING") ?: "${System.getProperty("user.home")}/.bibliako/keystore.properties"
)
val signing = Properties().apply { if (signingFile.isFile) signingFile.inputStream().use { load(it) } }
val releaseStore: File? = signing.getProperty("storeFile")?.let { signingFile.absoluteFile.parentFile.resolve(it) }
val canSignRelease = releaseStore?.isFile == true &&
    listOf("storePassword", "keyAlias").all { !signing.getProperty(it).isNullOrBlank() }

android {
    // Only the code's package: users and Android see applicationId.
    namespace = "com.example.biblia"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        // PERMANENT: another id is another app (4.x and older were com.example.biblia).
        applicationId = "io.github.notxciting.bibliako"
        minSdk = 24
        targetSdk = 35
        versionCode = 16
        versionName = "5.1.0"
    }

    testOptions {
        // JVM tests may call android.util.Log (VERSE_NAV instrumentation);
        // return defaults instead of throwing "not mocked".
        unitTests.isReturnDefaultValues = true
    }

    signingConfigs {
        if (canSignRelease) {
            create("release") {
                storeFile = releaseStore
                storeType = "PKCS12"
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("storePassword") // PKCS12 has one password
                enableV2Signing = true // Android 7+
                enableV3Signing = true // Android 9+
            }
        }
    }

    buildTypes {
        debug {
            // Installs beside the real app, with its own data.
            applicationIdSuffix = ".debug"
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Never the debug key: without the release key, the build stops (checkReleaseSigning).
            signingConfig = signingConfigs.findByName("release")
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
}

// Without this, a missing key would silently produce an unsigned release.
val checkReleaseSigning by tasks.registering {
    val ready = canSignRelease
    val path = signingFile.path
    doLast {
        if (!ready) {
            throw GradleException(
                "Release signing key not found or incomplete: $path. Restore it from your backup. " +
                    "Only if a release key has NEVER been made, run tools/create-release-key.ps1. " +
                    "For a test build, use assembleDebug."
            )
        }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(checkReleaseSigning) }

// Room schema JSON (only UserDatabase exports it): migrations of the user's
// own data (user.db) are checked against these files.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.glance)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.work.runtime)

    testImplementation(libs.junit)
    testImplementation(libs.kxml2)
    // Real SQLite (with FTS4) for the search-index SQL tests; test-only, not packaged.
    testImplementation(libs.sqlite.jdbc)
    // Android ships org.json, but JVM tests only see stubs: the real one for BackupCodec tests.
    testImplementation(libs.org.json)
    testImplementation(libs.kotlinx.coroutines.test)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
