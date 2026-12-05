#pragma once

#include <cstddef>
#include <cstdint>
#include <string>
#include <vector>

namespace compress::webp {

struct DecodeResult {
    std::vector<uint8_t> rgba;
    int width = 0;
    int height = 0;
};

class Decoder {
public:
    // Returns empty rgba and sets error_message on failure.
    DecodeResult decode(const uint8_t* webp, size_t size, std::string& error_message) const;
};

} // namespace compress::webp
