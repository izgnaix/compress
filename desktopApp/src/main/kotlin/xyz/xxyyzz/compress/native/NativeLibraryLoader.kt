package xyz.xxyyzz.compress.native

import java.io.File

class NativeLibraryLoader(
    private val libraryName: String = "compress_jni",
) {
    fun load() {
        val mapped = System.mapLibraryName(libraryName)
        val candidates = discoverLibraryFiles(mapped)
        val existing = candidates.firstOrNull { it.isFile }
        if (existing != null) {
            System.load(existing.absolutePath)
            return
        }

        try {
            System.loadLibrary(libraryName)
        } catch (error: UnsatisfiedLinkError) {
            val searched = candidates.joinToString(prefix = "[", postfix = "]") { it.absolutePath }
            throw UnsatisfiedLinkError(
                "Failed to load $mapped. Searched absolute paths: $searched. " +
                    "Also tried System.loadLibrary(\"$libraryName\") via java.library.path=" +
                    System.getProperty("java.library.path") +
                    ". Build natives with: ./gradlew :desktopApp:buildNative. Cause: ${error.message}"
            )
        }
    }

    private fun discoverLibraryFiles(mapped: String): List<File> {
        val dirs = linkedSetOf<File>()

        System.getProperty("compress.jni.dir")
            ?.takeIf { it.isNotBlank() }
            ?.let { dirs += File(it) }
        // Packaged Compose apps put OS-specific resources here (compress_jni.dll).
        System.getProperty("compose.application.resources.dir")
            ?.takeIf { it.isNotBlank() }
            ?.let { resources ->
                val root = File(resources)
                dirs += root
                dirs += File(root, currentOsArch())
            }

        val osArch = currentOsArch()
        val anchors = buildList {
            System.getProperty("user.dir")?.let { add(File(it)) }
            runCatching {
                val url = NativeLibraryLoader::class.java.protectionDomain?.codeSource?.location
                    ?: return@runCatching
                add(File(url.toURI()).parentFile)
            }
        }.filterNotNull()

        for (anchor in anchors) {
            var dir: File? = anchor.absoluteFile
            repeat(8) {
                val current = dir ?: return@repeat
                dirs += File(current, "build/native/$osArch")
                dirs += File(current, "desktopApp/build/native/$osArch")
                dirs += File(current, "build/app-resources/$osArch")
                dirs += File(current, "desktopApp/build/app-resources/$osArch")
                dirs += File(current, "build/native/$osArch/Release")
                dirs += File(current, "desktopApp/build/native/$osArch/Release")
                dir = current.parentFile
            }
        }

        return dirs.map { File(it, mapped) }
    }

    private fun currentOsArch(): String {
        val os = System.getProperty("os.name").lowercase()
        val arch = System.getProperty("os.arch").lowercase()
        val archLabel = when {
            arch == "amd64" || arch == "x86_64" -> "x64"
            arch == "aarch64" || arch == "arm64" -> "arm64"
            else -> arch
        }
        return when {
            os.contains("win") -> "windows-$archLabel"
            os.contains("mac") -> "macos-$archLabel"
            else -> "linux-$archLabel"
        }
    }
}
