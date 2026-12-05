package xyz.xxyyzz.compress.compress

class RgbaImage(
    val width: Int,
    val height: Int,
    val rgba: ByteArray,
) {
    val stride: Int get() = width * 4
}
