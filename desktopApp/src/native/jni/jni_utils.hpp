#pragma once

#include <jni.h>

#include <cstdint>
#include <cstddef>

namespace compress::jni {

inline jbyteArray toJavaBytes(JNIEnv* env, const uint8_t* data, size_t size) {
    if (data == nullptr || size == 0) {
        return nullptr;
    }
    jbyteArray out = env->NewByteArray(static_cast<jsize>(size));
    if (out == nullptr) {
        return nullptr;
    }
    env->SetByteArrayRegion(out, 0, static_cast<jsize>(size), reinterpret_cast<const jbyte*>(data));
    return out;
}

inline void throwIllegalState(JNIEnv* env, const char* message) {
    jclass cls = env->FindClass("java/lang/IllegalStateException");
    if (cls != nullptr) {
        env->ThrowNew(cls, message);
    }
}

} // namespace compress::jni
