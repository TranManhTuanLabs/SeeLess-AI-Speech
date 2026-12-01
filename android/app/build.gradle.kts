plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
}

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

// DIAGNOSTIC tạm thời (xóa sau khi biết kết quả): in FILE thật trên compile classpath của :app.
// Chạy trong afterEvaluate vì task compileDebugKotlin chỉ tồn tại sau khi variant được tạo.
// Toàn bộ hook nằm trong try/catch nên không bao giờ làm hỏng build.
afterEvaluate {
    tasks.named("compileDebugKotlin") {
        doFirst {
            try {
                val config = project.configurations.getByName("debugCompileClasspath")
                var total = 0
                // View 1: classes.jar của các AAR; View 2: các JAR thường.
                listOf("android-classes-jar" to "aar-classes", "jar" to "jar").forEach { (type, label) ->
                    try {
                        val view = config.incoming.artifactView { viewConfig ->
                            viewConfig.attributes { attrs ->
                                attrs.attribute(org.gradle.api.attributes.Attribute.of("artifactType", String::class.java), type)
                            }
                        }
                        val artifacts = view.artifacts.sortedBy { it.id.componentIdentifier.displayName }
                        artifacts.forEach { art ->
                            total++
                            val id = art.id.componentIdentifier
                            println("DIAG-FILES: [$label] $id file=${art.file.absolutePath}")
                            // Kiểm tra class ViewTree* có thật trong file này không (chỉ lifecycle/savedstate).
                            val name = id.displayName
                            if (name.contains("lifecycle") || name.contains("savedstate")) {
                                try {
                                    val zip = java.util.zip.ZipFile(art.file)
                                    listOf(
                                        "androidx/lifecycle/ViewTreeLifecycleOwner.class" to "ViewTreeLifecycleOwner",
                                        "androidx/lifecycle/ViewTreeViewModelStoreOwner.class" to "ViewTreeViewModelStoreOwner",
                                        "androidx/savedstate/ViewTreeSavedStateRegistryOwner.class" to "ViewTreeSavedStateRegistryOwner"
                                    ).forEach { (entry, short) ->
                                        println("DIAG-FILES: [$label] $id has $short=${zip.getEntry(entry) != null}")
                                    }
                                    zip.close()
                                } catch (e: Exception) {
                                    println("DIAG-FILES: [$label] $id zip-check failed: ${e.message}")
                                }
                            }
                        }
                    } catch (e: Exception) {
                        println("DIAG-FILES-ERROR: view $type failed: ${e.message}")
                    }
                }
                println("DIAG-FILES-TOTAL: $total artifacts on debugCompileClasspath")
            } catch (e: Exception) {
                println("DIAG-FILES-ERROR: ${e.message}")
            }
        }
    }
}
