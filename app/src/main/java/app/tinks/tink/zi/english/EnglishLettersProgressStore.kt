package app.tinks.tink.zi.english

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

interface EnglishLettersRepository {
    val snapshot: StateFlow<EnglishLettersSnapshot>
    fun recordReadHit(letter: Char)
    fun recordWriteHit(letter: Char)
    fun markNeedsReview(letter: Char)
    fun saveGameSpeed(speed: EnglishGameSpeed)
    fun saveGameCaseMode(caseMode: EnglishGameCaseMode)
    fun recordGameStageResult(
        stageNumber: Int,
        score: Int,
        stars: Int,
        missedLetters: List<Char>,
    ): EnglishLettersSnapshot
}

@Singleton
class EnglishLettersProgressStore @Inject constructor(
    @ApplicationContext context: Context,
) : EnglishLettersRepository {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _snapshot = MutableStateFlow(loadFromPrefs())
    override val snapshot: StateFlow<EnglishLettersSnapshot> = _snapshot.asStateFlow()

    @Synchronized
    override fun recordReadHit(letter: Char) {
        val upper = letter.uppercaseChar()
        if (upper !in ENGLISH_ALPHABET) return
        val current = _snapshot.value
        val existing = current.progressFor(upper)
        val updated = existing.copy(
            readCount = existing.readCount + 1,
            needsReview = false,
        )
        persistProgress(current, current.progress + (upper to updated))
    }

    @Synchronized
    override fun recordWriteHit(letter: Char) {
        val upper = letter.uppercaseChar()
        if (upper !in ENGLISH_ALPHABET) return
        val current = _snapshot.value
        val existing = current.progressFor(upper)
        val updated = existing.copy(
            writeCount = existing.writeCount + 1,
            needsReview = false,
        )
        persistProgress(current, current.progress + (upper to updated))
    }

    @Synchronized
    override fun markNeedsReview(letter: Char) {
        val upper = letter.uppercaseChar()
        if (upper !in ENGLISH_ALPHABET) return
        val current = _snapshot.value
        val existing = current.progressFor(upper)
        val updated = existing.copy(needsReview = true)
        persistProgress(current, current.progress + (upper to updated))
    }

    @Synchronized
    override fun saveGameSpeed(speed: EnglishGameSpeed) {
        prefs.edit().putString(KEY_GAME_SPEED, speed.name).apply()
        _snapshot.value = _snapshot.value.copy(gameSpeed = speed)
    }

    @Synchronized
    override fun saveGameCaseMode(caseMode: EnglishGameCaseMode) {
        prefs.edit().putString(KEY_GAME_CASE_MODE, caseMode.name).apply()
        _snapshot.value = _snapshot.value.copy(gameCaseMode = caseMode)
    }

    @Synchronized
    override fun recordGameStageResult(
        stageNumber: Int,
        score: Int,
        stars: Int,
        missedLetters: List<Char>,
    ): EnglishLettersSnapshot {
        val current = _snapshot.value
        val nextUnlocked = maxOf(current.highestUnlockedStage, stageNumber + 1)
        val nextBest = maxOf(current.bestScore, score)
        val updatedStars = current.stageStars.toMutableMap().apply {
            val prev = this[stageNumber] ?: 0
            this[stageNumber] = maxOf(prev, stars.coerceIn(1, 3))
        }
        val updatedProgress = current.progress.toMutableMap()
        val missedSet = missedLetters.map { it.uppercaseChar() }.filter { it in ENGLISH_ALPHABET }.toSet()
        for (missed in missedSet) {
            val prev = updatedProgress[missed] ?: EnglishLetterProgress(missed)
            updatedProgress[missed] = prev.copy(needsReview = true)
        }
        prefs.edit()
            .putInt(KEY_UNLOCKED_STAGE, nextUnlocked)
            .putInt(KEY_BEST_SCORE, nextBest)
            .putString(KEY_STAGE_STARS, encodeStars(updatedStars))
            .putString(KEY_LETTER_PROGRESS, encodeProgress(updatedProgress))
            .apply()

        return current.copy(
            progress = updatedProgress,
            highestUnlockedStage = nextUnlocked,
            bestScore = nextBest,
            stageStars = updatedStars,
        ).also { _snapshot.value = it }
    }

    private fun persistProgress(
        current: EnglishLettersSnapshot,
        nextMap: Map<Char, EnglishLetterProgress>,
    ) {
        prefs.edit()
            .putString(KEY_LETTER_PROGRESS, encodeProgress(nextMap))
            .apply()
        _snapshot.value = current.copy(progress = nextMap)
    }

    private fun loadFromPrefs(): EnglishLettersSnapshot {
        val unlocked = prefs.getInt(KEY_UNLOCKED_STAGE, 1).coerceAtLeast(1)
        val bestScore = prefs.getInt(KEY_BEST_SCORE, 0).coerceAtLeast(0)
        val speedName = prefs.getString(KEY_GAME_SPEED, EnglishGameSpeed.Slow.name)
        val speed = EnglishGameSpeed.entries.firstOrNull { it.name == speedName } ?: EnglishGameSpeed.Slow
        val caseName = prefs.getString(KEY_GAME_CASE_MODE, EnglishGameCaseMode.Mixed.name)
        val caseMode = EnglishGameCaseMode.entries.firstOrNull { it.name == caseName } ?: EnglishGameCaseMode.Mixed
        val stars = decodeStars(prefs.getString(KEY_STAGE_STARS, "").orEmpty())
        val progress = decodeProgress(prefs.getString(KEY_LETTER_PROGRESS, "").orEmpty())
        return EnglishLettersSnapshot(
            progress = progress,
            highestUnlockedStage = unlocked,
            bestScore = bestScore,
            stageStars = stars,
            gameSpeed = speed,
            gameCaseMode = caseMode,
        )
    }

    internal companion object {
        private const val PREFS_NAME = "zi_english_letters_prefs"
        private const val KEY_LETTER_PROGRESS = "letter_progress"
        private const val KEY_UNLOCKED_STAGE = "highest_unlocked_stage"
        private const val KEY_BEST_SCORE = "best_score"
        private const val KEY_STAGE_STARS = "stage_stars"
        private const val KEY_GAME_SPEED = "game_speed"
        private const val KEY_GAME_CASE_MODE = "game_case_mode"

        fun encodeProgress(progress: Map<Char, EnglishLetterProgress>): String =
            ENGLISH_ALPHABET.joinToString(",") { ch ->
                val item = progress[ch] ?: EnglishLetterProgress(ch)
                "${ch}:${item.readCount}:${item.writeCount}:${if (item.needsReview) 1 else 0}"
            }

        fun decodeProgress(raw: String): Map<Char, EnglishLetterProgress> {
            val base = ENGLISH_ALPHABET.associateWith { EnglishLetterProgress(it) }.toMutableMap()
            if (raw.isBlank()) return base
            raw.split(",").forEach { entry ->
                val parts = entry.split(":")
                if (parts.size != 4) return@forEach
                val ch = parts[0].singleOrNull()?.uppercaseChar() ?: return@forEach
                if (ch !in ENGLISH_ALPHABET) return@forEach
                val readCount = parts[1].toIntOrNull()?.coerceAtLeast(0) ?: 0
                val writeCount = parts[2].toIntOrNull()?.coerceAtLeast(0) ?: 0
                val needsReview = parts[3] == "1"
                base[ch] = EnglishLetterProgress(
                    letter = ch,
                    readCount = readCount,
                    writeCount = writeCount,
                    needsReview = needsReview,
                )
            }
            return base
        }

        fun encodeStars(stars: Map<Int, Int>): String =
            stars.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }

        fun decodeStars(raw: String): Map<Int, Int> {
            if (raw.isBlank()) return emptyMap()
            return raw.split(",")
                .mapNotNull { entry ->
                    val parts = entry.split(":")
                    if (parts.size != 2) return@mapNotNull null
                    val stage = parts[0].toIntOrNull() ?: return@mapNotNull null
                    val star = parts[1].toIntOrNull() ?: return@mapNotNull null
                    stage to star.coerceIn(1, 3)
                }
                .toMap()
        }
    }
}
