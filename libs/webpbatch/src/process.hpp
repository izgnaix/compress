#pragma once

#include <filesystem>
#include <vector>

namespace webpbatch::process {

int run(const std::filesystem::path& exe, const std::vector<std::filesystem::path>& args);

} // namespace webpbatch::process
