#pragma once

#include <filesystem>
#include <vector>

namespace webpbatch::batch_io {

std::vector<std::filesystem::path> collect_webp_files(const std::filesystem::path& root);

std::filesystem::path output_for(const std::filesystem::path& input_root,
                                 const std::filesystem::path& input_file,
                                 const std::filesystem::path& output_root);

} // namespace webpbatch::batch_io
