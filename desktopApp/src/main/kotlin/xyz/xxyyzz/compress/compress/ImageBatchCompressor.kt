package xyz.xxyyzz.compress.compress

import xyz.xxyyzz.compress.domain.BatchCompressResult
import xyz.xxyyzz.compress.domain.CompressOptions
import xyz.xxyyzz.compress.domain.CompressResult
import java.io.File

class ImageBatchCompressor(
    private val encoder: WebPEncoder = WebPEncoder(),
) {
    private val imageExtensions = setOf("png", "jpg", "jpeg", "bmp", "gif", "webp")

    fun compress(
        input: File,
        output: File,
        options: CompressOptions,
        onProgress: ((done: Int, total: Int, current: File) -> Unit)? = null,
    ): BatchCompressResult {
        require(input.exists()) { "输入路径不存在: ${input.absolutePath}" }

        if (input.isFile) {
            val outFile = when {
                output.isDirectory -> File(output, "${input.nameWithoutExtension}.webp")
                else -> ensureWebpFile(output, input)
            }
            onProgress?.invoke(1, 1, input)
            return BatchCompressResult(
                successes = listOf(encoder.encodeFile(input, outFile, options)),
                failures = emptyList(),
            )
        }

        require(input.isDirectory) { "输入既不是文件也不是目录: ${input.absolutePath}" }
        require(!output.exists() || output.isDirectory) {
            "文件夹输入时，输出路径必须是目录: ${output.absolutePath}"
        }
        output.mkdirs()

        val images = collectImages(input)
        require(images.isNotEmpty()) { "目录下未找到可压缩图片: ${input.absolutePath}" }

        val successes = mutableListOf<CompressResult>()
        val failures = mutableListOf<Pair<File, String>>()
        images.forEachIndexed { index, file ->
            onProgress?.invoke(index + 1, images.size, file)
            val relative = file.relativeTo(input)
            val targetDir = relative.parentFile?.let { File(output, it.path) } ?: output
            val outFile = File(targetDir, "${file.nameWithoutExtension}.webp")
            runCatching {
                successes += encoder.encodeFile(file, outFile, options)
            }.onFailure { error ->
                failures += file to (error.message ?: error.toString())
            }
        }
        return BatchCompressResult(successes = successes, failures = failures)
    }

    fun collectImages(root: File): List<File> =
        root.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in imageExtensions }
            .sortedBy { it.path }
            .toList()

    private fun ensureWebpFile(output: File, input: File): File {
        return if (output.extension.equals("webp", ignoreCase = true)) {
            output
        } else {
            File(
                output.parentFile ?: File("."),
                "${output.nameWithoutExtension.ifBlank { input.nameWithoutExtension }}.webp",
            )
        }
    }
}
