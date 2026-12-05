import org.jetbrains.compose.desktop.application.dsl.AotMode
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.gradle.internal.os.OperatingSystem
import java.io.File

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.compose.material3)
    implementation(libs.compose.foundation)
    implementation(libs.compose.runtime)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

val nativeOsArch: String = run {
    val os = OperatingSystem.current()
    val arch = System.getProperty("os.arch").lowercase()
    val archLabel = when {
        arch == "amd64" || arch == "x86_64" -> "x64"
        arch == "aarch64" || arch == "arm64" -> "arm64"
        else -> arch
    }
    when {
        os.isWindows -> "windows-$archLabel"
        os.isMacOsX -> "macos-$archLabel"
        os.isLinux -> "linux-$archLabel"
        else -> error("Unsupported OS for JNI: ${os.name}")
    }
}

val nativeSourceDir = layout.projectDirectory.dir("src/native")
val nativeCmakeDir = layout.buildDirectory.dir("native-cmake")
val nativeLibDir = layout.buildDirectory.dir("native/$nativeOsArch")
val appResourcesDir = layout.buildDirectory.dir("app-resources")
val libwebpRoot = rootProject.layout.projectDirectory
    .dir("libs/libwebp-1.6.0-windows-x64")
    .asFile
    .absolutePath
    .replace('\\', '/')

val javaHomeForNative: String = (
    System.getenv("JAVA_HOME")
        ?: System.getProperty("java.home")
        ?: error("JAVA_HOME is not set; required to compile JNI headers")
    ).replace('\\', '/')

val cmakeExecutable: String = run {
    val fromProp = findProperty("cmake.path")?.toString()?.takeIf { it.isNotBlank() }
    if (fromProp != null) return@run fromProp

    val fromEnv = sequenceOf("CMAKE", "CMAKE_PATH")
        .mapNotNull { System.getenv(it)?.takeIf(String::isNotBlank) }
        .firstOrNull()
    if (fromEnv != null) return@run fromEnv

    val candidates = listOf(
        // Prefer VS-bundled cmake (knows newer VS generators).
        "F:/develop/visualstudio/community/Common7/IDE/CommonExtensions/Microsoft/CMake/CMake/bin/cmake.exe",
        "C:/Program Files/Microsoft Visual Studio/18/Community/Common7/IDE/CommonExtensions/Microsoft/CMake/CMake/bin/cmake.exe",
        "C:/Program Files/Microsoft Visual Studio/2022/Community/Common7/IDE/CommonExtensions/Microsoft/CMake/CMake/bin/cmake.exe",
        "F:/develop/CLion 2025.2.2/bin/cmake/win/x64/bin/cmake.exe",
        "C:/Program Files/CMake/bin/cmake.exe",
        "/usr/bin/cmake",
        "/usr/local/bin/cmake",
        "/Applications/CMake.app/Contents/bin/cmake",
    )
    candidates.firstOrNull { File(it).canExecute() || File(it).exists() }
        ?: error("cmake not found. Install CMake, add it to PATH, or pass -Pcmake.path=/path/to/cmake")
}

tasks.register<Exec>("configureNative") {
    group = "native"
    description = "Configure CMake for compress_jni"
    notCompatibleWithConfigurationCache("Invokes external cmake configure")

    val source = nativeSourceDir.asFile
    val build = nativeCmakeDir.get().asFile
    val out = nativeLibDir.get().asFile
    inputs.dir(source)
    outputs.dir(build)

    val args = mutableListOf(
        cmakeExecutable,
        "-S", source.absolutePath,
        "-B", build.absolutePath,
        "-DCMAKE_BUILD_TYPE=Release",
        "-DCOMPRESS_JNI_OUT_DIR=${out.absolutePath.replace('\\', '/')}",
        "-DJAVA_HOME=$javaHomeForNative",
        "-DLIBWEBP_ROOT=$libwebpRoot",
    )
    if (OperatingSystem.current().isWindows) {
        // Prefer newest VS generator available to the selected cmake.
        val vsGenerator = when {
            cmakeExecutable.contains("visualstudio", ignoreCase = true) ||
                cmakeExecutable.contains("Visual Studio", ignoreCase = true) ->
                "Visual Studio 18 2026"
            else -> "Visual Studio 17 2022"
        }
        args += listOf("-G", vsGenerator, "-A", "x64")
    }
    commandLine(args)

    doFirst {
        build.mkdirs()
        out.mkdirs()
    }
}

