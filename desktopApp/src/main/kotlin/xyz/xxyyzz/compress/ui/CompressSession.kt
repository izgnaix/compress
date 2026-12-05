package xyz.xxyyzz.compress.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xyz.xxyyzz.compress.compress.ImageBatchCompressor
import xyz.xxyyzz.compress.domain.BatchCompressResult
import xyz.xxyyzz.compress.domain.CompressOptions
import java.io.File

class CompressSession {
    // Construct compressor (and load JNI) only when the user starts compressing.
    private val batchCompressor by lazy { ImageBatchCompressor() }
    var inputPath by mutableStateOf("")
        private set
    var outputPath by mutableStateOf("")
    var quality by mutableFloatStateOf(95f)
    var lossless by mutableStateOf(false)
    var preserveIcc by mutableStateOf(true)
    private var lossyQuality = 95f
    var busy by mutableStateOf(false)
        private set
    var status by mutableStateOf("可选择单个图片或文件夹，批量压缩为 WebP（JNI + libwebp）")
        private set

    var showOpenFileDialog by mutableStateOf(false)
    var showOpenFolderDialog by mutableStateOf(false)
    var showSaveFileDialog by mutableStateOf(false)
    var showSaveFolderDialog by mutableStateOf(false)

    val inputIsDirectory: Boolean
        get() = OutputPathResolver.isDirectoryInput(inputPath)

    fun updateInputPath(path: String) {
        inputPath = path
        outputPath = OutputPathResolver.defaultOutputPath(path)
    }

    fun updateLossless(enabled: Boolean) {
        if (enabled == lossless) return
        if (enabled) {
            lossyQuality = quality
            quality = 100f
        } else {
            quality = lossyQuality
        }
        lossless = enabled
    }

    fun onOpenFileSelected(file: File?) {
        showOpenFileDialog = false
        if (file != null) {
            updateInputPath(file.absolutePath)
        }
    }

    fun onOpenFolderSelected(dir: File?) {
        showOpenFolderDialog = false
        if (dir != null) {
            updateInputPath(dir.absolutePath)
        }
    }

    fun onSaveFileSelected(file: File?) {
        showSaveFileDialog = false
        if (file != null) {
            outputPath = if (file.extension.equals("webp", ignoreCase = true)) {
                file.absolutePath
            } else {
                File(file.parentFile, "${file.name}.webp").absolutePath
            }
        }
    }

    fun onSaveFolderSelected(dir: File?) {
        showSaveFolderDialog = false
        if (dir != null) {
            outputPath = dir.absolutePath
        }
    }

    fun requestSaveTarget() {
        if (inputIsDirectory) {
            showSaveFolderDialog = true
        } else {
            showSaveFileDialog = true
        }
    }

    fun startCompress(scope: CoroutineScope) {
        if (busy || inputPath.isBlank()) return
        val input = File(inputPath)
        val output = File(outputPath.ifBlank { OutputPathResolver.defaultOutputPath(inputPath) })
        val options = CompressOptions(
            quality = quality,
            lossless = lossless,
            preserveIcc = preserveIcc,
        )

        busy = true
        status = "压缩中…"
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    batchCompressor.compress(input, output, options)
                }
            }
            busy = false
            status = result.fold(
                onSuccess = { formatBatchStatus(it, output, preserveIcc) },
                onFailure = { "失败: ${it.message}" },
            )
        }
    }

    private fun formatBatchStatus(
        batch: BatchCompressResult,
        output: File,
        preserveIcc: Boolean,
    ): String = buildString {
        append("完成: ${batch.successes.size} 成功")
        if (batch.failures.isNotEmpty()) {
            append(", ${batch.failures.size} 失败")
        }
        if (preserveIcc) {
            append(", 保留 ICC: ${batch.preservedIccCount}")
        }
        append('\n')
        append(
            "${OutputPathResolver.formatSize(batch.inputBytes)} → " +
                "${OutputPathResolver.formatSize(batch.outputBytes)} " +
                "(${"%.1f".format(batch.ratioPercent)}%)",
        )
        if (batch.successes.size == 1) {
            append('\n')
            append(batch.successes.first().outputFile.absolutePath)
        } else if (batch.successes.isNotEmpty()) {
            append('\n')
            append(output.absolutePath)
        }
        if (batch.failures.isNotEmpty()) {
            append("\n失败示例: ")
            append(batch.failures.first().first.name)
            append(" — ")
            append(batch.failures.first().second)
        }
    }
}
