package app.tinks.tink.zi.english

import androidx.compose.ui.graphics.Color

val ENGLISH_ALPHABET: List<Char> = ('A'..'Z').toList()

data class EnglishLetterSpec(
    val letter: Char,
    val ipa: String,
)

object EnglishAlphabetCatalog {
    val specs: List<EnglishLetterSpec> = listOf(
        EnglishLetterSpec('A', "/eɪ/"),
        EnglishLetterSpec('B', "/biː/"),
        EnglishLetterSpec('C', "/siː/"),
        EnglishLetterSpec('D', "/diː/"),
        EnglishLetterSpec('E', "/iː/"),
        EnglishLetterSpec('F', "/ef/"),
        EnglishLetterSpec('G', "/dʒiː/"),
        EnglishLetterSpec('H', "/eɪtʃ/"),
        EnglishLetterSpec('I', "/aɪ/"),
        EnglishLetterSpec('J', "/dʒeɪ/"),
        EnglishLetterSpec('K', "/keɪ/"),
        EnglishLetterSpec('L', "/el/"),
        EnglishLetterSpec('M', "/em/"),
        EnglishLetterSpec('N', "/en/"),
        EnglishLetterSpec('O', "/oʊ/"),
        EnglishLetterSpec('P', "/piː/"),
        EnglishLetterSpec('Q', "/kjuː/"),
        EnglishLetterSpec('R', "/ɑːr/"),
        EnglishLetterSpec('S', "/es/"),
        EnglishLetterSpec('T', "/tiː/"),
        EnglishLetterSpec('U', "/juː/"),
        EnglishLetterSpec('V', "/viː/"),
        EnglishLetterSpec('W', "/ˈdʌb.əl.juː/"),
        EnglishLetterSpec('X', "/eks/"),
        EnglishLetterSpec('Y', "/waɪ/"),
        EnglishLetterSpec('Z', "/ziː/"),
    )

    private val byLetter: Map<Char, EnglishLetterSpec> = specs.associateBy { it.letter }

    fun ipaFor(letter: Char): String = byLetter[letter.uppercaseChar()]?.ipa ?: ""
}

data class EnglishLetterProgress(
    val letter: Char,
    val readCount: Int = 0,
    val writeCount: Int = 0,
    val needsReview: Boolean = false,
) {
    val readMastered: Boolean get() = readCount > 0 && !needsReview
    val writeMastered: Boolean get() = writeCount > 0 && !needsReview
    val fullyMastered: Boolean get() = readMastered && writeMastered
}

enum class EnglishReadCaseMode(val label: String) {
    MixedSingle("随机单字"),
    Pair("大小写 Aa"),
    Upper("仅大写"),
    Lower("仅小写"),
}

enum class EnglishWriteCaseMode(val label: String) {
    AnyCase("不限大小写"),
    Upper("写大写 A-Z"),
    Lower("写小写 a-z"),
}

enum class EnglishGameCaseMode(val label: String) {
    Mixed("混合"),
    Upper("大写"),
    Lower("小写"),
}

enum class EnglishGameSpeed(
    val label: String,
    /** Normalized vertical travel per second (0f = top, 1f = defense line). */
    val normalizedVelocityPerSec: Float,
) {
    Slow("慢速", 0.085f),
    Normal("标准", 0.13f),
    Fast("挑战", 0.185f),
}

sealed interface EnglishVoiceModelState {
    data object Checking : EnglishVoiceModelState
    data object NotDownloaded : EnglishVoiceModelState
    data class Downloading(val progress: Float, val downloadedMb: Float, val totalMb: Float) : EnglishVoiceModelState
    data object Ready : EnglishVoiceModelState
    data class Error(val message: String) : EnglishVoiceModelState
}

data class EnglishLettersSnapshot(
    val progress: Map<Char, EnglishLetterProgress> = ENGLISH_ALPHABET.associateWith { EnglishLetterProgress(it) },
    val highestUnlockedStage: Int = 1,
    val bestScore: Int = 0,
    val stageStars: Map<Int, Int> = emptyMap(),
    val gameSpeed: EnglishGameSpeed = EnglishGameSpeed.Slow,
    val gameCaseMode: EnglishGameCaseMode = EnglishGameCaseMode.Mixed,
) {
    val readMasteredCount: Int
        get() = ENGLISH_ALPHABET.count { progress[it]?.readMastered == true }

    val writeMasteredCount: Int
        get() = ENGLISH_ALPHABET.count { progress[it]?.writeMastered == true }

    val weakLetters: List<Char>
        get() = ENGLISH_ALPHABET.filter { progress[it]?.needsReview == true }

    fun progressFor(letter: Char): EnglishLetterProgress =
        progress[letter.uppercaseChar()] ?: EnglishLetterProgress(letter.uppercaseChar())
}

data class EnglishGameStage(
    val number: Int,
    val name: String,
    val subtitle: String,
    val primaryColor: Color,
    val accentColor: Color,
) {
    val displayTitle: String get() = "第${number}关 · $name"
}

object EnglishGameLevels {
    private data class StageSpec(
        val name: String,
        val subtitle: String,
        val primaryColor: Color,
        val accentColor: Color,
    )

    private val specs = listOf(
        StageSpec("水星前哨", "字母巡航", Color(0xFF94A3B8), Color(0xFFCBD5E1)),
        StageSpec("金星云海", "音准拦截", Color(0xFFF59E0B), Color(0xFFFDE68A)),
        StageSpec("地球护盾", "导弹初战", Color(0xFF2563EB), Color(0xFF4ADE80)),
        StageSpec("火星防线", "陨石拦截", Color(0xFFEA580C), Color(0xFFFDBA74)),
        StageSpec("木星轨道", "导弹齐射", Color(0xFFD97706), Color(0xFFFEF3C7)),
        StageSpec("土星光环", "高速挑战", Color(0xFFEAB308), Color(0xFFFEF08A)),
        StageSpec("天王星阵", "极速锁定", Color(0xFF22D3EE), Color(0xFFCFFAFE)),
        StageSpec("海王星域", "深空守卫", Color(0xFF3B82F6), Color(0xFF93C5FD)),
    )

    val catalogSize: Int get() = specs.size

    fun stageForNumber(stageNumber: Int): EnglishGameStage {
        val safeNumber = stageNumber.coerceAtLeast(1)
        val zeroBased = safeNumber - 1
        val cycle = zeroBased / specs.size
        val spec = specs[zeroBased % specs.size]
        val displayName = if (cycle == 0) spec.name else "${spec.name} · 第${cycle + 1}圈"
        return EnglishGameStage(
            number = safeNumber,
            name = displayName,
            subtitle = spec.subtitle,
            primaryColor = spec.primaryColor,
            accentColor = spec.accentColor,
        )
    }

    fun visibleStages(highestUnlockedStage: Int): List<EnglishGameStage> {
        val maxStage = maxOf(highestUnlockedStage.coerceAtLeast(1), catalogSize)
        return (1..maxStage).map(::stageForNumber)
    }
}
