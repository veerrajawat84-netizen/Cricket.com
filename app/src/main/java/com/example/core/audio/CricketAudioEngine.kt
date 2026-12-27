package com.example.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import com.example.core.model.CommentaryLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural SFX synthesizer (bat crack, stump shatter, bounce thud, crowd cheer, umpire chime)
 * plus dual-language Hindi & English TextToSpeech live commentary.
 */
class CricketAudioEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val sampleRate = 22050

    var sfxEnabled: Boolean = true
    var sfxVolume: Float = 0.85f
    var hapticsEnabled: Boolean = true
    var commentaryLanguage: CommentaryLanguage = CommentaryLanguage.ENGLISH

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = (status == TextToSpeech.SUCCESS)
                applyTtsLocale()
            }
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    private fun applyTtsLocale() {
        val engine = tts ?: return
        if (!ttsReady) return
        val locale = when (commentaryLanguage) {
            CommentaryLanguage.HINDI -> Locale.forLanguageTag("hi-IN")
            CommentaryLanguage.ENGLISH -> Locale.forLanguageTag("en-IN")
            CommentaryLanguage.OFF -> return
        }
        val res = engine.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.language = Locale.US
        }
        engine.setSpeechRate(1.06f)
    }

    fun updateSettings(
        language: CommentaryLanguage,
        sfxEnabled: Boolean,
        sfxVolume: Float,
        hapticsEnabled: Boolean
    ) {
        val langChanged = this.commentaryLanguage != language
        this.commentaryLanguage = language
        this.sfxEnabled = sfxEnabled
        this.sfxVolume = sfxVolume
        this.hapticsEnabled = hapticsEnabled
        if (langChanged) {
            if (language == CommentaryLanguage.OFF) {
                tts?.stop()
            } else {
                applyTtsLocale()
            }
        }
    }

    fun speakCommentary(english: String, hindi: String) {
        if (!ttsReady || commentaryLanguage == CommentaryLanguage.OFF) return
        val line = if (commentaryLanguage == CommentaryLanguage.HINDI) hindi else english
        if (line.isBlank()) return
        try {
            tts?.speak(line, TextToSpeech.QUEUE_FLUSH, null, "comm_${System.nanoTime()}")
        } catch (_: Exception) {
            // Gracefully ignore if device TTS engine is unavailable
        }
    }

    fun playBatCrack(strength: Float = 1f) {
        if (!sfxEnabled) return
        vibrate(if (strength > 0.9f) 38L else 18L)
        scope.launch {
            val dur = (sampleRate * 0.14).toInt()
            val samples = ShortArray(dur)
            for (i in 0 until dur) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 42f)
                val knock = sin(2.0 * PI * 480.0 * t) * 0.65 +
                    sin(2.0 * PI * 1120.0 * t) * 0.35 +
                    (Random.nextFloat() * 2f - 1f) * exp(-t * 140f) * 0.5
                samples[i] = (knock * env * 28000f * strength.coerceIn(0.4f, 1f) * sfxVolume)
                    .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(samples)
        }
    }

    fun playEdgeSnick() {
        if (!sfxEnabled) return
        vibrate(12L)
        scope.launch {
            val dur = (sampleRate * 0.06).toInt()
            val samples = ShortArray(dur)
            for (i in 0 until dur) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 95f)
                val click = sin(2.0 * PI * 1950.0 * t) * 0.5 + (Random.nextFloat() * 2f - 1f) * 0.5
                samples[i] = (click * env * 19000f * sfxVolume)
                    .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(samples)
        }
    }

    fun playPitchBounce() {
        if (!sfxEnabled) return
        scope.launch {
            val dur = (sampleRate * 0.08).toInt()
            val samples = ShortArray(dur)
            for (i in 0 until dur) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 58f)
                val thud = sin(2.0 * PI * 155.0 * t) * 0.8 + (Random.nextFloat() * 2f - 1f) * 0.2
                samples[i] = (thud * env * 15000f * sfxVolume)
                    .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(samples)
        }
    }

    fun playStumpShatter() {
        if (!sfxEnabled) return
        vibrate(65L)
        scope.launch {
            val dur = (sampleRate * 0.36).toInt()
            val samples = ShortArray(dur)
            for (i in 0 until dur) {
                val t = i.toFloat() / sampleRate
                val env1 = exp(-t * 28f)
                val env2 = if (t > 0.06f) exp(-(t - 0.06f) * 34f) * 0.7f else 0f
                val env3 = if (t > 0.14f) exp(-(t - 0.14f) * 40f) * 0.5f else 0f
                val wood = sin(2.0 * PI * 640.0 * t) * 0.5 +
                    sin(2.0 * PI * 1280.0 * t) * 0.35 +
                    (Random.nextFloat() * 2f - 1f) * 0.45
                val amp = wood * (env1 + env2 + env3) * 26000f * sfxVolume
                samples[i] = amp.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(samples)
        }
    }

    fun playCrowdCheer(intensity: Float = 0.8f) {
        if (!sfxEnabled) return
        scope.launch {
            val dur = (sampleRate * 1.15).toInt()
            val samples = ShortArray(dur)
            var lp = 0f
            for (i in 0 until dur) {
                val t = i.toFloat() / sampleRate
                val attack = (t / 0.18f).coerceAtMost(1f)
                val decay = exp(-(t - 0.18f).coerceAtLeast(0f) * 1.8f)
                val env = attack * decay
                val white = Random.nextFloat() * 2f - 1f
                lp += (white - lp) * 0.16f
                val roar = (lp * 0.8f + white * 0.2f) * (0.85f + 0.15f * sin(2.0 * PI * 5.0 * t).toFloat())
                val amp = roar * env * 22000f * intensity.coerceIn(0.2f, 1f) * sfxVolume
                samples[i] = amp.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(samples)
        }
    }

    fun playUmpireChime() {
        if (!sfxEnabled) return
        scope.launch {
            val dur = (sampleRate * 0.28).toInt()
            val samples = ShortArray(dur)
            for (i in 0 until dur) {
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 10f)
                val tone = sin(2.0 * PI * 587.33 * t) * 0.5 + sin(2.0 * PI * 880.0 * t) * 0.5
                samples[i] = (tone * env * 14000f * sfxVolume)
                    .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(samples)
        }
    }

    private fun playPcm(samples: ShortArray) {
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val byteSize = maxOf(minBuf, samples.size * 2)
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
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
            track.stop()
            track.release()
        } catch (_: Exception) {
            // Safe fallback on headless or muted audio environments
        }
    }

    private fun vibrate(ms: Long) {
        if (!hapticsEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                v?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                @Suppress("DEPRECATION")
                v?.vibrate(ms)
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        scope.cancel()
    }
}
