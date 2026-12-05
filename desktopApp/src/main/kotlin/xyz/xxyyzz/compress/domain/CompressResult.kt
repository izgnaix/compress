package xyz.xxyyzz.compress.domain

import java.io.File

data class CompressResult(
    val inputFile: File,
    val outputFile: File,
    val inputBytes: Long,
    val outputBytes: Long,
    val width: Int,
    val height: Int,
    val preservedIcc: Boolean,
) {
    val ratioPercent: Double
        get() = if (inputBytes <= 0L) 0.0 else outputBytes * 100.0 / inputBytes
}

data class BatchCompressResult(
    val successes: List<CompressResult>,
    val failures: List<Pair<File, String>>,
) {
    val inputBytes: Long get() = successes.sumOf { it.inputBytes }
    val outputBytes: Long get() = successes.sumOf { it.outputBytes }
    val ratioPercent: Double
        get() = if (inputBytes <= 0L) 0.0 else outputBytes * 100.0 / inputBytes
    val preservedIccCount: Int get() = successes.count { it.preservedIcc }
}
