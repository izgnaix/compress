package xyz.xxyyzz.compress.compress

import xyz.xxyyzz.compress.domain.CompressOptions
import xyz.xxyyzz.compress.domain.CompressResult
import xyz.xxyyzz.compress.icc.IccProfileExtractor
import xyz.xxyyzz.compress.native.NativeBridge
import java.io.File

class WebPEncoder(
    private val decoder: ImageDecoder = ImageDecoder(),
    private val iccExtractor: IccProfileExtractor = IccProfileExtractor(),
) {
    private val nativeBridge by lazy { NativeBridge }

    fun encodeFile(
        input: File,
        output: File,
        options: CompressOptions,
    ): CompressResult {
        require(input.isFile) { "输入文件不存在: ${input.absolutePath}" }

        val decoded = decoder.decode(input)
        val icc = if (options.preserveIcc) iccExtractor.extract(input) else null
        val encoded = nativeBridge.encodeWebp(
            rgba = decoded.rgba,
            width = decoded.width,
            height = decoded.height,
            stride = decoded.stride,
            quality = options.quality.coerceIn(0f, 100f),
            lossless = options.lossless,
            iccProfile = icc,
        )

        output.parentFile?.mkdirs()
        output.writeBytes(encoded)

        return CompressResult(
            inputFile = input,
            outputFile = output,
            inputBytes = input.length(),
            outputBytes = encoded.size.toLong(),
            width = decoded.width,
            height = decoded.height,
            preservedIcc = icc != null,
        )
    }
}
