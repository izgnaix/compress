#include "app.hpp"

#include "batch_io.hpp"
#include "cli.hpp"
#include "process.hpp"
#include "tools.hpp"

#include <exception>
#include <iostream>
#include <system_error>
#include <utility>

namespace fs = std::filesystem;

namespace webpbatch::app {
namespace {

int run_single(const fs::path& cwebp, const std::vector<fs::path>& original_args) {
    return process::run(cwebp, original_args);
}

int run_directory(const fs::path& cwebp, const cli::ParsedArgs& parsed) {
    if (!parsed.has_output) {
        std::cerr << "directory input requires -o output directory\n";
        return 1;
    }

    std::error_code ec;
    fs::create_directories(parsed.output, ec);
    if (ec) {
        std::cerr << "cannot create output directory: " << parsed.output.string() << '\n';
        return 1;
    }

    const std::vector<fs::path> files = batch_io::collect_webp_files(parsed.input);
    if (files.empty()) {
        std::cerr << "no .webp files under: " << parsed.input.string() << '\n';
        return 1;
    }

    int failures = 0;
    for (const fs::path& file : files) {
        const fs::path out_file = batch_io::output_for(parsed.input, file, parsed.output);
        fs::create_directories(out_file.parent_path(), ec);

        std::vector<fs::path> cmd = parsed.options;
        cmd.push_back(file);
        cmd.emplace_back("-o");
        cmd.push_back(out_file);

        std::cout << "[webpbatch] " << file.string() << " -> " << out_file.string() << '\n';
        const int code = process::run(cwebp, cmd);
        if (code != 0) {
            std::cerr << "failed (" << code << "): " << file.string() << '\n';
            ++failures;
        }
    }

    std::cout << "done: " << (files.size() - static_cast<size_t>(failures)) << '/'
              << files.size() << " ok\n";
    return failures == 0 ? 0 : 1;
}

} // namespace

int run(std::vector<fs::path> args) {
    if (args.empty()) {
        cli::print_usage();
        return 1;
    }

    cli::ParsedArgs parsed;
    try {
        parsed = cli::parse(args);
    } catch (const std::exception& e) {
        std::cerr << "argument error: " << e.what() << '\n';
        cli::print_usage();
        return 1;
    }

    if (parsed.input.empty()) {
        std::cerr << "missing input path\n";
        cli::print_usage();
        return 1;
    }
    if (!fs::exists(parsed.input)) {
        std::cerr << "input not found: " << parsed.input.string() << '\n';
        return 1;
    }

    const fs::path cwebp = tools::find_cwebp();
    if (!fs::is_directory(parsed.input)) {
        return run_single(cwebp, args);
    }
    return run_directory(cwebp, parsed);
}

} // namespace webpbatch::app
