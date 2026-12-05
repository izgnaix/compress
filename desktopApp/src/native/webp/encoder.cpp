#include "encoder.hpp"

#include <webp/encode.h>

namespace compress::webp {
namespace {

const char* encodeErrorMessage(WebPEncodingError code) {
    switch (code) {
        case VP8_ENC_ERROR_OUT_OF_MEMORY:
            return "WebPEncode failed: out of memory";
        case VP8_ENC_ERROR_BITSTREAM_OUT_OF_MEMORY:
            return "WebPEncode failed: bitstream out of memory";
        case VP8_ENC_ERROR_NULL_PARAMETER:
            return "WebPEncode failed: null parameter";
        case VP8_ENC_ERROR_INVALID_CONFIGURATION:
            return "WebPEncode failed: invalid configuration";
        case VP8_ENC_ERROR_BAD_DIMENSION:
            return "WebPEncode failed: bad dimension";
        default:
            return "WebPEncode failed";
    }
}

} // namespace

std::vector<uint8_t> Encoder::encode(const EncodeRequest& request, std::string& error_message) const {
    error_message.clear();
    if (request.rgba == nullptr) {
        error_message = "rgba is null";
        return {};
    }
    if (request.width <= 0 || request.height <= 0) {
        error_message = "invalid image size";
        return {};
    }
    if (request.stride < request.width * 4) {
        error_message = "stride must be >= width * 4";
        return {};
    }

    float q = request.quality;
    if (q < 0.0f) {
        q = 0.0f;
    } else if (q > 100.0f) {
        q = 100.0f;
    }

    WebPConfig config;
    if (!WebPConfigInit(&config)) {
        error_message = "WebPConfigInit failed (ABI mismatch?)";
        return {};
    }
    config.lossless = request.lossless ? 1 : 0;
    config.quality = q;
    config.method = request.lossless ? 6 : 4;

    if (!WebPValidateConfig(&config)) {
        error_message = "invalid WebPConfig";
        return {};
    }

    WebPPicture picture;
    if (!WebPPictureInit(&picture)) {
        error_message = "WebPPictureInit failed";
        return {};
    }
    picture.width = request.width;
    picture.height = request.height;
    picture.use_argb = 1;

    if (!WebPPictureImportRGBA(&picture, request.rgba, request.stride)) {
        WebPPictureFree(&picture);
        error_message = "WebPPictureImportRGBA failed";
        return {};
    }

    WebPMemoryWriter writer;
    WebPMemoryWriterInit(&writer);
    picture.writer = WebPMemoryWrite;
    picture.custom_ptr = &writer;

    const int ok = WebPEncode(&config, &picture);
    const WebPEncodingError encode_error = picture.error_code;
    WebPPictureFree(&picture);

    if (!ok || writer.mem == nullptr || writer.size == 0) {
        error_message = encodeErrorMessage(encode_error);
        WebPMemoryWriterClear(&writer);
        return {};
    }

    std::vector<uint8_t> out(writer.mem, writer.mem + writer.size);
    WebPMemoryWriterClear(&writer);
    return out;
}

} // namespace compress::webp
