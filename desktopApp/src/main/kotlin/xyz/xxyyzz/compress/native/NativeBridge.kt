package xyz.xxyyzz.compress.native

/**
 * JNI bridge to the compress_jni shared library (libwebp).
 */
object NativeBridge {
    init {
        NativeLibraryLoader().load()
    }

    external fun nativePing(): String

    external fun encodeWebp(
        rgba: ByteArray,
        width: Int,
        height: Int,
        stride: Int,
        quality: Float,
        lossless: Boolean,
        iccProfile: ByteArray?,
    ): ByteArray

    /**
     * Decode WebP bytes to tightly packed RGBA.
     * @param outSize length >= 2, filled with [width, height]
     */
    external fun decodeWebp(webp: ByteArray, outSize: IntArray): ByteArray

    /** Extract ICCP from WebP; null if absent. */
    external fun extractWebpIcc(webp: ByteArray): ByteArray?
}
