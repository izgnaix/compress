package xyz.xxyyzz.compress.compress

import xyz.xxyyzz.compress.native.NativeBridge
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

class ImageDecoder {
    // Avoid default-arg NativeBridge: that loads the DLL during UI construction.
    private val nativeBridge by lazy { NativeBridge }

    fun decode(input: File): RgbaImage {
        if (input.extension.equals("webp", ignoreCase = true)) {
            val outSize = IntArray(2)
            val rgba = nativeBridge.decodeWebp(input.readBytes(), outSize)
            return RgbaImage(width = outSize[0], height = outSize[1], rgba = rgba)
        }

        val image = ImageIO.read(input)
            ?: error("无法解码图片（请使用 PNG/JPEG/BMP/GIF/WebP）: ${input.name}")
        val rgbaImage = ensureRgba(image)
        return RgbaImage(
            width = rgbaImage.width,
            height = rgbaImage.height,
            rgba = extractRgba(rgbaImage),
        )
    }

    private fun ensureRgba(image: BufferedImage): BufferedImage {
        if (image.type == BufferedImage.TYPE_INT_ARGB || image.type == BufferedImage.TYPE_4BYTE_ABGR) {
            return image
        }
        val converted = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_ARGB)
        val g = converted.createGraphics()
        g.drawImage(image, 0, 0, null)
        g.dispose()
        return converted
    }

    private fun extractRgba(image: BufferedImage): ByteArray {
        val width = image.width
        val height = image.height
        val rgba = ByteArray(width * height * 4)
        var i = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                val argb = image.getRGB(x, y)
                rgba[i++] = ((argb ushr 16) and 0xff).toByte() // R
                rgba[i++] = ((argb ushr 8) and 0xff).toByte()  // G
                rgba[i++] = (argb and 0xff).toByte()           // B
                rgba[i++] = ((argb ushr 24) and 0xff).toByte() // A
            }
        }
        return rgba
    }
}
