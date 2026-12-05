#include "batch_io.hpp"

#include <algorithm>
#include <cctype>
#include <string>
#include <system_error>

namespace fs = std::filesystem;

namespace webpbatch::batch_io {
namespace {

bool is_webp(const fs::path& p) {
    std::string ext = p.extension().string();
    std::transform(ext.begin(), ext.end(), ext.begin(),
                   [](unsigned char c) { return static_cast<char>(std::tolower(c)); });
    return ext == ".webp";
}

} // namespace

std::vector<fs::path> collect_webp_files(const fs::path& root) {
    std::vector<fs::path> files;
    std::error_code ec;
    for (fs::recursive_directory_iterator it(
             root, fs::directory_options::skip_permission_denied, ec),
         end;
         it != end; it.increment(ec)) {
        if (ec) {
            ec.clear();
            continue;
        }
        if (!it->is_regular_file()) {
            continue;
        }
        if (is_webp(it->path())) {
            files.push_back(it->path());
        }
    }
    std::sort(files.begin(), files.end());
    return files;
}

fs::path output_for(const fs::path& input_root, const fs::path& input_file, const fs::path& output_root) {
    fs::path out = output_root / fs::relative(input_file, input_root);
    out.replace_extension(".webp");
    return out;
}

} // namespace webpbatch::batch_io
