plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
}

// Single source for the display version: leading X.Y.Z of versionName.
val appVersionName = "0.9.12-FreePlan-Stable-Release-OK"

// Gói lifecycle thường là vỏ KMP rỗng: thay bằng gói -android thật cho mọi đường dẫn.
configurations.all {
    resolutionStrategy.dependencySubstitution {
        substitute(module("androidx.lifecycle:lifecycle-runtime")).using(module("androidx.lifecycle:lifecycle-runtime-android:2.8.7"))
        substitute(module("androidx.lifecycle:lifecycle-viewmodel")).using(module("androidx.lifecycle:lifecycle-viewmodel-android:2.8.7"))
    }
}

android {
    namespace = "com.seeless.ai.speech"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.seeless.ai.speech"
        minSdk = 26
        targetSdk = 35
        versionCode = 40
        versionName = appVersionName
        // Display version ("0.9.12 (Build 102)"): short version + CI
        // build number. GITHUB_RUN_NUMBER exists on the runner; local
        // builds fall back to "local". No workflow change needed.
        buildConfigField("String", "SHORT_VERSION", "\"${appVersionName.substringBefore("-")}\"")
        buildConfigField("String", "CI_BUILD_NUMBER", "\"${System.getenv("GITHUB_RUN_NUMBER") ?: "local"}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":common"))
    implementation(project(":capture"))
    implementation(project(":overlay"))
    implementation(project(":playback"))
    implementation(project(":providers-api"))
    implementation(project(":providers-android"))
    implementation(project(":providers-local"))
    implementation(project(":providers-cloud"))
    implementation(project(":ai"))
    implementation(project(":reader"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // Lite overlay needs the ViewTree* classes: they live in the
    // -android artifacts — the plain ones are empty KMP shells.
    implementation(libs.androidx.lifecycle.runtime.android)
    implementation(libs.androidx.lifecycle.viewmodel.android)
    implementation(libs.androidx.savedstate)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation("androidx.compose.material:material-icons-extended")
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation("junit:junit:4.13.2")
    // InstantTaskExecutorRule: LifecycleRegistry needs a main thread,
    // which plain JVM unit tests don't have (Looper is a stub).
    testImplementation("androidx.arch.core:core-testing:2.2.0")
}
