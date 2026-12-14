package app.tinks.tink.zi.english

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.recognition.Ink
import com.google.mlkit.vision.digitalink.recognition.RecognitionContext
import com.google.mlkit.vision.digitalink.recognition.WritingArea
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

data class EnglishInkPoint(val x: Float, val y: Float, val timeMillis: Long)

enum class EnglishInkModelState { Loading, Ready, Failed }

/**
 * Letters whose uppercase and lowercase glyph shapes are visually identical when handwritten
 * in isolation, so strict case mode should not unfairly reject a 7-year-old's drawing.
 */
private val CASE_AMBIGUOUS_SHAPES: Set<Char> = setOf('C', 'K', 'O', 'P', 'S', 'U', 'V', 'W', 'X', 'Z')

internal fun filterEnglishInkCandidates(
    rawCandidates: List<String>,
    caseMode: EnglishWriteCaseMode,
): List<String> = rawCandidates.asSequence()
    .map(String::trim)
    .filter { it.length == 1 && (it[0] in 'A'..'Z' || it[0] in 'a'..'z') }
    .map {
        when (caseMode) {
            EnglishWriteCaseMode.AnyCase -> it.uppercase()
            EnglishWriteCaseMode.Upper, EnglishWriteCaseMode.Lower -> it
        }
    }
    .distinct()
    .take(5)
    .toList()

internal fun doesEnglishInkMatch(
    targetLetter: Char,
    candidates: List<String>,
    caseMode: EnglishWriteCaseMode,
): Boolean {
    val upperTarget = targetLetter.uppercaseChar()
    val lowerTarget = targetLetter.lowercaseChar()
    // Check top-3 candidates so slight handwriting variation on a 7-year-old's strokes stays friendly.
    val top = candidates.take(3)
    return when (caseMode) {
        EnglishWriteCaseMode.AnyCase -> top.any { it.length == 1 && it[0].uppercaseChar() == upperTarget }
        EnglishWriteCaseMode.Upper -> {
            if (upperTarget in CASE_AMBIGUOUS_SHAPES) {
                top.any { it.length == 1 && it[0].uppercaseChar() == upperTarget }
            } else {
                top.any { it == upperTarget.toString() }
            }
        }
        EnglishWriteCaseMode.Lower -> {
            if (upperTarget in CASE_AMBIGUOUS_SHAPES) {
                top.any { it.length == 1 && it[0].uppercaseChar() == upperTarget }
            } else {
                top.any { it == lowerTarget.toString() }
            }
        }
    }
}

interface EnglishInkRecognizer {
    suspend fun ensureModelReady()
    suspend fun recognize(strokes: List<List<EnglishInkPoint>>): List<String>
    fun close()
}

@Singleton
class MlKitEnglishInkRecognizer @Inject constructor() : EnglishInkRecognizer {
    private val model = DigitalInkRecognitionModel.builder(DigitalInkRecognitionModelIdentifier.EN_US).build()
    private val manager = RemoteModelManager.getInstance()
    private val recognizer = lazy {
        DigitalInkRecognition.getClient(DigitalInkRecognizerOptions.builder(model).build())
    }

    override suspend fun ensureModelReady() {
        if (!manager.isModelDownloaded(model).await()) {
            manager.download(model, DownloadConditions.Builder().build()).await()
        }
    }

    override suspend fun recognize(strokes: List<List<EnglishInkPoint>>): List<String> {
        val inkBuilder = Ink.builder()
        for (points in strokes) {
            val strokeBuilder = Ink.Stroke.builder()
            for (point in points) {
                strokeBuilder.addPoint(Ink.Point.create(point.x, point.y, point.timeMillis))
            }
            inkBuilder.addStroke(strokeBuilder.build())
        }
        val context = RecognitionContext.builder()
            .setPreContext("")
            .setWritingArea(WritingArea(1f, 1f))
            .build()
        val result = recognizer.value.recognize(inkBuilder.build(), context).await()
        return result.candidates.map { it.text }
    }

    override fun close() {
        if (recognizer.isInitialized()) {
            recognizer.value.close()
        }
    }
}
