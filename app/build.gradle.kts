plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.intellinote.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ynr.intellinote"
        minSdk = 26
        targetSdk = 36
        // CI passes these from the git tag (v0.1.0-beta.2 → 0.1.0-beta.2) and the run number.
        versionCode = providers.gradleProperty("versionCode").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("versionName").orNull ?: "0.0-beta"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        // Release signing is read from environment variables / gradle properties so no secrets live in git.
        create("release") {
            val storePath = providers.gradleProperty("INTELLINOTE_STORE_FILE").orNull
                ?: System.getenv("INTELLINOTE_STORE_FILE")
            if (storePath != null) {
                storeFile = file(storePath)
                storePassword = providers.gradleProperty("INTELLINOTE_STORE_PASSWORD").orNull
                    ?: System.getenv("INTELLINOTE_STORE_PASSWORD")
                keyAlias = providers.gradleProperty("INTELLINOTE_KEY_ALIAS").orNull
                    ?: System.getenv("INTELLINOTE_KEY_ALIAS")
                keyPassword = providers.gradleProperty("INTELLINOTE_KEY_PASSWORD").orNull
                    ?: System.getenv("INTELLINOTE_KEY_PASSWORD")
            }
        }
    }

    // Only direct-distribution APKs may install updates outside Google Play.
    val githubUpdates = providers.gradleProperty("githubUpdates").orNull == "true"
    sourceSets.getByName("debug").manifest.srcFile("src/github/AndroidManifest.xml")
    if (githubUpdates) {
        sourceSets.getByName("release").manifest.srcFile("src/github/AndroidManifest.xml")
    }

    buildTypes {
        release {
            buildConfigField("boolean", "GITHUB_UPDATES", githubUpdates.toString())
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val release = signingConfigs.getByName("release")
            signingConfig = if (release.storeFile != null) release else signingConfigs.getByName("debug")
        }
        debug {
            buildConfigField("boolean", "GITHUB_UPDATES", "true")
            applicationIdSuffix = ".debug"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                // Optional: point Robolectric at pre-downloaded android-all jars (offline CI).
                val dir = System.getenv("ROBOLECTRIC_DEPS_DIR")
                if (dir != null) {
                    test.systemProperty("robolectric.offline", "true")
                    test.systemProperty("robolectric.dependency.dir", dir)
                }
            }
        }
    }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":engine"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.haze)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
