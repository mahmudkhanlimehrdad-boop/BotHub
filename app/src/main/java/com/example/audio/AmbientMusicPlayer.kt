package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes a seamless, atmospheric dark-ambient electronic soundtrack natively
 * via Android AudioTrack, replacing the external web blob audio URL.
 */
class AmbientMusicPlayer {
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    @Volatile
    private var wantPlaying = true

    @Volatile
    private var running = false

    private var workerThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    fun startOnLaunch() {
        if (wantPlaying && !running) {
            startPlayback()
        }
    }

    fun toggle() {
        if (running) {
            wantPlaying = false
            stopPlayback()
        } else {
            wantPlaying = true
            startPlayback()
        }
    }

    fun onAppBackgrounded() {
        if (running) {
            stopPlayback()
        }
    }

    fun onAppForegrounded() {
        if (wantPlaying && !running) {
            startPlayback()
        }
    }

    fun release() {
        wantPlaying = false
        stopPlayback()
    }

    @Synchronized
    private fun startPlayback() {
        if (running) return
        val sampleRate = 22050
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            return
        }

        audioTrack = track
        running = true
        _isPlaying.value = true

        workerThread = thread(start = true, name = "BotFormAmbientAudio") {
            try {
                track.play()
                val chunk = ShortArray(1024)
                // Delay buffer for dreamy cosmic echo (~360ms)
                val delaySize = (sampleRate * 0.36).toInt()
                val delayBuf = FloatArray(delaySize)
                var delayIdx = 0

                // D minor / Phrygian ambient chord progression (Hz)
                val bassNotes = doubleArrayOf(73.42, 65.41, 58.27, 65.41) // D2, C2, Bb1, C2
                val padChords = arrayOf(
                    doubleArrayOf(146.83, 220.00, 261.63, 329.63), // Dm9
                    doubleArrayOf(130.81, 196.00, 246.94, 293.66), // Cmaj9
                    doubleArrayOf(116.54, 174.61, 220.00, 293.66), // Bbmaj7
                    doubleArrayOf(130.81, 196.00, 233.08, 293.66)  // Cm9
                )
                val arpNotes = doubleArrayOf(
                    587.33, 659.25, 880.00, 783.99,
                    523.25, 659.25, 783.99, 587.33
                )

                var sampleIndex = 0L
                val twoPi = 2.0 * PI
                val chordDurationSec = 6.0
                val arpStepSec = 0.75

                while (running) {
                    for (i in chunk.indices) {
                        val t = sampleIndex.toDouble() / sampleRate
                        val chordIdx = ((t / chordDurationSec).toInt()) % padChords.size
                        val chordLocalT = t % chordDurationSec
                        val chordEnv = sin((chordLocalT / chordDurationSec) * PI).coerceIn(0.0, 1.0)

                        // Deep sub-bass drone
                        val bassF = bassNotes[chordIdx]
                        val bass = sin(twoPi * bassF * t) * 0.24 +
                            sin(twoPi * bassF * 2.0 * t) * 0.06

                        // Warm detuned ambient pad
                        var pad = 0.0
                        val voices = padChords[chordIdx]
                        for (v in voices.indices) {
                            val freq = voices[v]
                            val detune = 1.0 + (v - 1.5) * 0.0028
                            pad += sin(twoPi * freq * t) * 0.09
                            pad += sin(twoPi * freq * detune * t + 0.7) * 0.06
                        }
                        pad *= (0.45 + 0.55 * chordEnv)

                        // Soft crystalline cyberpunk arp pluck
                        val arpIdx = ((t / arpStepSec).toInt()) % arpNotes.size
                        val arpLocalT = t % arpStepSec
                        val arpEnv = exp(-arpLocalT * 5.2) * (1.0 - exp(-arpLocalT * 120.0))
                        val arpF = arpNotes[arpIdx]
                        val arp = (sin(twoPi * arpF * t) + 0.35 * sin(twoPi * arpF * 2.0 * t)) * arpEnv * 0.09

                        // Slow breathing LFO
                        val lfo = 0.75 + 0.25 * sin(twoPi * 0.11 * t)
                        val dry = ((bass + pad * lfo + arp) * 0.6).toFloat()

                        // Feedback delay shimmer
                        val delayed = delayBuf[delayIdx]
                        val wet = dry + delayed * 0.38f
                        delayBuf[delayIdx] = dry + delayed * 0.32f
                        delayIdx = (delayIdx + 1) % delaySize

                        // Soft clip & convert to 16-bit PCM
                        val clamped = (wet * 0.85f).coerceIn(-0.98f, 0.98f)
                        chunk[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                        sampleIndex++
                    }

                    if (running) {
                        track.write(chunk, 0, chunk.size)
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    @Synchronized
    private fun stopPlayback() {
        running = false
        _isPlaying.value = false
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Throwable) {
        } finally {
            audioTrack = null
        }
        workerThread = null
    }
}
