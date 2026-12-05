#include "decoder.hpp"

#include <webp/decode.h>

namespace compress::webp {

DecodeResult Decoder::decode(const uint8_t* webp, size_t size, std::string& error_message) const {
    error_message.clear();
    DecodeResult result;
    if (webp == nullptr || size == 0) {
        error_message = "webp buffer is empty";
        return result;
    }

    int width = 0;
    int height = 0;
    uint8_t* rgba = WebPDecodeRGBA(webp, size, &width, &height);
    if (rgba == nullptr || width <= 0 || height <= 0) {
        error_message = "WebPDecodeRGBA failed";
        return result;
    }

    const size_t rgba_size = static_cast<size_t>(width) * static_cast<size_t>(height) * 4u;
    result.rgba.assign(rgba, rgba + rgba_size);
    result.width = width;
    result.height = height;
    WebPFree(rgba);
    return result;
}

} // namespace compress::webp
