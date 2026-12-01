plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
}

android {
    namespace = "com.seeless.ai.speech"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.seeless.ai.speech"
        minSdk = 26
        targetSdk = 35
        versionCode = 40
        versionName = "0.9.12-FreePlan-Stable-Release-OK"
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
}

// DIAGNOSTIC tạm thời (xóa sau khi biết kết quả): in đồ thị dependency của :app.
// Chạy trong afterEvaluate vì task compileDebugKotlin chỉ tồn tại sau khi variant được tạo.
afterEvaluate {
    tasks.named("compileDebugKotlin") {
        doFirst {
            // Chỉ in tên module + version, không resolve file (tránh lỗi ambiguity).
            val result = project.configurations.getByName("debugCompileClasspath")
                .incoming.resolutionResult
            result.allComponents.forEach { comp ->
                val id = comp.moduleVersion
                if (id != null && (id.group.contains("lifecycle") || id.name.contains("savedstate"))) {
                    println("DIAG-CP: ${id.group}:${id.name}:${id.version}")
                }
            }
            println("DIAG-CP-TOTAL: ${result.allComponents.size} components on debugCompileClasspath")
        }
    }
}
