package com.ssilencce.playback.cast

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

/** Sample layout of the PCM copied out of the main player's audio processor chain. */
data class PcmAudioFormat(
    val sampleRate: Int,
    val channelCount: Int,
) {
    val bytesPerFrame: Int
        get() = channelCount * BYTES_PER_SAMPLE

    val bytesPerSecond: Int
        get() = sampleRate * bytesPerFrame

    companion object {
        const val BYTES_PER_SAMPLE = 2
    }
}

/**
 * One live WAV stream for a Cast media item. The main player's tap writes 16-bit PCM into a
 * fixed-size ring buffer and the Cast HTTP server drains it. The buffer is bounded in time, so a
 * slow or missing receiver can never grow the app's memory: the oldest audio is dropped instead.
 */
class CastPcmStream(
    val mediaId: String,
    private val onReaderAttached: () -> Unit = {},
    private val onReaderDetached: () -> Unit = {},
    private val onBackpressureChanged: (Boolean) -> Unit = {},
) {
    @Suppress("PLATFORM_CLASS_MAPPED_TO_KOTLIN")
    private val lock = java.lang.Object()
    private var buffer = ByteArray(0)
    private var capacity = 0
    private var readIndex = 0
    private var count = 0
    private var readerSocket: Socket? = null

    @Volatile
    private var formatValue: PcmAudioFormat? = null

    @Volatile
    private var finished = false

    @Volatile
    private var cancelled = false

    /** Incremented whenever buffered audio is dropped (seek or a new pass over the item). */
    @Volatile
    var resetGeneration: Int = 0
        private set

    private var backpressure = false

    val format: PcmAudioFormat?
        get() = formatValue

    /** Called on the audio thread; never blocks and never allocates once the format is stable. */
    fun offer(
        format: PcmAudioFormat,
        data: ByteArray,
        length: Int,
    ) {
        if (length <= 0) return
        var pauseProducer = false
        synchronized(lock) {
            if (finished || cancelled) return
            val currentFormat = formatValue
            if (currentFormat == null) {
                formatValue = format
                ensureCapacity(format)
            } else if (currentFormat != format) {
                // The audio boundary between two items moves on its own stream; never reinterpret
                // already buffered bytes with a new sample layout.
                return
            }
            if (capacity <= 0) ensureCapacity(format)
            if (capacity <= 0) return
            var offset = 0
            var payload = length
            if (payload > capacity) {
                offset = payload - capacity
                payload = capacity
            }
            val frame = format.bytesPerFrame
            val overflow = count + payload - capacity
            if (overflow > 0) {
                // Keep the newest complete frames instead of blocking the audio thread.
                val dropFrames = (overflow + frame - 1) / frame
                drop(dropFrames * frame)
            }
            write(data, offset, payload)
            lock.notifyAll()
            if (!backpressure && count >= capacity * HIGH_WATER_PERCENT / 100) {
                backpressure = true
                pauseProducer = true
            }
        }
        if (pauseProducer) {
            onBackpressureChanged(true)
        }
    }

    /** Waits until the tap reports a PCM format, or the stream ends. */
    fun awaitFormat(timeoutMs: Long): PcmAudioFormat? {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        synchronized(lock) {
            while (formatValue == null && !finished && !cancelled) {
                val remaining = deadline - SystemClock.uptimeMillis()
                if (remaining <= 0L) return null
                waitQuietly(minOf(remaining, WAIT_SLICE_MS))
            }
            return formatValue
        }
    }

    /**
     * Reads from the ring buffer. Returns the number of bytes written to [target], `0` when the
     * timeout elapsed without data, or `-1` at the end of the stream.
     */
    fun read(
        target: ByteArray,
        timeoutMs: Long,
    ): Int {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        var resumeProducer = false
        val read =
            synchronized(lock) {
                while (count == 0 && !finished && !cancelled) {
                    val remaining = deadline - SystemClock.uptimeMillis()
                    if (remaining <= 0L) return 0
                    waitQuietly(minOf(remaining, WAIT_SLICE_MS))
                }
                if (count == 0) return -1
                val available = minOf(count, target.size)
                val first = minOf(available, capacity - readIndex)
                System.arraycopy(buffer, readIndex, target, 0, first)
                if (first < available) {
                    System.arraycopy(buffer, 0, target, first, available - first)
                }
                readIndex = (readIndex + available) % capacity
                count -= available
                if (backpressure && count <= capacity * LOW_WATER_PERCENT / 100) {
                    backpressure = false
                    resumeProducer = true
                }
                available
            }
        if (resumeProducer) {
            onBackpressureChanged(false)
        }
        return read
    }

    /** Registers the current HTTP connection; a new connection replaces (and closes) the old one. */
    fun attachReader(socket: Socket) {
        val previous =
            synchronized(lock) {
                val old = readerSocket
                readerSocket = socket
                old
            }
        if (previous != null && previous !== socket) {
            runCatching { previous.close() }
        }
        onReaderAttached()
    }

    fun detachReader(socket: Socket) {
        val detached =
            synchronized(lock) {
                if (readerSocket === socket) {
                    readerSocket = null
                    if (finished) releaseBufferLocked()
                    true
                } else {
                    false
                }
            }
        if (detached) {
            onReaderDetached()
        }
    }

    /** Marks the end of this item; the reader drains the buffered tail and then sees EOF. */
    fun finish() {
        synchronized(lock) {
            if (finished) return
            finished = true
            backpressure = false
            if (readerSocket == null) releaseBufferLocked()
            lock.notifyAll()
        }
    }

    /** Starts a new pass over this item (repeat, repeat-all, seek back into the same track). */
    fun reset() {
        synchronized(lock) {
            finished = false
            cancelled = false
            backpressure = false
            count = 0
            readIndex = 0
            resetGeneration++
            lock.notifyAll()
        }
    }

    /** Drops audio buffered before a seek so the receiver restarts at the new position. */
    fun clearBuffer() {
        var resumeProducer = false
        synchronized(lock) {
            count = 0
            readIndex = 0
            resetGeneration++
            if (backpressure) {
                backpressure = false
                resumeProducer = true
            }
        }
        if (resumeProducer) {
            onBackpressureChanged(false)
        }
    }

    /** Ends the stream immediately and unblocks the HTTP writer. */
    fun cancel() {
        val socket =
            synchronized(lock) {
                cancelled = true
                finished = true
                backpressure = false
                releaseBufferLocked()
                lock.notifyAll()
                readerSocket.also { readerSocket = null }
            }
        if (socket != null) {
            runCatching { socket.close() }
        }
    }

    private fun releaseBufferLocked() {
        buffer = ByteArray(0)
        capacity = 0
        readIndex = 0
        count = 0
        backpressure = false
    }

    private fun ensureCapacity(format: PcmAudioFormat) {
        val target =
            (format.bytesPerSecond.toLong() * BUFFER_SECONDS)
                .coerceAtMost(MAX_BUFFER_BYTES.toLong())
                .coerceAtLeast(MIN_BUFFER_BYTES.toLong())
                .toInt()
                .let { if (it % format.bytesPerFrame == 0) it else it - (it % format.bytesPerFrame) }
        capacity = target.coerceAtLeast(format.bytesPerFrame)
        buffer = ByteArray(capacity)
        readIndex = 0
        count = 0
    }

    private fun drop(bytes: Int) {
        val drop = bytes.coerceAtMost(count)
        readIndex = (readIndex + drop) % capacity
        count -= drop
    }

    private fun write(
        data: ByteArray,
        offset: Int,
        length: Int,
    ) {
        val writeIndex = (readIndex + count) % capacity
        val first = minOf(length, capacity - writeIndex)
        System.arraycopy(data, offset, buffer, writeIndex, first)
        if (first < length) {
            System.arraycopy(data, offset + first, buffer, 0, length - first)
        }
        count += length
    }

    private fun waitQuietly(timeoutMs: Long) {
        try {
            lock.wait(timeoutMs)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    private companion object {
        const val BUFFER_SECONDS = 4
        const val MIN_BUFFER_BYTES = 64 * 1024
        const val MAX_BUFFER_BYTES = 2 * 1024 * 1024
        const val WAIT_SLICE_MS = 250L
        const val HIGH_WATER_PERCENT = 85
        const val LOW_WATER_PERCENT = 40
    }
}

/**
 * Process-wide bridge between the playback pipeline (tap + sink mute processors) and the Cast
 * server. Only the media item that the local mirror is currently decoding receives PCM.
 */
object CastDecodeRegistry {
    private val lock = Any()
    private val streams = ConcurrentHashMap<String, CastPcmStream>()
    private val readerIds = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var captureActive = false

    @Volatile
    private var activeMediaId: String? = null

    @Volatile
    private var readerListener: ((String, Boolean) -> Unit)? = null

    @Volatile
    private var producerListener: ((Boolean) -> Unit)? = null

    @Volatile
    private var captureSupported = true

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    val isCapturing: Boolean
        get() = captureActive

    /**
     * The sink only runs the custom processor chain for integer output. Float output bypasses the
     * tap and mute, so the mirror must stay off in that configuration.
     */
    val isCaptureSupported: Boolean
        get() = captureSupported

    fun setCaptureSupported(supported: Boolean) {
        captureSupported = supported
    }

    fun streamFor(mediaId: String): CastPcmStream =
        streams.getOrPut(mediaId) {
            CastPcmStream(
                mediaId = mediaId,
                onReaderAttached = { onReaderChanged(mediaId, attached = true) },
                onReaderDetached = { onReaderChanged(mediaId, attached = false) },
                onBackpressureChanged = { paused -> onStreamBackpressure(mediaId, paused) },
            )
        }

    /** True when the Cast converter registered a decoded stream for this item. */
    fun hasStream(mediaId: String?): Boolean = mediaId != null && streams.containsKey(mediaId)

    /** True when a Cast receiver currently has an open HTTP connection for this item. */
    fun hasReader(mediaId: String?): Boolean = mediaId != null && readerIds.contains(mediaId)

    /** Notified on the main thread when a receiver starts or stops reading a decoded stream. */
    fun setReaderListener(listener: ((String, Boolean) -> Unit)?) {
        readerListener = listener
    }

    /**
     * Notified on the main thread when the active stream is nearly full (true) or has drained
     * enough (false), so the mirror can pause/resume decoding instead of dropping audio.
     */
    fun setProducerListener(listener: ((Boolean) -> Unit)?) {
        producerListener = listener
    }

    fun setCaptureActive(active: Boolean) {
        if (captureActive == active) return
        captureActive = active
        if (!active) {
            synchronized(lock) { activeMediaId = null }
            streams.values.forEach { it.finish() }
            Log.d(TAG, "Decode-on-device capture stopped")
        } else {
            Log.d(TAG, "Decode-on-device capture started")
        }
    }

    fun setActiveMediaItem(mediaId: String?) {
        val previous =
            synchronized(lock) {
                val old = activeMediaId
                if (old != mediaId) {
                    activeMediaId = mediaId
                    if (mediaId != null) {
                        streams[mediaId]?.reset()
                    }
                }
                old
            }
        if (previous != mediaId) {
            previous?.let { streams[it]?.finish() }
        }
    }

    fun onSinkFlush() {
        if (!captureActive) return
        activeMediaId?.let { streams[it]?.clearBuffer() }
    }

    fun offer(
        format: PcmAudioFormat,
        data: ByteArray,
        length: Int,
    ) {
        if (!captureActive) return
        val mediaId = activeMediaId ?: return
        streams[mediaId]?.offer(format, data, length)
    }

    fun release() {
        clearStreams()
        readerListener = null
        producerListener = null
    }

    /** Drops every live stream; the next Cast session registers fresh ones. */
    fun clearStreams() {
        captureActive = false
        activeMediaId = null
        readerIds.clear()
        streams.values.forEach { it.cancel() }
        streams.clear()
    }

    private fun onReaderChanged(
        mediaId: String,
        attached: Boolean,
    ) {
        if (attached) {
            readerIds.add(mediaId)
        } else {
            readerIds.remove(mediaId)
        }
        val listener = readerListener ?: return
        mainHandler.post { listener(mediaId, attached) }
    }

    private fun onStreamBackpressure(
        mediaId: String,
        paused: Boolean,
    ) {
        if (!captureActive || activeMediaId != mediaId) return
        val listener = producerListener ?: return
        mainHandler.post { listener(paused) }
    }

    private const val TAG = "CastDecodeRegistry"
}
