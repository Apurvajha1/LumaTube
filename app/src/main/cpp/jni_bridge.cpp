#include <jni.h>

#include <cstddef>
#include <cstdint>

#include "luma_dsp.h"

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_lumatube_app_core_media_NativeDspBridge_nativeCreate(
    JNIEnv* /* env */,
    jobject /* thiz */
) {
    return reinterpret_cast<jlong>(new luma::DspEngine());
}

JNIEXPORT void JNICALL
Java_com_lumatube_app_core_media_NativeDspBridge_nativeDestroy(
    JNIEnv* /* env */,
    jobject /* thiz */,
    jlong handle
) {
    if (handle == 0) return;
    auto* engine = reinterpret_cast<luma::DspEngine*>(handle);
    delete engine;
}

JNIEXPORT jfloat JNICALL
Java_com_lumatube_app_core_media_NativeDspBridge_nativeProcessPcm16(
    JNIEnv* env,
    jobject /* thiz */,
    jlong handle,
    jshortArray samples,
    jint count,
    jfloat gainDb,
    jfloat ceiling
) {
    if (handle == 0 || samples == nullptr || count <= 0) {
        return -96.0f;
    }
    const jsize arrLen = env->GetArrayLength(samples);
    const std::size_t safeCount = static_cast<std::size_t>(count < arrLen ? count : arrLen);

    jshort* ptr = static_cast<jshort*>(env->GetPrimitiveArrayCritical(samples, nullptr));
    if (ptr == nullptr) {
        return -96.0f;
    }
    auto* engine = reinterpret_cast<luma::DspEngine*>(handle);
    const float rmsDb = engine->processPcm16(
        reinterpret_cast<int16_t*>(ptr),
        safeCount,
        static_cast<float>(gainDb),
        static_cast<float>(ceiling)
    );
    env->ReleasePrimitiveArrayCritical(samples, ptr, 0);
    return rmsDb;
}

JNIEXPORT jfloat JNICALL
Java_com_lumatube_app_core_media_NativeDspBridge_nativeComputeRmsDb(
    JNIEnv* env,
    jobject /* thiz */,
    jshortArray samples,
    jint count
) {
    if (samples == nullptr || count <= 0) {
        return -96.0f;
    }
    const jsize arrLen = env->GetArrayLength(samples);
    const std::size_t safeCount = static_cast<std::size_t>(count < arrLen ? count : arrLen);

    jshort* ptr = static_cast<jshort*>(env->GetPrimitiveArrayCritical(samples, nullptr));
    if (ptr == nullptr) {
        return -96.0f;
    }
    const float rmsDb = luma::DspEngine::computeRmsDb(
        reinterpret_cast<const int16_t*>(ptr),
        safeCount
    );
    env->ReleasePrimitiveArrayCritical(samples, ptr, JNI_ABORT);
    return rmsDb;
}

}  // extern "C"
