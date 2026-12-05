#include "process.hpp"

#include <iostream>
#include <string>
#include <string_view>
#include <vector>

#if defined(_WIN32)
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#else
#include <spawn.h>
#include <sys/wait.h>
#include <unistd.h>
extern char** environ;
#endif

namespace fs = std::filesystem;

namespace webpbatch::process {

#if defined(_WIN32)

namespace {

std::wstring quote_arg(std::wstring_view arg) {
    if (arg.empty()) {
        return L"\"\"";
    }
    const bool need_quote = arg.find_first_of(L" \t\"") != std::wstring_view::npos;
    if (!need_quote) {
        return std::wstring(arg);
    }
    std::wstring out;
    out.push_back(L'"');
    for (const wchar_t ch : arg) {
        if (ch == L'"') {
            out.append(L"\\\"");
        } else {
            out.push_back(ch);
        }
    }
    out.push_back(L'"');
    return out;
}

} // namespace

int run(const fs::path& exe, const std::vector<fs::path>& args) {
    std::wstring cmd = quote_arg(exe.wstring());
    for (const fs::path& a : args) {
        cmd.push_back(L' ');
        cmd.append(quote_arg(a.wstring()));
    }

    STARTUPINFOW si{};
    si.cb = sizeof(si);
    PROCESS_INFORMATION pi{};
    std::vector<wchar_t> mutable_cmd(cmd.begin(), cmd.end());
    mutable_cmd.push_back(L'\0');

    if (!CreateProcessW(nullptr, mutable_cmd.data(), nullptr, nullptr, FALSE, 0, nullptr, nullptr, &si, &pi)) {
        std::cerr << "Failed to start (" << GetLastError() << "): " << exe.string() << '\n';
        return 1;
    }

    WaitForSingleObject(pi.hProcess, INFINITE);
    DWORD code = 1;
    GetExitCodeProcess(pi.hProcess, &code);
    CloseHandle(pi.hThread);
    CloseHandle(pi.hProcess);
    return static_cast<int>(code);
}

#else

int run(const fs::path& exe, const std::vector<fs::path>& args) {
    std::vector<std::string> storage;
    storage.reserve(args.size() + 1);
    storage.push_back(exe.string());
    for (const fs::path& a : args) {
        storage.push_back(a.string());
    }

    std::vector<char*> argv;
    argv.reserve(storage.size() + 1);
    for (std::string& s : storage) {
        argv.push_back(s.data());
    }
    argv.push_back(nullptr);

    pid_t pid = 0;
    const int err = posix_spawn(&pid, exe.c_str(), nullptr, nullptr, argv.data(), environ);
    if (err != 0) {
        std::cerr << "Failed to start (" << err << "): " << exe.string() << '\n';
        return 1;
    }

    int status = 0;
    if (waitpid(pid, &status, 0) < 0) {
        return 1;
    }
    if (WIFEXITED(status)) {
        return WEXITSTATUS(status);
    }
    return 1;
}

#endif

} // namespace webpbatch::process
