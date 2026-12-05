cmake_minimum_required(VERSION 4.0)
project(webpbatch LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

if(MSVC)
    add_compile_options(/utf-8)
endif()

# 可执行文件输出到 CMakeLists.txt 所在目录（避免落在 cmake-build-* 下）
#set(CMAKE_RUNTIME_OUTPUT_DIRECTORY ${CMAKE_CURRENT_SOURCE_DIR})
#set(CMAKE_RUNTIME_OUTPUT_DIRECTORY_DEBUG ${CMAKE_CURRENT_SOURCE_DIR})
#set(CMAKE_RUNTIME_OUTPUT_DIRECTORY_RELEASE ${CMAKE_CURRENT_SOURCE_DIR})
#set(CMAKE_RUNTIME_OUTPUT_DIRECTORY_RELWITHDEBINFO ${CMAKE_CURRENT_SOURCE_DIR})
#set(CMAKE_RUNTIME_OUTPUT_DIRECTORY_MINSIZEREL ${CMAKE_CURRENT_SOURCE_DIR})

add_executable(webpbatch
    src/main.cpp
    src/app.cpp
    src/batch_io.cpp
    src/cli.cpp
    src/platform.cpp
    src/process.cpp
    src/tools.cpp
)

target_include_directories(webpbatch PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/src)
