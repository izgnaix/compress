#include "tools.hpp"

#include "platform.hpp"

#include <system_error>

namespace fs = std::filesystem;

namespace webpbatch::tools {

fs::path find_cwebp() {
#if defined(_WIN32)
    constexpr const char* kName = "cwebp.exe";
#else
    constexpr const char* kName = "cwebp";
#endif

    const fs::path beside = platform::executable_dir() / kName;
    if (fs::exists(beside)) {
        return beside;
    }

    // repo default: cpp/webpbatch -> ../../libs/...
    const fs::path from_repo = platform::executable_dir()
        / ".." / ".." / "libs" / "libwebp-1.6.0-windows-x64" / "bin" / kName;
    std::error_code ec;
    const fs::path canonical = fs::weakly_canonical(from_repo, ec);
    if (!ec && fs::exists(canonical)) {
        return canonical;
    }

    return fs::path(kName);
}

} // namespace webpbatch::tools
