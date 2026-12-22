package app.tinks.tink.speaking

import com.google.gson.annotations.SerializedName

data class WordTiming(
    val word: String,
    val startMs: Double,
    val endMs: Double,
    val confidence: Double = 1.0,
) {
    val normalizedWord: String = ProsodyTextNormalizer.normalizeToken(word)
    val durationMs: Double get() = maxOf(20.0, endMs - startMs)
}

enum class PitchMovement {
    @SerializedName("rising") RISING,
    @SerializedName("falling") FALLING,
    @SerializedName("peak") PEAK,
    @SerializedName("flat") FLAT,
}

data class WordProsodyProfile(
    val word: String,
    val normalizedWord: String,
    val startMs: Double,
    val endMs: Double,
    val relativeDuration: Double,
    val prominence: Double,
    val meanSemitone: Double,
    val pitchSlope: Double,
    val pitchMovement: PitchMovement,
    val pauseAfterMs: Double,
    val isContentWord: Boolean,
)

data class TargetProsodyFingerprint(
    val frameHopMs: Double = 10.0,
    val trimmedDurationMs: Double = 0.0,
    val medianF0Hz: Double = 130.0,
    val pitchStdSemitones: Double = 0.0,
    val terminalSlopeSemitonesPerSec: Double = 0.0,
    val contour64: List<Double> = emptyList(),
    val energyContour64: List<Double> = emptyList(),
    val semitoneFrames: List<Double?> = emptyList(),
    val energyDbFrames: List<Double> = emptyList(),
    val words: List<WordProsodyProfile> = emptyList(),
)

data class SpeakingSentenceItem(
    val id: String,
    val packId: String,
    val order: Int,
    val text: String,
    val chineseMeaning: String,
    val prosodyFocus: String,
    val voiceName: String,
    val audioFilename: String,
    val fingerprint: TargetProsodyFingerprint,
)

data class SpeakingPack(
    val id: String,
    val title: String,
    val subtitle: String,
    val categoryBadge: String,
    val sentences: List<SpeakingSentenceItem>,
)

data class SpeakingCorpusManifest(
    val version: Int = 2,
    val generatedAt: String = "",
    val packs: List<SpeakingPack> = emptyList(),
)

enum class WordDiagnosticIssue {
    GOOD,
    WEAK_STRESS,
    EXTRA_STRESS,
    RUSHED,
    DRAGGED,
    EXTRA_PAUSE,
    MISSED_PAUSE,
    MISSED_WORD,
}

data class WordEvaluationResult(
    val index: Int,
    val word: String,
    val targetStress: Double,
    val userStress: Double,
    val durationRatio: Double,
    val pauseAfterMs: Double,
    val targetPauseAfterMs: Double,
    val pitchMovement: PitchMovement,
    val issue: WordDiagnosticIssue,
)

data class ProsodyDimensionScores(
    val intonation: Int,
    val stress: Int,
    val rhythm: Int,
    val timing: Int,
)

data class ProsodyEvaluationResult(
    val sentenceId: String,
    val overallScore: Int,
    val passed: Boolean,
    val passThreshold: Int,
    val dimensions: ProsodyDimensionScores,
    val completenessRatio: Double,
    val recognizedText: String,
    val words: List<WordEvaluationResult>,
    val targetContour64: List<Double>,
    val userContour64: List<Double>,
    val voiceCoachTip: String,
    val detailedFeedback: List<String>,
    val evaluatedAtEpochMs: Long = System.currentTimeMillis(),
)

data class ReviewBookmarkedItem(
    val sentence: SpeakingSentenceItem,
    val bestScore: Int,
    val latestResult: ProsodyEvaluationResult,
    val attemptsCount: Int,
)

enum class VoiceFeedbackCue(val assetFileName: String) {
    PASS("cue-pass.m4a"),
    INTONATION("cue-intonation.m4a"),
    STRESS("cue-stress.m4a"),
    RHYTHM("cue-rhythm.m4a"),
    TIMING("cue-timing.m4a"),
    INCOMPLETE("cue-incomplete.m4a"),
    SKIP("cue-skip.m4a"),
    COMPLETE("cue-complete.m4a"),
    PAUSED("cue-paused.m4a");

    companion object {
        fun forRetryResult(result: ProsodyEvaluationResult): VoiceFeedbackCue {
            if (result.completenessRatio < 0.70) return INCOMPLETE
            return listOf(
                INTONATION to result.dimensions.intonation,
                STRESS to result.dimensions.stress,
                RHYTHM to result.dimensions.rhythm,
                TIMING to result.dimensions.timing,
            ).minByOrNull { it.second }?.first ?: STRESS
        }
    }
}

enum class SpeakingTab {
    Practice,
    Scenarios,
    Review,
}

data class PersistedSpeakingState(
    val formatVersion: Int = 1,
    val selectedPackId: String? = null,
    val lastIndexByPackId: Map<String, Int> = emptyMap(),
    val passThreshold: Int = 80,
    val voiceHintsEnabled: Boolean = true,
    val bestScores: Map<String, Int> = emptyMap(),
    val completedSentenceIds: Set<String> = emptySet(),
    val reviewItems: List<ReviewBookmarkedItem> = emptyList(),
)

object ProsodyTextNormalizer {
    private val functionWords = setOf(
        "a", "an", "the", "to", "of", "for", "in", "on", "at", "by", "with",
        "from", "as", "into", "is", "am", "are", "was", "were", "be", "been",
        "do", "does", "did", "have", "has", "had", "can", "could", "will",
        "would", "shall", "should", "may", "might", "must", "and", "or", "but",
        "if", "so", "than", "that", "it", "its", "it's", "i", "you", "he",
        "she", "we", "they", "me", "him", "her", "us", "them", "my", "your",
        "his", "our", "their",
    )

    fun normalizeToken(raw: String): String {
        val lowered = raw.lowercase().replace('’', '\'').replace('‘', '\'')
        val filtered = buildString(lowered.length) {
            for (ch in lowered) {
                if (ch.isLetterOrDigit() || ch == '\'') append(ch)
            }
        }
        return filtered.trim('\'')
    }

    fun tokenizeScript(script: String): List<String> =
        script.trim()
            .split(Regex("\\s+"))
            .filter { normalizeToken(it).isNotEmpty() }

    fun isContentWord(raw: String): Boolean {
        val norm = normalizeToken(raw)
        if (norm.isEmpty()) return false
        if (norm.endsWith("n't")) return true
        return norm !in functionWords
    }

    fun estimatedSyllableCount(raw: String): Int {
        val norm = normalizeToken(raw).replace("'", "")
        if (norm.isEmpty()) return 1
        val vowels = setOf('a', 'e', 'i', 'o', 'u', 'y')
        var count = 0
        var prevVowel = false
        for (ch in norm) {
            val isV = ch in vowels
            if (isV && !prevVowel) count++
            prevVowel = isV
        }
        if (norm.endsWith("e") && !norm.endsWith("le") && count > 1) {
            count--
        }
        return maxOf(1, count)
    }
}
