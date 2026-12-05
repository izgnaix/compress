#include "app.hpp"

#include <filesystem>
#include <utility>
#include <vector>

#if defined(_WIN32)
int wmain(int argc, wchar_t* argv[]) {
    std::vector<std::filesystem::path> args;
    args.reserve(static_cast<size_t>(argc > 0 ? argc - 1 : 0));
    for (int i = 1; i < argc; ++i) {
        args.emplace_back(argv[i]);
    }
    return webpbatch::app::run(std::move(args));
}
#else
int main(int argc, char* argv[]) {
    std::vector<std::filesystem::path> args;
    args.reserve(static_cast<size_t>(argc > 0 ? argc - 1 : 0));
    for (int i = 1; i < argc; ++i) {
        args.emplace_back(argv[i]);
    }
    return webpbatch::app::run(std::move(args));
}
#endif
