/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

/*
 * JNI bridge to the vendored LAME 3.100 encoder (see lame/COPYING, LGPL-2.1).
 *
 * One EncoderState per LameEncoder instance. LAME resamples internally when
 * the input sample rate differs from the output sample rate
 * (lame_set_in_samplerate vs lame_set_out_samplerate), so callers feed PCM
 * at the decoded rate and always get MP3 at the configured output rate.
 * No ID3 tag is written: tagging is the caller's job (DownloadTagWriter).
 */

#include <jni.h>

#include <cstddef>
#include <cstdlib>

#include "lame.h"

namespace {

struct EncoderState {
    lame_t gfp = nullptr;
    int inSampleRate = 0;
    int outSampleRate = 0;
    int channels = 0;
    int bitrateKbps = 0;
    short* pcmScratch = nullptr;
    std::size_t pcmScratchCapacity = 0;
    unsigned char* mp3Scratch = nullptr;
    std::size_t mp3ScratchCapacity = 0;
};

void DestroyState(EncoderState* state) {
    if (state == nullptr) {
        return;
    }
    if (state->gfp != nullptr) {
        lame_close(state->gfp);
    }
    std::free(state->pcmScratch);
    std::free(state->mp3Scratch);
    delete state;
}

bool EnsurePcmScratch(EncoderState* state, std::size_t samples) {
    if (samples <= state->pcmScratchCapacity) {
        return true;
    }
    short* grown = static_cast<short*>(
        std::realloc(state->pcmScratch, samples * sizeof(short)));
    if (grown == nullptr) {
        return false;
    }
    state->pcmScratch = grown;
    state->pcmScratchCapacity = samples;
    return true;
}

/*
 * Upper bound for one encode call's MP3 output: the configured CBR bitrate
 * over the chunk duration, with headroom for frame padding, plus a fixed
 * slack for LAME's internal buffering. The callers feed chunks of a few
 * thousand frames, so the scratch stays in the tens of KiB.
 */
std::size_t Mp3ScratchNeeded(const EncoderState* state, jint samplesPerChannel) {
    double seconds = state->inSampleRate > 0
                         ? static_cast<double>(samplesPerChannel) /
                               static_cast<double>(state->inSampleRate)
                         : 0.0;
    double payload = seconds *
                     (static_cast<double>(state->bitrateKbps) * 1000.0 / 8.0) * 1.5;
    return static_cast<std::size_t>(payload) + 8192;
}

bool EnsureMp3Scratch(EncoderState* state, std::size_t bytes) {
    if (bytes <= state->mp3ScratchCapacity) {
        return true;
    }
    unsigned char* grown = static_cast<unsigned char*>(
        std::realloc(state->mp3Scratch, bytes));
    if (grown == nullptr) {
        return false;
    }
    state->mp3Scratch = grown;
    state->mp3ScratchCapacity = bytes;
    return true;
}

jbyteArray ToJavaBytes(JNIEnv* env, const unsigned char* data, int length) {
    if (length < 0) {
        return nullptr;
    }
    jbyteArray result = env->NewByteArray(length);
    if (result != nullptr && length > 0) {
        env->SetByteArrayRegion(
            result, 0, length, reinterpret_cast<const jbyte*>(data));
    }
    return result;
}

}  // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_ssilencce_encoder_lame_LameEncoder_nativeInit(
        JNIEnv* env, jclass clazz, jint sampleRate, jint channels,
        jint bitrateKbps, jint quality, jint outputSampleRate) {
    (void)env;
    (void)clazz;
    if (sampleRate <= 0 || channels < 1 || channels > 2 || bitrateKbps <= 0 ||
        outputSampleRate <= 0) {
        return 0;
    }

    EncoderState* state = new EncoderState();
    state->inSampleRate = sampleRate;
    state->outSampleRate = outputSampleRate;
    state->channels = channels;
    state->bitrateKbps = bitrateKbps;

    lame_t gfp = lame_init();
    if (gfp == nullptr) {
        delete state;
        return 0;
    }
    state->gfp = gfp;

    MPEG_mode mode = channels == 1 ? MONO : JOINT_STEREO;
    int ok = lame_set_in_samplerate(gfp, sampleRate) >= 0 &&
             lame_set_out_samplerate(gfp, outputSampleRate) >= 0 &&
             lame_set_num_channels(gfp, channels) >= 0 &&
             lame_set_brate(gfp, bitrateKbps) >= 0 &&
             lame_set_VBR(gfp, vbr_off) >= 0 &&
             lame_set_quality(gfp, quality) >= 0 &&
             lame_set_mode(gfp, mode) >= 0;
    lame_set_write_id3tag_automatic(gfp, 0);
    if (!ok || lame_init_params(gfp) < 0) {
        DestroyState(state);
        return 0;
    }
    return reinterpret_cast<jlong>(state);
}

JNIEXPORT jbyteArray JNICALL
Java_com_ssilencce_encoder_lame_LameEncoder_nativeEncode(
        JNIEnv* env, jobject thiz, jlong handle, jshortArray pcm,
        jint samplesPerChannel) {
    (void)thiz;
    EncoderState* state = reinterpret_cast<EncoderState*>(handle);
    if (state == nullptr || state->gfp == nullptr || pcm == nullptr ||
        samplesPerChannel < 0) {
        return nullptr;
    }
    if (samplesPerChannel == 0) {
        return ToJavaBytes(env, nullptr, 0);
    }

    const std::size_t totalSamples =
        static_cast<std::size_t>(samplesPerChannel) *
        static_cast<std::size_t>(state->channels);
    if (env->GetArrayLength(pcm) < static_cast<jsize>(totalSamples) ||
        !EnsurePcmScratch(state, totalSamples) ||
        !EnsureMp3Scratch(state, Mp3ScratchNeeded(state, samplesPerChannel))) {
        return nullptr;
    }
    env->GetShortArrayRegion(pcm, 0, static_cast<jsize>(totalSamples),
                             state->pcmScratch);

    int written = lame_encode_buffer_interleaved(
        state->gfp, state->pcmScratch, samplesPerChannel, state->mp3Scratch,
        static_cast<int>(state->mp3ScratchCapacity));
    return ToJavaBytes(env, state->mp3Scratch, written);
}

JNIEXPORT jbyteArray JNICALL
Java_com_ssilencce_encoder_lame_LameEncoder_nativeFlush(
        JNIEnv* env, jobject thiz, jlong handle) {
    (void)thiz;
    EncoderState* state = reinterpret_cast<EncoderState*>(handle);
    if (state == nullptr || state->gfp == nullptr ||
        !EnsureMp3Scratch(state, 8192)) {
        return nullptr;
    }
    int written = lame_encode_flush(
        state->gfp, state->mp3Scratch,
        static_cast<int>(state->mp3ScratchCapacity));
    return ToJavaBytes(env, state->mp3Scratch, written);
}

JNIEXPORT void JNICALL
Java_com_ssilencce_encoder_lame_LameEncoder_nativeClose(
        JNIEnv* env, jobject thiz, jlong handle) {
    (void)env;
    (void)thiz;
    DestroyState(reinterpret_cast<EncoderState*>(handle));
}

JNIEXPORT jstring JNICALL
Java_com_ssilencce_encoder_lame_LameEncoder_nativeGetVersion(
        JNIEnv* env, jclass clazz) {
    (void)clazz;
    return env->NewStringUTF(get_lame_version());
}

}  // extern "C"
