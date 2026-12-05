#include <jni.h>

#include <cstdint>
#include <string>
#include <vector>

#include <webp/encode.h>

#include "jni/jni_utils.hpp"
#include "webp/decoder.hpp"
#include "webp/encoder.hpp"
#include "webp/icc_mux.hpp"

using compress::jni::throwIllegalState;
using compress::jni::toJavaBytes;

extern "C" JNIEXPORT jstring JNICALL
Java_xyz_xxyyzz_compress_native_NativeBridge_nativePing(JNIEnv* env, jobject /* thiz */) {
    const int encoder_abi = WebPGetEncoderVersion();
    const std::string message = "compress_jni ok; webp encoder=" + std::to_string(encoder_abi);
    return env->NewStringUTF(message.c_str());
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_xyz_xxyyzz_compress_native_NativeBridge_encodeWebp(
    JNIEnv* env,
    jobject /* thiz */,
    jbyteArray rgba,
    jint width,
    jint height,
    jint stride,
    jfloat quality,
    jboolean lossless,
    jbyteArray iccProfile) {
    if (rgba == nullptr) {
        throwIllegalState(env, "rgba is null");
        return nullptr;
    }
    if (width <= 0 || height <= 0) {
        throwIllegalState(env, "invalid image size");
        return nullptr;
    }
    if (stride < width * 4) {
        throwIllegalState(env, "stride must be >= width * 4");
        return nullptr;
    }

    const jsize byte_len = env->GetArrayLength(rgba);
    const jlong needed = static_cast<jlong>(stride) * static_cast<jlong>(height);
    if (byte_len < needed) {
        throwIllegalState(env, "rgba buffer shorter than stride * height");
        return nullptr;
    }

    jboolean is_copy = JNI_FALSE;
    jbyte* raw = env->GetByteArrayElements(rgba, &is_copy);
    if (raw == nullptr) {
        throwIllegalState(env, "failed to pin rgba buffer");
        return nullptr;
    }

    compress::webp::EncodeRequest request;
    request.rgba = reinterpret_cast<const uint8_t*>(raw);
    request.width = width;
    request.height = height;
    request.stride = stride;
    request.quality = quality;
    request.lossless = lossless == JNI_TRUE;

    std::string error;
    const compress::webp::Encoder encoder;
    std::vector<uint8_t> encoded = encoder.encode(request, error);
    env->ReleaseByteArrayElements(rgba, raw, JNI_ABORT);

    if (encoded.empty()) {
        throwIllegalState(env, error.c_str());
        return nullptr;
    }

    if (iccProfile != nullptr && env->GetArrayLength(iccProfile) > 0) {
        jboolean icc_copy = JNI_FALSE;
        jbyte* icc_raw = env->GetByteArrayElements(iccProfile, &icc_copy);
        if (icc_raw == nullptr) {
            throwIllegalState(env, "failed to pin icc profile");
            return nullptr;
        }

        std::string mux_error;
        const compress::webp::IccMux muxer;
        std::vector<uint8_t> muxed = muxer.mux(
            encoded.data(),
            encoded.size(),
            reinterpret_cast<const uint8_t*>(icc_raw),
            static_cast<size_t>(env->GetArrayLength(iccProfile)),
            mux_error);
        env->ReleaseByteArrayElements(iccProfile, icc_raw, JNI_ABORT);

        if (muxed.empty()) {
            throwIllegalState(env, mux_error.c_str());
            return nullptr;
        }
        return toJavaBytes(env, muxed.data(), muxed.size());
    }

    return toJavaBytes(env, encoded.data(), encoded.size());
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_xyz_xxyyzz_compress_native_NativeBridge_decodeWebp(
    JNIEnv* env,
    jobject /* thiz */,
    jbyteArray webp,
    jintArray outSize) {
    if (webp == nullptr) {
        throwIllegalState(env, "webp is null");
        return nullptr;
    }
    if (outSize == nullptr || env->GetArrayLength(outSize) < 2) {
        throwIllegalState(env, "outSize must have length >= 2");
        return nullptr;
    }

    const jsize byte_len = env->GetArrayLength(webp);
    if (byte_len <= 0) {
        throwIllegalState(env, "webp buffer is empty");
        return nullptr;
    }

    jboolean is_copy = JNI_FALSE;
    jbyte* raw = env->GetByteArrayElements(webp, &is_copy);
    if (raw == nullptr) {
        throwIllegalState(env, "failed to pin webp buffer");
        return nullptr;
    }

    std::string error;
    const compress::webp::Decoder decoder;
    compress::webp::DecodeResult decoded = decoder.decode(
        reinterpret_cast<const uint8_t*>(raw),
        static_cast<size_t>(byte_len),
        error);
    env->ReleaseByteArrayElements(webp, raw, JNI_ABORT);

    if (decoded.rgba.empty()) {
        throwIllegalState(env, error.c_str());
        return nullptr;
    }

    const jint size_buf[2] = {decoded.width, decoded.height};
    env->SetIntArrayRegion(outSize, 0, 2, size_buf);
    return toJavaBytes(env, decoded.rgba.data(), decoded.rgba.size());
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_xyz_xxyyzz_compress_native_NativeBridge_extractWebpIcc(
    JNIEnv* env,
    jobject /* thiz */,
    jbyteArray webp) {
    if (webp == nullptr) {
        return nullptr;
    }
    const jsize byte_len = env->GetArrayLength(webp);
    if (byte_len <= 0) {
        return nullptr;
    }

    jboolean is_copy = JNI_FALSE;
    jbyte* raw = env->GetByteArrayElements(webp, &is_copy);
    if (raw == nullptr) {
        return nullptr;
    }

    const compress::webp::IccMux muxer;
    std::vector<uint8_t> icc = muxer.extract(
        reinterpret_cast<const uint8_t*>(raw),
        static_cast<size_t>(byte_len));
    env->ReleaseByteArrayElements(webp, raw, JNI_ABORT);

    if (icc.empty()) {
        return nullptr;
    }
    return toJavaBytes(env, icc.data(), icc.size());
}
