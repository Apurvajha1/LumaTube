#include "luma_dsp.h"

#include <algorithm>
#include <cmath>

namespace luma {

namespace {
constexpr float kInvInt16 = 1.0f / 32768.0f;
constexpr float kMaxInt16 = 32767.0f;
constexpr float kKneeThreshold = 0.72f;
constexpr float kMinDb = -96.0f;

inline float softLimit(float x, float ceiling) noexcept {
    const float absX = std::fabs(x);
    if (absX <= kKneeThreshold) {
        return x;
    }
    const float sign = x >= 0.0f ? 1.0f : -1.0f;
    const float headroom = std::max(0.05f, ceiling - kKneeThreshold);
    const float compressed = kKneeThreshold + headroom * std::tanh((absX - kKneeThreshold) / headroom);
    return sign * std::min(compressed, ceiling);
}
}  // namespace

float DspEngine::processPcm16(int16_t* samples, std::size_t count, float gainDb, float ceiling) noexcept {
    if (samples == nullptr || count == 0) {
        return kMinDb;
    }

    const float clampedGainDb = std::clamp(gainDb, 0.0f, 18.0f);
    const float clampedCeiling = std::clamp(ceiling, 0.5f, 0.99f);
    const float linearGain = std::pow(10.0f, clampedGainDb / 20.0f);
    // Subtle high-frequency presence lift for speech intelligibility proportional to boost
    const float presenceMix = std::clamp(clampedGainDb / 36.0f, 0.0f, 0.25f);

    double sumSq = 0.0;
    for (std::size_t i = 0; i < count; ++i) {
        const float raw = static_cast<float>(samples[i]) * kInvInt16;
        const float high = raw - prevSample_;
        prevSample_ = raw;

        const float shaped = (raw + presenceMix * high) * linearGain;
        const float limited = softLimit(shaped, clampedCeiling);
        sumSq += static_cast<double>(limited) * static_cast<double>(limited);

        const float out = std::clamp(limited * 32768.0f, -32768.0f, kMaxInt16);
        samples[i] = static_cast<int16_t>(std::lrintf(out));
    }

    const float rms = static_cast<float>(std::sqrt(sumSq / static_cast<double>(count)));
    const float db = 20.0f * std::log10(rms + 1e-6f);
    return std::clamp(db, kMinDb, 0.0f);
}

float DspEngine::computeRmsDb(const int16_t* samples, std::size_t count) noexcept {
    if (samples == nullptr || count == 0) {
        return kMinDb;
    }
    double sumSq = 0.0;
    for (std::size_t i = 0; i < count; ++i) {
        const float s = static_cast<float>(samples[i]) * kInvInt16;
        sumSq += static_cast<double>(s) * static_cast<double>(s);
    }
    const float rms = static_cast<float>(std::sqrt(sumSq / static_cast<double>(count)));
    const float db = 20.0f * std::log10(rms + 1e-6f);
    return std::clamp(db, kMinDb, 0.0f);
}

}  // namespace luma
