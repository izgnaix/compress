#pragma once

#include <cstddef>
#include <cstdint>
#include <string>
#include <vector>

namespace compress::webp {

class IccMux {
public:
    // Mux image bitstream with ICCP chunk. Empty vector + error_message on failure.
    std::vector<uint8_t> mux(
        const uint8_t* image,
        size_t image_size,
        const uint8_t* icc,
        size_t icc_size,
        std::string& error_message) const;

    // Extract ICCP from a WebP bitstream. Empty if absent (not an error).
    std::vector<uint8_t> extract(const uint8_t* webp, size_t size) const;
};

} // namespace compress::webp
