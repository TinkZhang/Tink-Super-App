package app.tinks.tink.speaking

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

enum class EarconKind {
    READY_TO_SPEAK,
    PASSED,
    RETRY,
    AUTO_SKIPPED,
    SESSION_COMPLETE,
}

sealed interface MicCaptureOutcome {
    data class Captured(val samples16k: FloatArray) : MicCaptureOutcome
    data object SilenceTimeout : MicCaptureOutcome
    data object PermissionDenied : MicCaptureOutcome
    data class Error(val message: String) : MicCaptureOutcome
}

interface SpeakingAudioEngine {
    suspend fun playSentenceAudio(audioFilename: String)
    suspend fun playVoiceCue(cue: VoiceFeedbackCue)
    suspend fun playEarcon(kind: EarconKind)
    suspend fun recordUtterance(onMeter: (level: Float, hasSpoken: Boolean) -> Unit): MicCaptureOutcome
    fun updateForegroundSession(title: String, subtitle: String, isPlaying: Boolean) {}
    fun stopForegroundSession() {}
    fun stopAll()
}

@Singleton
class AndroidSpeakingAudioEngine @Inject constructor(
    @ApplicationContext private val context: Context,
) : SpeakingAudioEngine {
    @Volatile
    private var activePlayer: MediaPlayer? = null

    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    private var stopRequested: Boolean = false

    override suspend fun playSentenceAudio(audioFilename: String) {
        playAssetPath("${AssetSpeakingRepository.AUDIO_ASSET_PREFIX}$audioFilename")
    }

    override suspend fun playVoiceCue(cue: VoiceFeedbackCue) {
        playAssetPath("${AssetSpeakingRepository.CUES_ASSET_PREFIX}${cue.assetFileName}")
    }

    private suspend fun playAssetPath(assetPath: String) = withContext(Dispatchers.IO) {
        stopActivePlayer()
        val afd = runCatching { context.assets.openFd(assetPath) }.getOrNull() ?: return@withContext
        val player = MediaPlayer()
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            player.prepare()
            activePlayer = player
            val durationMs = player.duration.coerceAtLeast(150).toLong()

            suspendCancellableCoroutine { cont ->
                player.setOnCompletionListener {
                    if (cont.isActive) cont.resume(Unit)
                }
                player.setOnErrorListener { _, _, _ ->
                    if (cont.isActive) cont.resume(Unit)
                    true
                }
                cont.invokeOnCancellation {
                    runCatching { player.stop() }
                }
                player.start()
            }
            // Brief guard if completion fired early
            if (durationMs < 50L) delay(50L)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            runCatching { afd.close() }
        } finally {
            stopActivePlayer()
        }
    }

    override suspend fun playEarcon(kind: EarconKind) = withContext(Dispatchers.IO) {
        stopActiveTrack()
        val sampleRate = 16_000
        val pcm16 = synthesizeEarconPcm16(kind, sampleRate)
        if (pcm16.isEmpty()) return@withContext
        val byteCount = pcm16.size * 2
        val durationMs = (pcm16.size * 1000L) / sampleRate

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(maxOf(byteCount, AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return@withContext

        try {
            activeTrack = track
            track.write(pcm16, 0, pcm16.size)
            track.play()
            delay(durationMs + 35L)
        } finally {
            stopActiveTrack()
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun recordUtterance(
        onMeter: (level: Float, hasSpoken: Boolean) -> Unit,
    ): MicCaptureOutcome = withContext(Dispatchers.IO) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return@withContext MicCaptureOutcome.PermissionDenied

        val sampleRate = 16_000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
        if (minBuf <= 0) return@withContext MicCaptureOutcome.Error("麦克风硬件不可用")

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val supportsUnprocessed = audioManager
            ?.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED)
            ?.equals("true", ignoreCase = true) == true
        val preferredSource = if (supportsUnprocessed) {
            MediaRecorder.AudioSource.UNPROCESSED
        } else {
            MediaRecorder.AudioSource.VOICE_RECOGNITION
        }

        val recorder = runCatching {
            AudioRecord(preferredSource, sampleRate, channelConfig, encoding, maxOf(minBuf * 2, 6400))
        }.getOrNull()?.takeIf { it.state == AudioRecord.STATE_INITIALIZED }
            ?: runCatching {
                AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, sampleRate, channelConfig, encoding, maxOf(minBuf * 2, 6400))
            }.getOrNull()?.takeIf { it.state == AudioRecord.STATE_INITIALIZED }
            ?: return@withContext MicCaptureOutcome.Error("无法初始化麦克风录音")

        stopRequested = false
        val chunkSamples = 1600 // 100 ms per chunk at 16 kHz
        val shortBuf = ShortArray(chunkSamples)
        val collected = ArrayList<Float>(sampleRate * 5)

        val speechRmsThreshold = 0.013f
        val onsetRequiredChunks = 2
        val trailingSilenceMs = 850L
        val noSpeechTimeoutMs = 4200L
        val maxUtteranceMs = 8500L

        var speechChunks = 0
        var hasDetectedSpeech = false
        val startMs = System.currentTimeMillis()
        var lastSpeechMs = startMs

        try {
            recorder.startRecording()
            while (coroutineContext.isActive && !stopRequested) {
                val read = recorder.read(shortBuf, 0, chunkSamples)
                if (read <= 0) {
                    delay(15L)
                    continue
                }
                var sumSq = 0.0
                for (i in 0 until read) {
                    val f = shortBuf[i] / 32768f
                    collected.add(f)
                    sumSq += (f * f).toDouble()
                }
                val rms = sqrt(sumSq / read).toFloat()
                val now = System.currentTimeMillis()

                if (rms >= speechRmsThreshold) {
                    speechChunks++
                    lastSpeechMs = now
                    if (speechChunks >= onsetRequiredChunks) {
                        hasDetectedSpeech = true
                    }
                }

                onMeter(min(1f, rms * 9.5f), hasDetectedSpeech)

                val elapsed = now - startMs
                if (!hasDetectedSpeech && elapsed >= noSpeechTimeoutMs) {
                    return@withContext MicCaptureOutcome.SilenceTimeout
                }
                if (hasDetectedSpeech && ((now - lastSpeechMs) >= trailingSilenceMs || elapsed >= maxUtteranceMs)) {
                    val out = FloatArray(collected.size)
                    for (i in collected.indices) out[i] = collected[i]
                    return@withContext MicCaptureOutcome.Captured(out)
                }
            }
            if (hasDetectedSpeech && collected.size >= 3600) {
                val out = FloatArray(collected.size)
                for (i in collected.indices) out[i] = collected[i]
                return@withContext MicCaptureOutcome.Captured(out)
            }
            MicCaptureOutcome.SilenceTimeout
        } finally {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }
    }

    override fun updateForegroundSession(title: String, subtitle: String, isPlaying: Boolean) {
        SpeakingHandsFreeService.startOrUpdate(
            context = context,
            title = title,
            subtitle = subtitle,
            isPlaying = isPlaying,
        )
    }

    override fun stopForegroundSession() {
        SpeakingHandsFreeService.stop(context)
    }

    override fun stopAll() {
        stopRequested = true
        stopActivePlayer()
        stopActiveTrack()
    }

    private fun stopActivePlayer() {
        val p = activePlayer
        activePlayer = null
        if (p != null) {
            runCatching { if (p.isPlaying) p.stop() }
            runCatching { p.release() }
        }
    }

    private fun stopActiveTrack() {
        val t = activeTrack
        activeTrack = null
        if (t != null) {
            runCatching { t.stop() }
            runCatching { t.release() }
        }
    }

    companion object {
        internal fun synthesizeEarconPcm16(kind: EarconKind, sampleRate: Int): ShortArray {
            val notes: List<Triple<Double, Double, Double>> = when (kind) {
                EarconKind.READY_TO_SPEAK -> listOf(Triple(880.0, 0.085, 0.22))
                EarconKind.PASSED -> listOf(
                    Triple(523.25, 0.08, 0.22),
                    Triple(659.25, 0.08, 0.24),
                    Triple(783.99, 0.15, 0.26),
                )
                EarconKind.RETRY -> listOf(
                    Triple(440.0, 0.10, 0.20),
                    Triple(349.23, 0.14, 0.20),
                )
                EarconKind.AUTO_SKIPPED -> listOf(
                    Triple(587.33, 0.08, 0.20),
                    Triple(523.25, 0.08, 0.18),
                    Triple(659.25, 0.12, 0.20),
                )
                EarconKind.SESSION_COMPLETE -> listOf(
                    Triple(523.25, 0.09, 0.22),
                    Triple(659.25, 0.09, 0.22),
                    Triple(783.99, 0.09, 0.24),
                    Triple(1046.50, 0.22, 0.26),
                )
            }
            val totalSamples = (notes.sumOf { it.second } * sampleRate).toInt() + (0.02 * sampleRate).toInt()
            val out = ShortArray(totalSamples)
            var cursor = 0
            for ((freq, durSec, gain) in notes) {
                val count = min((durSec * sampleRate).toInt(), out.size - cursor)
                var phase = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / count.toDouble()
                    val attack = min(1.0, i.toDouble() / maxOf(1.0, 0.008 * sampleRate))
                    val env = attack * exp(-3.4 * t) * gain
                    phase += 2.0 * PI * freq / sampleRate
                    val wave = (0.78 * sin(phase) + 0.22 * sin(2.0 * phase)) * env
                    out[cursor + i] = (wave * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
                }
                cursor += count
            }
            return out
        }
    }
}
