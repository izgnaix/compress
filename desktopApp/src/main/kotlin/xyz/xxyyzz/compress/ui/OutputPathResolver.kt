package xyz.xxyyzz.compress.ui

import java.io.File

object OutputPathResolver {
    fun defaultOutputPath(inputPath: String): String {
        if (inputPath.isBlank()) return ""
        val input = File(inputPath)
        return if (input.isDirectory || (!input.exists() && !inputPath.contains('.'))) {
            File(input.parentFile ?: File("."), "${input.name}_webp").absolutePath
        } else {
            val parent = input.parent ?: "."
            val base = input.nameWithoutExtension.ifBlank { input.name }
            File(parent, "$base.webp").absolutePath
        }
    }

    fun isDirectoryInput(inputPath: String): Boolean =
        inputPath.isNotBlank() &&
            File(inputPath).let { it.isDirectory || (!it.exists() && !inputPath.contains('.')) }

    fun formatSize(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
        else -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
    }
}