tasks.register<Exec>("buildNative") {
    group = "native"
    description = "Build compress_jni shared library"
    notCompatibleWithConfigurationCache("Invokes external cmake build")
    dependsOn("configureNative")

    val build = nativeCmakeDir.get().asFile
    val out = nativeLibDir.get().asFile
    inputs.dir(nativeSourceDir)
    outputs.dir(out)
    commandLine(
        cmakeExecutable,
        "--build", build.absolutePath,
        "--config", "Release",
    )
}

tasks.register<Sync>("syncNativeAppResources") {
    group = "native"
    description = "Copy JNI libs into Compose appResources layout"
    // Depends on cmake Exec tasks; also Sync eachFile/doFirst would capture script refs.
    notCompatibleWithConfigurationCache("Depends on native cmake Exec tasks")
    dependsOn("buildNative")

    val sourceLibDir = nativeLibDir
    val destRoot = appResourcesDir
    val osArch = nativeOsArch
    val commonDir = destRoot.map { it.dir("common").asFile }

    from(sourceLibDir) {
        include("**/*.dll", "**/*.so", "**/*.dylib")
        eachFile {
            path = name // flatten Release/Debug subdirs from multi-config generators
        }
        includeEmptyDirs = false
    }
    into(destRoot.map { it.dir(osArch) })
    doFirst {
        commonDir.get().mkdirs()
    }
}

compose.desktop {
    application {
        mainClass = "xyz.xxyyzz.compress.MainKt"
        // Do not bake absolute Windows paths into jvmArgs: backslashes break the
        // packaged .cfg (e.g. "\n" in "\native" splits into a bogus main-class arg).
        // Packaged apps load JNI via compose.application.resources.dir;
        // IDE/run use JavaExec systemProperty below.

        // AppCDS (JDK 21+): training run during packaging → faster .exe cold start.
        // Use :desktopApp:createReleaseDistributable (AOT is on the release build type).
        // AotPrebuild needs JDK 25; keep AppCdsPrebuild on current JDK 21.
        buildTypes.release.aot {
            mode = AotMode.AppCdsPrebuild
        }

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "xyz.xxyyzz.compress"
            packageVersion = "1.0.0"
            appResourcesRootDir.set(appResourcesDir)
        }
    }
}

tasks.matching { it.name == "prepareAppResources" }.configureEach {
    dependsOn("syncNativeAppResources")
}

tasks.matching { it.name == "run" || it.name.startsWith("hotRun") }.configureEach {
    dependsOn("buildNative")
}

tasks.matching {
    it.name.startsWith("package") ||
        it.name == "createDistributable" ||
        it.name == "createReleaseDistributable" ||
        it.name == "runDistributable" ||
        it.name == "runReleaseDistributable"
}.configureEach {
    dependsOn("syncNativeAppResources")
}

// IDE / JavaExec often ignore compose.desktop.jvmArgs; set props on the forked JVM.
tasks.withType<JavaExec>().configureEach {
    dependsOn("buildNative")
    val libDir = nativeLibDir.get().asFile.absolutePath
    systemProperty("compress.jni.dir", libDir)
    val previous = systemProperties["java.library.path"]?.toString()
        ?: System.getProperty("java.library.path").orEmpty()
    systemProperty(
        "java.library.path",
        if (previous.isBlank()) libDir else libDir + File.pathSeparator + previous,
    )
}
