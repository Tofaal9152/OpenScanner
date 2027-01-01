import org.gradle.process.ExecOperations
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.TestExecutable
import javax.inject.Inject

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

val openCvIos = rootProject.layout.projectDirectory.dir("third_party/opencv-ios")

// Does nothing once the right version is in place.
val fetchOpenCvIos = tasks.register<Exec>("fetchOpenCvIos") {
    val stamp = openCvIos.file("VERSION").asFile
    val wanted = libs.versions.opencv.get()
    onlyIf("OpenCV $wanted for iOS is missing") { !stamp.exists() || stamp.readText().trim() != wanted }
    commandLine(rootProject.file("scripts/fetch-opencv-ios.sh").path)
}

val tesseract = rootProject.layout.projectDirectory.dir("third_party/tesseract")

// The script skips what is already built.
val buildTesseractIos = tasks.register<Exec>("buildTesseractIos") {
    commandLine(rootProject.file("scripts/build-tesseract.sh").path, "iphoneos", "iphonesimulator")
}

val fetchTextData = tasks.register<Exec>("fetchTextData") {
    commandLine(rootProject.file("scripts/fetch-text-data.sh").path)
    outputs.dir(rootProject.layout.projectDirectory.dir("third_party/text-data"))
}

compose.resources {
    packageOfResClass = "io.github.chayanforyou.rescanner.resources"
    customDirectory("commonMain", fetchTextData.map { rootProject.layout.projectDirectory.dir("third_party/text-data") })
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
    mapOf(iosArm64() to "iphoneos", iosSimulatorArm64() to "iphonesimulator").forEach { (iosTarget, sdkName) ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }

        val coreDir = layout.buildDirectory.dir("scan-core/$sdkName")
        val buildCore = tasks.register<BuildScanCoreTask>("buildScanCore${iosTarget.name.replaceFirstChar(Char::uppercase)}") {
            dependsOn(fetchOpenCvIos, buildTesseractIos)
            sdk.set(sdkName)
            openCvVersion.set(libs.versions.opencv)
            openCvDir.set(openCvIos.dir(sdkName))
            tesseractDir.set(tesseract.dir(sdkName))
            sources.from(listOf("scan_core.cpp", "scan_core.h", "text_reader.cpp", "text_reader.h", "rescanner_c.cpp", "rescanner_c.h").map { "src/cpp/$it" })
            outputDir.set(coreDir)
        }
        val interop = iosTarget.compilations.getByName("main").cinterops.create("rescannerCore") {
            definitionFile.set(file("src/cpp/rescannerCore.def"))
            includeDirs(file("src/cpp"))
            extraOpts("-libraryPath", coreDir.get().asFile.path, "-libraryPath", tesseract.dir("$sdkName/lib").asFile.path)
        }
        tasks.named(interop.interopProcessingTaskName) { inputs.files(buildCore) }

        // Only for the tests. The app links these through iosApp/Configuration/Config.xcconfig.
        iosTarget.binaries.withType<TestExecutable>().configureEach {
            linkerOpts("-F${openCvIos.dir(sdkName).asFile.path}", "-framework", "opencv2", "-lc++")
            listOf("Accelerate", "AVFoundation", "CoreImage", "CoreMedia", "CoreVideo").forEach { linkerOpts("-framework", it) }
        }
    }
    android {
        namespace = "io.github.chayanforyou.rescanner.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        androidMain.dependencies {
            implementation(libs.koin.android)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.exifinterface)
            implementation(libs.androidx.camera.camera2)
            implementation(libs.androidx.camera.lifecycle)
            implementation(libs.androidx.camera.view)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
        }
        commonMain.dependencies {
            implementation(libs.coroutines.core)
            implementation(libs.datetime)
            implementation(libs.okio)
            implementation(libs.room.runtime)
            implementation(libs.sqlite.bundled)
            implementation(libs.coil.compose)
            implementation(libs.koin.core)
            implementation(libs.koin.composeViewmodel)
            implementation(libs.navigation.compose)
            implementation(libs.serialization.core)
            implementation(libs.serialization.json)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.coroutines.test)
            implementation(libs.okio.fakefilesystem)
        }
        // Room's SQLite is native code, so these tests need a device or a simulator.
        iosTest {
            kotlin.srcDir("src/databaseTest/kotlin")
        }
        getByName("androidDeviceTest") {
            kotlin.srcDir("src/databaseTest/kotlin")
            dependencies {
                implementation(libs.androidx.testRunner)
            }
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
    listOf("kspAndroid", "kspIosArm64", "kspIosSimulatorArm64").forEach { add(it, libs.room.compiler) }
}

// Commit these: they are what a later version writes its migration against.
room3 {
    schemaDirectory("$projectDir/schemas")
}

/** Compiles the shared C++ scan core into librescanner_core.a for one iOS SDK. OpenCV itself is linked by the app. */
@CacheableTask
abstract class BuildScanCoreTask @Inject constructor(private val exec: ExecOperations) : DefaultTask() {
    /** .cpp files are compiled; headers are listed so a change to one triggers a rebuild. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    /** iphoneos or iphonesimulator. */
    @get:Input
    abstract val sdk: Property<String>

    @get:Input
    abstract val openCvVersion: Property<String>

    /** Folder holding opencv2.framework; its content is fixed by [openCvVersion]. */
    @get:Internal
    abstract val openCvDir: DirectoryProperty

    /** Holds lib and include for this SDK. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val tesseractDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun build() {
        val out = outputDir.get().asFile.apply { deleteRecursively(); mkdirs() }
        val suffix = if (sdk.get() == "iphonesimulator") "-simulator" else ""
        val cpp = sources.files.filter { it.extension == "cpp" }
        val includes = sources.files.filter { it.extension == "h" }.map { "-I${it.parent}" }.distinct() + "-I${tesseractDir.get().asFile.path}/include"
        val objects = cpp.map { file ->
            out.resolve("${file.nameWithoutExtension}.o").also { obj ->
                exec.exec {
                    commandLine(
                        listOf("xcrun", "--sdk", sdk.get(), "clang++", "-target", "arm64-apple-ios15.0$suffix") +
                            listOf("-std=c++17", "-O2", "-Wall", "-Wextra", "-F", openCvDir.get().asFile.path) +
                            includes + listOf("-c", file.path, "-o", obj.path),
                    )
                }
            }
        }
        exec.exec {
            commandLine(
                listOf("xcrun", "--sdk", sdk.get(), "libtool", "-static", "-o", out.resolve("librescanner_core.a").path) +
                    objects.map { it.path },
            )
        }
    }
}
