#pragma once

#include <filesystem>
#include <vector>

namespace webpbatch::cli {

struct ParsedArgs {
    std::vector<std::filesystem::path> options; // everything except input and -o
    std::filesystem::path input;
    std::filesystem::path output;
    bool has_output = false;
};

ParsedArgs parse(const std::vector<std::filesystem::path>& args);
void print_usage();

} // namespace webpbatch::cli
