#ifndef LUMA_DSP_H
#define LUMA_DSP_H

#include <cstddef>
#include <cstdint>

namespace luma {

/**
 * Lightweight, zero-allocation C++17 audio DSP engine for spoken-word clarity:
 *  - Soft-knee voice gain boost with smooth tanh peak limiting (no hard clipping)
 *  - Fast frame-level RMS energy analyzer in dBFS for pause/silence detection
 */
class DspEngine {
public:
    DspEngine() noexcept = default;

    /**
     * Processes interleaved 16-bit PCM samples in place.
     *
     * @param samples  Pointer to PCM16 buffer
     * @param count    Number of int16_t samples in buffer
     * @param gainDb   Boost in decibels, clamped to [0.0f, 18.0f]
     * @param ceiling  Soft limiter peak ceiling in normalized range [0.5f, 0.99f]
     * @return         RMS energy of the processed frame in dBFS [-96.0f, 0.0f]
     */
    float processPcm16(int16_t* samples, std::size_t count, float gainDb, float ceiling = 0.95f) noexcept;

    /**
     * Computes normalized RMS energy in dBFS without modifying the buffer.
     */
    static float computeRmsDb(const int16_t* samples, std::size_t count) noexcept;

private:
    float prevSample_ = 0.0f;
};

}  // namespace luma

#endif  // LUMA_DSP_H
