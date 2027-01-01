import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)

    implementation(libs.opencv)
}

val appAbis = listOf("arm64-v8a", "armeabi-v7a", "x86_64")

// The script skips what is already built.
val buildTesseractAndroid = tasks.register<Exec>("buildTesseractAndroid") {
    environment("ANDROID_NDK", androidComponents.sdkComponents.ndkDirectory.get().asFile.path)
    commandLine(listOf(rootProject.file("scripts/build-tesseract.sh").path) + appAbis)
}
tasks.matching { it.name.startsWith("configureCMake") }.configureEach { dependsOn(buildTesseractAndroid) }

// Holds passwords, so git ignores it. Without it the release build is left unsigned.
val signingFile = rootProject.file("keystore.properties")

android {
    namespace = "io.github.chayanforyou.scanner"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "io.github.chayanforyou.scanner"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0.0"
        externalNativeBuild {
            cmake {
                arguments += "-DANDROID_STL=c++_shared"
                cppFlags += "-std=c++17"
            }
        }
        ndk {
            abiFilters += appAbis
        }
    }
    // Built here because the multiplatform library plugin has no CMake support. The sources live in :shared.
    externalNativeBuild {
        cmake {
            path = file("../shared/src/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    packaging {
        // OpenCV's AAR and our own library ship the same NDK runtime.
        jniLibs.pickFirsts += "**/libc++_shared.so"
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        if (signingFile.exists()) {
            val signing = Properties().apply { signingFile.inputStream().use { load(it) } }
            create("release") {
                storeFile = file(signing.getProperty("storeFile"))
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        prefab = true
    }
}

base {
    archivesName = "OpenScanner-${android.defaultConfig.versionName}"
}
