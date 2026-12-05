cmake_minimum_required(VERSION 3.20)
project(compress_jni LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

if(MSVC)
    add_compile_options(/utf-8)
endif()

find_package(JNI REQUIRED)

# ---------------------------------------------------------------------------
# libwebp (prebuilt under libs/libwebp-*)
# Official Windows package ships static .lib + headers (no libwebp.dll).
# ---------------------------------------------------------------------------
if(NOT DEFINED LIBWEBP_ROOT OR LIBWEBP_ROOT STREQUAL "")
    # desktopApp/src/native -> repo root -> libs/...
    set(LIBWEBP_ROOT "${CMAKE_CURRENT_SOURCE_DIR}/../../../libs/libwebp-1.6.0-windows-x64")
endif()
file(TO_CMAKE_PATH "${LIBWEBP_ROOT}" LIBWEBP_ROOT)

set(LIBWEBP_INCLUDE_DIR "${LIBWEBP_ROOT}/include")
set(LIBWEBP_LIB_DIR "${LIBWEBP_ROOT}/lib")

if(NOT EXISTS "${LIBWEBP_INCLUDE_DIR}/webp/encode.h")
    message(FATAL_ERROR "libwebp headers not found under: ${LIBWEBP_INCLUDE_DIR}")
endif()

function(add_libwebp_imported name lib_filename)
    set(lib_path "${LIBWEBP_LIB_DIR}/${lib_filename}")
    if(NOT EXISTS "${lib_path}")
        message(FATAL_ERROR "libwebp library not found: ${lib_path}")
    endif()
    add_library(${name} STATIC IMPORTED GLOBAL)
    set_target_properties(${name} PROPERTIES
        IMPORTED_LOCATION "${lib_path}"
        INTERFACE_INCLUDE_DIRECTORIES "${LIBWEBP_INCLUDE_DIR}"
    )
endfunction()

if(WIN32)
    add_libwebp_imported(libwebp libwebp.lib)
    add_libwebp_imported(libwebpdemux libwebpdemux.lib)
    add_libwebp_imported(libwebpmux libwebpmux.lib)
else()
    # Non-Windows prebuilds would use libwebp.a / .so — adjust when added.
    message(FATAL_ERROR "Prebuilt libwebp path is currently Windows-only: ${LIBWEBP_ROOT}")
endif()

add_library(compress_jni SHARED
    compress_jni.cpp
    webp/encoder.cpp
    webp/decoder.cpp
    webp/icc_mux.cpp
)

target_include_directories(compress_jni PRIVATE
    ${JNI_INCLUDE_DIRS}
    ${CMAKE_CURRENT_SOURCE_DIR}
)
target_link_libraries(compress_jni PRIVATE libwebp libwebpdemux libwebpmux)

# Gradle passes COMPRESS_JNI_OUT_DIR = build/native/<os-arch>
if(NOT DEFINED COMPRESS_JNI_OUT_DIR)
    set(COMPRESS_JNI_OUT_DIR "${CMAKE_BINARY_DIR}/out")
endif()

set_target_properties(compress_jni PROPERTIES
    RUNTIME_OUTPUT_DIRECTORY "${COMPRESS_JNI_OUT_DIR}"
    LIBRARY_OUTPUT_DIRECTORY "${COMPRESS_JNI_OUT_DIR}"
    ARCHIVE_OUTPUT_DIRECTORY "${COMPRESS_JNI_OUT_DIR}"
    RUNTIME_OUTPUT_DIRECTORY_DEBUG "${COMPRESS_JNI_OUT_DIR}"
    RUNTIME_OUTPUT_DIRECTORY_RELEASE "${COMPRESS_JNI_OUT_DIR}"
    RUNTIME_OUTPUT_DIRECTORY_RELWITHDEBINFO "${COMPRESS_JNI_OUT_DIR}"
    RUNTIME_OUTPUT_DIRECTORY_MINSIZEREL "${COMPRESS_JNI_OUT_DIR}"
    LIBRARY_OUTPUT_DIRECTORY_DEBUG "${COMPRESS_JNI_OUT_DIR}"
    LIBRARY_OUTPUT_DIRECTORY_RELEASE "${COMPRESS_JNI_OUT_DIR}"
    LIBRARY_OUTPUT_DIRECTORY_RELWITHDEBINFO "${COMPRESS_JNI_OUT_DIR}"
    LIBRARY_OUTPUT_DIRECTORY_MINSIZEREL "${COMPRESS_JNI_OUT_DIR}"
)
