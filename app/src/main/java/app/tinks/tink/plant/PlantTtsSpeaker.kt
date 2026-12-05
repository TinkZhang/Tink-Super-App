package app.tinks.tink.plant

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class PlantTtsSpeaker(context: Context) {
    private var ready = false
    private var pendingText: String? = null
    private val tts = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            ttsInstance?.language = Locale.SIMPLIFIED_CHINESE
            ttsInstance?.setSpeechRate(0.92f)
            pendingText?.let { text ->
                pendingText = null
                speak(text)
            }
        }
    }
    private val ttsInstance: TextToSpeech? get() = tts

    fun speak(text: String) {
        if (text.isBlank()) return
        if (!ready) {
            pendingText = text
            return
        }
        tts.stop()
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "plant_dex_tts")
    }

    fun stop() {
        pendingText = null
        if (ready) {
            tts.stop()
        }
    }

    fun release() {
        pendingText = null
        tts.stop()
        tts.shutdown()
    }
}
