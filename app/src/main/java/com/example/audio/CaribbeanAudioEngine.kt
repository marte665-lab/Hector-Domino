package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight procedural Caribbean merengue/son groove & domino wood-slam SFX synthesizer.
 * Zero external audio assets or network streams required.
 */
class CaribbeanAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null

    @Volatile
    private var musicEnabled: Boolean = true

    @Volatile
    private var sfxEnabled: Boolean = true

    @Volatile
    private var musicVolume: Float = 0.55f

    private var isForeground: Boolean = true

    fun updateSettings(music: Boolean, sfx: Boolean, volume: Float) {
        musicEnabled = music
        sfxEnabled = sfx
        musicVolume = volume.coerceIn(0f, 1f)
        syncMusicPlayback()
    }

    fun setForeground(foreground: Boolean) {
        isForeground = foreground
        syncMusicPlayback()
    }

    private fun syncMusicPlayback() {
        if (isForeground && musicEnabled && musicVolume > 0.01f) {
            if (musicJob?.isActive != true) {
                startMusicLoop()
            }
        } else {
            stopMusicLoop()
        }
    }

    private fun startMusicLoop() {
        stopMusicLoop()
        musicJob = scope.launch {
            val sampleRate = 22050
            // 4-bar warm Caribbean acoustic marimba + clave + bass groove (~4.0 seconds)
            val totalSamples = sampleRate * 4
            val buffer = ShortArray(totalSamples)

            // Merengue / Caribbean progression: Cmaj -> G7 -> Am -> F (warm tropical marimba notes)
            val chordRoots = doubleArrayOf(130.81, 98.00, 110.00, 87.31)
            val melodyNotes = doubleArrayOf(
                523.25, 659.25, 783.99, 659.25,
                587.33, 698.46, 783.99, 587.33,
                523.25, 659.25, 880.00, 659.25,
                523.25, 698.46, 659.25, 523.25,
            )
            // Son/Merengue 16th-step clave & güira hits
            val claveSteps = booleanArrayOf(true, false, false, true, false, false, true, false, false, false, true, false, true, false, false, false)

            val stepSamples = totalSamples / 16
            for (i in 0 until totalSamples) {
                val step = (i / stepSamples).coerceIn(0, 15)
                val stepLocalT = (i % stepSamples).toDouble() / sampleRate
                val bar = step / 4
                val barLocalT = (i % (totalSamples / 4)).toDouble() / sampleRate

                // Warm bass pulse on beats 1 and 3 of each bar
                val bassFreq = chordRoots[bar]
                val bassEnv = exp(-barLocalT * 3.8)
                val bass = sin(2.0 * PI * bassFreq * (i.toDouble() / sampleRate)) * bassEnv * 0.28

                // Marimba melody pluck
                val melFreq = melodyNotes[step]
                val melEnv = exp(-stepLocalT * 11.0)
                val mel = (sin(2.0 * PI * melFreq * stepLocalT) * 0.65 +
                    sin(4.0 * PI * melFreq * stepLocalT) * 0.15) * melEnv * 0.24

                // Soft wood clave accent
                val clave = if (claveSteps[step] && stepLocalT < 0.045) {
                    sin(2.0 * PI * 1950.0 * stepLocalT) * exp(-stepLocalT * 70.0) * 0.14
                } else 0.0

                val mixed = ((bass + mel + clave) * 0.65).coerceIn(-0.95, 0.95)
                buffer[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
            }

            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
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
                    .setBufferSizeInBytes(maxOf(minBuf, 4096))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                musicTrack = track
                track.play()

                var offset = 0
                val chunk = 2048
                val scaled = ShortArray(chunk)
                while (isActive && musicEnabled && isForeground) {
                    val vol = musicVolume * 0.45f
                    for (j in 0 until chunk) {
                        val src = buffer[(offset + j) % totalSamples]
                        scaled[j] = (src * vol).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                    offset = (offset + chunk) % totalSamples
                    track.write(scaled, 0, chunk)
                }
            } catch (_: Throwable) {
                // Ignore audio hardware failures on headless devices
            }
        }
    }

    private fun stopMusicLoop() {
        musicJob?.cancel()
        musicJob = null
        try {
            musicTrack?.pause()
            musicTrack?.flush()
            musicTrack?.release()
        } catch (_: Throwable) {
        }
        musicTrack = null
    }

    fun playTileSlam() {
        if (!sfxEnabled) return
        playShortTone(freq = 210.0, durationMs = 75, decay = 48.0, addHarmonic = 680.0, gain = 0.65f)
    }

    fun playPassTick() {
        if (!sfxEnabled) return
        playShortTone(freq = 360.0, durationMs = 55, decay = 65.0, addHarmonic = 0.0, gain = 0.35f)
    }

    fun playCapicuaFanfare() {
        if (!sfxEnabled) return
        scope.launch {
            playToneBlocking(523.25, 90, 18.0, 1046.5, 0.55f)
            playToneBlocking(659.25, 90, 18.0, 1318.5, 0.55f)
            playToneBlocking(783.99, 170, 10.0, 1567.98, 0.65f)
        }
    }

    private fun playShortTone(freq: Double, durationMs: Int, decay: Double, addHarmonic: Double, gain: Float) {
        scope.launch {
            playToneBlocking(freq, durationMs, decay, addHarmonic, gain)
        }
    }

    private fun playToneBlocking(freq: Double, durationMs: Int, decay: Double, addHarmonic: Double, gain: Float) {
        try {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * decay)
                val base = sin(2.0 * PI * freq * t)
                val harm = if (addHarmonic > 0) sin(2.0 * PI * addHarmonic * t) * 0.4 else 0.0
                val v = ((base + harm) * env * gain).coerceIn(-0.95, 0.95)
                samples[i] = (v * Short.MAX_VALUE).toInt().toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(samples.size * 2, 2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 20L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
        }
    }

    fun release() {
        stopMusicLoop()
    }
}
