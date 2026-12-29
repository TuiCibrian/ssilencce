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

package com.ssilencce.encoder.lame;

import java.io.Closeable;

/**
 * PCM16-to-MP3 encoder backed by the vendored LAME 3.100 library
 * ({@code libssilencce-lame.so}, LGPL-2.1; see the module README).
 *
 * <p>One instance encodes one stream: {@link #init} once, then repeated
 * {@link #encode} calls with interleaved PCM16 chunks, then {@link #flush}
 * and {@link #close}. Encoding is constant bitrate (VBR off). LAME resamples
 * internally when the input rate differs from the output rate, so callers
 * pass the decoded stream's own sample rate and get MP3 at
 * {@link #DEFAULT_OUTPUT_SAMPLE_RATE}. No ID3 tag is written; tagging is the
 * caller's job.
 *
 * <p>All methods are synchronized because a single native handle is shared;
 * instances are not meant to be shared across threads concurrently. Every
 * method degrades gracefully when the native library failed to load:
 * {@link #isAvailable()} is false and {@link #init} returns false instead of
 * throwing, so callers can treat the encoder as one more failing dependency.
 */
public final class LameEncoder implements Closeable {

    public static final String LIBRARY_NAME = "ssilencce-lame";
    public static final int DEFAULT_BITRATE_KBPS = 128;
    public static final int DEFAULT_QUALITY = 2;
    public static final int DEFAULT_OUTPUT_SAMPLE_RATE = 44100;

    private static final boolean LIBRARY_LOADED = loadLibrary();

    private static boolean loadLibrary() {
        try {
            System.loadLibrary(LIBRARY_NAME);
            return true;
        } catch (Throwable failure) {
            return false;
        }
    }

    /** Returns whether the native LAME library loaded successfully. */
    public static boolean isAvailable() {
        return LIBRARY_LOADED;
    }

    /** Returns the bundled LAME version string, or null when unavailable. */
    public static String getVersion() {
        return LIBRARY_LOADED ? nativeGetVersion() : null;
    }

    private long nativeHandle;

    /** Initializes with 128 kbps CBR, quality {@link #DEFAULT_QUALITY}, 44.1 kHz out. */
    public synchronized boolean init(int sampleRate, int channels) {
        return init(
                sampleRate,
                channels,
                DEFAULT_BITRATE_KBPS,
                DEFAULT_QUALITY,
                DEFAULT_OUTPUT_SAMPLE_RATE);
    }

    /**
     * Initializes the encoder for one stream. Returns false when the library
     * is unavailable, the parameters are rejected, or this instance was
     * already initialized.
     */
    public synchronized boolean init(
            int sampleRate,
            int channels,
            int bitrateKbps,
            int quality,
            int outputSampleRate) {
        if (!LIBRARY_LOADED || nativeHandle != 0) {
            return false;
        }
        nativeHandle =
                nativeInit(sampleRate, channels, bitrateKbps, quality, outputSampleRate);
        return nativeHandle != 0;
    }

    /**
     * Encodes interleaved PCM16 samples ({@code samplesPerChannel} frames of
     * {@code channels} samples each) and returns the MP3 bytes produced for
     * this chunk, possibly empty. Returns null on failure.
     */
    public synchronized byte[] encode(short[] pcm, int samplesPerChannel) {
        if (nativeHandle == 0) {
            return null;
        }
        return nativeEncode(nativeHandle, pcm, samplesPerChannel);
    }

    /**
     * Flushes the encoder's buffered audio as trailing MP3 bytes, or null on
     * failure. Call once after the last {@link #encode} chunk.
     */
    public synchronized byte[] flush() {
        if (nativeHandle == 0) {
            return null;
        }
        return nativeFlush(nativeHandle);
    }

    /** Releases the native encoder. Safe to call more than once. */
    @Override
    public synchronized void close() {
        if (nativeHandle != 0) {
            nativeClose(nativeHandle);
            nativeHandle = 0;
        }
    }

    private static native long nativeInit(
            int sampleRate, int channels, int bitrateKbps, int quality, int outputSampleRate);

    private native byte[] nativeEncode(long handle, short[] pcm, int samplesPerChannel);

    private native byte[] nativeFlush(long handle);

    private native void nativeClose(long handle);

    private static native String nativeGetVersion();
}
