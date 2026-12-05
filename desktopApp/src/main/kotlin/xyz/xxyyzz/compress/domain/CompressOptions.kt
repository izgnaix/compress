package xyz.xxyyzz.compress.domain

data class CompressOptions(
    val quality: Float = 95f,
    val lossless: Boolean = false,
    val preserveIcc: Boolean = false,
)
