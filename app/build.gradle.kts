import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// Upload key for Google Play. The key and its passwords stay out of the repository: the path of
// a properties file (storeFile, storePassword, keyAlias, keyPassword) goes in the
// "cmt.signing" property of ~/.gradle/gradle.properties. Without it, release builds are unsigned.
// Android Studio's "Generate Signed App Bundle" works too and needs none of this.
val signingFile = providers.gradleProperty("cmt.signing").orNull?.let { file(it) }?.takeIf { it.exists() }

android {
    namespace = "com.cmt.app"
    compileSdk = 36

    defaultConfig {
        // The app's permanent identity on Google Play. The code package (namespace) stays com.cmt.app.
        applicationId = "com.lon3wolf2k.cmt"
        minSdk = 26
        targetSdk = 36
        versionCode = 5
        versionName = "0.4"

        // Site that runs the Race Series Manager plugin (1.31 or newer).
        buildConfigField("String", "SITE_URL", "\"https://corfumountaintrail.com\"")
        // Free online map style (OpenFreeMap, no API key).
        buildConfigField("String", "ONLINE_STYLE_URL", "\"https://tiles.openfreemap.org/styles/liberty\"")
        buildConfigField("String", "ONLINE_STYLE_URL_DARK", "\"https://tiles.openfreemap.org/styles/dark\"")
        // Same address as the privacy policy field in Play Console.
        buildConfigField("String", "PRIVACY_URL", "\"https://lon3wolf2k.github.io/cmt-privacy/\"")
    }

    signingConfigs {
        if (signingFile != null) {
            create("upload") {
                val props = Properties().apply { signingFile.inputStream().use { load(it) } }
                storeFile = file(props.getProperty("storeFile"))
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("upload")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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

    androidResources {
        generateLocaleConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.08.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.2")
    implementation("androidx.navigation:navigation-compose:2.9.3")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")

    implementation("org.maplibre.gl:android-sdk:13.8.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
