#include "cli.hpp"

#include <iostream>
#include <stdexcept>
#include <string>
#include <string_view>

namespace fs = std::filesystem;

namespace webpbatch::cli {
namespace {

int option_value_count(std::string_view opt) {
    if (opt == "-s" || opt == "-qrange" || opt == "-resize") {
        return 2;
    }
    if (opt == "-crop") {
        return 4;
    }

    static constexpr std::string_view kOne[] = {
        "-q", "-alpha_q", "-preset", "-z", "-m", "-segments", "-size", "-psnr",
        "-sns", "-f", "-sharpness", "-partition_limit", "-pass", "-resize_mode",
        "-map", "-d", "-alpha_method", "-alpha_filter", "-blend_alpha",
        "-near_lossless", "-hint", "-metadata", "-pre",
    };
    for (const std::string_view o : kOne) {
        if (opt == o) {
            return 1;
        }
    }
    return 0;
}

} // namespace

ParsedArgs parse(const std::vector<fs::path>& args) {
    ParsedArgs parsed;
    for (size_t i = 0; i < args.size();) {
        const std::string a = args[i].string();
        if (a == "-o") {
            if (i + 1 >= args.size()) {
                throw std::invalid_argument("missing path after -o");
            }
            parsed.output = args[i + 1];
            parsed.has_output = true;
            i += 2;
            continue;
        }

        if (!a.empty() && a[0] == '-') {
            const int n = option_value_count(a);
            if (i + static_cast<size_t>(n) >= args.size()) {
                throw std::invalid_argument("not enough values for option: " + a);
            }
            for (int k = 0; k <= n; ++k) {
                parsed.options.push_back(args[i + static_cast<size_t>(k)]);
            }
            i += static_cast<size_t>(n) + 1;
            continue;
        }

        if (!parsed.input.empty()) {
            throw std::invalid_argument("only one input path is supported");
        }
        parsed.input = args[i];
        ++i;
    }
    return parsed;
}

void print_usage() {
    std::cerr
        << "Usage (same as cwebp; input can be file or directory):\n"
        << "  webpbatch [options] <input-file|input-dir> -o <output-file|output-dir>\n"
        << "\n"
        << "When input is a directory: recursively process all .webp files,\n"
        << "forwarding other arguments unchanged to cwebp.\n"
        << "Examples:\n"
        << "  webpbatch -lossless -z 9 -metadata icc -q 99 in.webp -o out/a.webp\n"
        << "  webpbatch -lossless -z 9 -metadata icc -q 99 input_dir -o output_dir\n";
}

} // namespace webpbatch::cli
