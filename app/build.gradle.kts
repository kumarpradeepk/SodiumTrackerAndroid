import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val pinchLocalProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun localConfig(name: String, defaultValue: String = ""): String =
    (pinchLocalProperties.getProperty(name) ?: defaultValue)
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")

android {
    namespace = "com.kabi.sodium.tracker"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.kabi.sodium.tracker"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.1"

        // Optional HTTPS proxy that keeps FatSecret credentials off-device.
        buildConfigField(
            "String",
            "FATSECRET_PROXY_URL",
            "\"${localConfig("FATSECRET_PROXY_URL", "https://sodium-tracker-api.vercel.app/v1")}\"",
        )
        buildConfigField("String", "PINCH_PROXY_API_KEY", "\"${localConfig("PINCH_PROXY_API_KEY")}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.google.play.billing)
    implementation("com.google.android.play:review:2.0.2")
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
