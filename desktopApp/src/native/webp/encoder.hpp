#pragma once

#include <cstdint>
#include <string>
#include <vector>

namespace compress::webp {

struct EncodeRequest {
    const uint8_t* rgba = nullptr;
    int width = 0;
    int height = 0;
    int stride = 0;
    float quality = 80.0f;
    bool lossless = false;
};

class Encoder {
public:
    // Returns empty vector and sets error_message on failure.
    std::vector<uint8_t> encode(const EncodeRequest& request, std::string& error_message) const;
};

} // namespace compress::webp
