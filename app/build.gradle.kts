import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kover)
    alias(libs.plugins.ksp)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "com.esgi.sounddeck"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.esgi.sounddeck"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "String",
            "FREESOUND_API_KEY",
            "\"${localProperties.getProperty("FREESOUND_API_KEY", "")}\"",
        )
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.androidx.datastore.preferences)
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

kover {
    reports {
        filters {
            excludes {
                annotatedBy("androidx.compose.runtime.Composable", "androidx.compose.ui.tooling.preview.Preview")
                packages("com.esgi.sounddeck.ui.theme")
                classes(
                    "com.esgi.sounddeck.MainActivity",
                    "com.esgi.sounddeck.SoundDeckApplication",
                    "com.esgi.sounddeck.audio.ExoAudioPlayer",
                    "com.esgi.sounddeck.audio.MediaAudioRecorder",
                    "com.esgi.sounddeck.audio.MediaWaveformReader",
                    "com.esgi.sounddeck.audio.MediaAudioEditor*",
                    "com.esgi.sounddeck.data.DefaultAppContainer",
                    "com.esgi.sounddeck.data.file.ContentResolverSoundExporter",
                    "com.esgi.sounddeck.data.remote.FreesoundApiFactory*",
                    "com.esgi.sounddeck.data.local.SoundDeckDatabase*",
                    "com.esgi.sounddeck.data.local.SeedCallback",
                    "com.esgi.sounddeck.ui.permission.MicPermissionState",
                    "com.esgi.sounddeck.ui.permission.MicPermissionStateKt",
                    "*_Impl",
                    "*_Impl$*",
                    "*ComposableSingletons*",
                    "*.BuildConfig",
                )
            }
        }
    }
}
