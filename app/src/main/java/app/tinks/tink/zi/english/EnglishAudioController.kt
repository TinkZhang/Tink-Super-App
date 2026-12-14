package app.tinks.tink.zi.english

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.tinks.tink.R
import java.util.Locale

/** Device-local English TextToSpeech plus 8-bit chiptune SoundPool effects for A-Z learning. */
class EnglishAudioController(context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pool = SoundPool.Builder()
        .setMaxStreams(5)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val loaded = mutableSetOf<Int>()
    private val missileLaunchId: Int
    private val fireworkId: Int
    private val missId: Int
    private val clearId: Int

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingUtterance: String? = null
    private var closed = false

    var ttsUnavailable by mutableStateOf(false)
        private set

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) loaded.add(sampleId)
        }
        missileLaunchId = pool.load(context, R.raw.zi_missile_launch, 1)
        fireworkId = pool.load(context, R.raw.zi_game_firework, 1)
        missId = pool.load(context, R.raw.zi_game_miss, 1)
        clearId = pool.load(context, R.raw.zi_game_clear, 1)

        tts = TextToSpeech(context.applicationContext) { status ->
            mainHandler.post {
                if (closed) {
                    tts?.shutdown()
                    tts = null
                    return@post
                }
                val engine = tts
                val ready = if (status == TextToSpeech.SUCCESS && engine != null) {
                    val offlineEnVoice = engine.voices?.firstOrNull {
                        it.locale.language.equals("en", ignoreCase = true) &&
                            !it.isNetworkConnectionRequired &&
                            TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features
                    }
                    if (offlineEnVoice != null && engine.setVoice(offlineEnVoice) == TextToSpeech.SUCCESS) {
                        engine.setSpeechRate(0.85f)
                        true
                    } else {
                        val langResult = engine.setLanguage(Locale.US)
                        val ok = langResult != TextToSpeech.LANG_MISSING_DATA &&
                            langResult != TextToSpeech.LANG_NOT_SUPPORTED
                        if (ok) engine.setSpeechRate(0.85f)
                        ok
                    }
                } else false

                ttsReady = ready
                ttsUnavailable = !ready
                val queued = pendingUtterance
                pendingUtterance = null
                if (ready && queued != null) {
                    engine?.speak(queued, TextToSpeech.QUEUE_FLUSH, null, "english-letter-tts")
                }
            }
        }
    }

    fun speakLetter(letter: Char, casePrompt: EnglishWriteCaseMode? = null) {
        if (closed) return
        val upper = letter.uppercaseChar()
        val text = when (casePrompt) {
            EnglishWriteCaseMode.Upper -> "Capital $upper"
            EnglishWriteCaseMode.Lower -> "Lowercase $upper"
            EnglishWriteCaseMode.AnyCase, null -> upper.toString()
        }
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "english-letter-tts")
        } else {
            pendingUtterance = text
        }
    }

    fun playMissileLaunch() = playSound(missileLaunchId, 0.72f)

    fun playFirework() = playSound(fireworkId, 0.7f)

    fun playMiss() = playSound(missId, 0.55f)

    fun playStageClear() = playSound(clearId, 0.75f)

    private fun playSound(soundId: Int, volume: Float) {
        if (!closed && soundId in loaded) {
            pool.play(soundId, volume, volume, 1, 0, 1f)
        }
    }

    fun close() {
        if (!closed) {
            closed = true
            ttsReady = false
            pendingUtterance = null
            pool.release()
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
    }
}
