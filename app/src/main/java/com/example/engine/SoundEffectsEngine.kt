package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.BiometricSoundProfile
import com.example.model.FingerprintAnimationDesign
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure-Kotlin PCM audio synthesizer generating unique zero-latency sound effects
 * for each of the 100+ fingerprint animations without shipping 100 audio files.
 */
object SoundEffectsEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private const val SAMPLE_RATE = 22050

    fun playBiometricSound(design: FingerprintAnimationDesign) {
        scope.launch {
            runCatching {
                val samples = synthesize(design.soundProfile, design.pitchMultiplier)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                // Release after playback completes (~420ms)
                kotlinx.coroutines.delay(480)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthesize(profile: BiometricSoundProfile, pitchMultiplier: Float): ShortArray {
        val durationSec = 0.36f
        val count = (SAMPLE_RATE * durationSec).toInt()
        val buffer = ShortArray(count)
        val f0 = profile.baseHz * pitchMultiplier.coerceIn(0.75f, 1.45f)

        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val env = (1f - exp(-t * 85f)) * exp(-t * 7.5f)
            val signal = when (profile) {
                BiometricSoundProfile.LIQUID_CHIME -> {
                    val glide = f0 * (1f + 0.12f * sin(2f * PI.toFloat() * 6f * t))
                    0.55f * sin(2f * PI.toFloat() * glide * t) +
                        0.32f * sin(2f * PI.toFloat() * (f0 * 1.5f) * t) +
                        0.15f * sin(2f * PI.toFloat() * (f0 * 2.0f) * t)
                }
                BiometricSoundProfile.CRYSTAL_BELL -> {
                    0.50f * sin(2f * PI.toFloat() * f0 * t) +
                        0.35f * sin(2f * PI.toFloat() * (f0 * 2.41f) * t) +
                        0.20f * sin(2f * PI.toFloat() * (f0 * 3.85f) * t)
                }
                BiometricSoundProfile.CYBER_PULSE -> {
                    val step = if (t < 0.11f) f0 else f0 * 1.25f
                    val sq = if (sin(2f * PI.toFloat() * step * t) > 0) 0.5f else -0.5f
                    0.55f * sin(2f * PI.toFloat() * step * t) + 0.25f * sq
                }
                BiometricSoundProfile.SUB_BASS -> {
                    val sweep = f0 * (1.35f - t * 1.1f).coerceAtLeast(0.7f)
                    0.85f * sin(2f * PI.toFloat() * sweep * t) +
                        0.25f * sin(2f * PI.toFloat() * (sweep * 2f) * t)
                }
                BiometricSoundProfile.QUANTUM_SPARK -> {
                    val arp = when {
                        t < 0.08f -> f0
                        t < 0.16f -> f0 * 1.25f
                        else -> f0 * 1.5f
                    }
                    0.65f * sin(2f * PI.toFloat() * arp * t) +
                        0.25f * sin(2f * PI.toFloat() * (arp * 2f) * t)
                }
                BiometricSoundProfile.SOFT_MARIMBA -> {
                    0.75f * sin(2f * PI.toFloat() * f0 * t) +
                        0.25f * sin(2f * PI.toFloat() * (f0 * 4f) * t) * exp(-t * 18f)
                }
                BiometricSoundProfile.SCIFI_WARP -> {
                    val warp = f0 * (0.85f + t * 2.1f)
                    0.6f * sin(2f * PI.toFloat() * warp * t) +
                        0.3f * sin(2f * PI.toFloat() * (warp * 1.5f) * t)
                }
                BiometricSoundProfile.ZEN_BOWL -> {
                    0.60f * sin(2f * PI.toFloat() * f0 * t) +
                        0.25f * sin(2f * PI.toFloat() * (f0 * 1.007f) * t) +
                        0.15f * sin(2f * PI.toFloat() * (f0 * 2.0f) * t)
                }
                BiometricSoundProfile.HOLO_SHIMMER -> {
                    val mod = sin(2f * PI.toFloat() * 14f * t) * 18f
                    0.55f * sin(2f * PI.toFloat() * (f0 + mod) * t) +
                        0.35f * sin(2f * PI.toFloat() * (f0 * 1.33f) * t)
                }
                BiometricSoundProfile.RETRO_SYNTH -> {
                    val sweep = if (t < 0.12f) f0 * 0.75f else f0
                    0.55f * sin(2f * PI.toFloat() * sweep * t) +
                        0.30f * sin(2f * PI.toFloat() * (sweep * 2f) * t)
                }
            }
            val clamped = (signal * env * 0.65f).coerceIn(-1f, 1f)
            buffer[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }
}
