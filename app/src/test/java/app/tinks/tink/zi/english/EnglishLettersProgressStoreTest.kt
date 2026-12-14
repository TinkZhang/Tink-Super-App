package app.tinks.tink.zi.english

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnglishLettersProgressStoreTest {

    @Test
    fun encodesAndDecodesLetterProgressRoundTrip() {
        val original = ENGLISH_ALPHABET.associateWith { ch ->
            when (ch) {
                'A' -> EnglishLetterProgress('A', readCount = 4, writeCount = 2, needsReview = false)
                'G' -> EnglishLetterProgress('G', readCount = 1, writeCount = 0, needsReview = true)
                'Z' -> EnglishLetterProgress('Z', readCount = 0, writeCount = 3, needsReview = false)
                else -> EnglishLetterProgress(ch)
            }
        }

        val encoded = EnglishLettersProgressStore.encodeProgress(original)
        val decoded = EnglishLettersProgressStore.decodeProgress(encoded)

        assertEquals(26, decoded.size)
        assertEquals(original['A'], decoded['A'])
        assertEquals(original['G'], decoded['G'])
        assertEquals(original['Z'], decoded['Z'])
        assertFalse(decoded['G']!!.readMastered)
        assertTrue(decoded['A']!!.fullyMastered)
    }

    @Test
    fun encodesAndDecodesStageStarsRoundTrip() {
        val stars = mapOf(1 to 3, 2 to 2, 5 to 1)
        val encoded = EnglishLettersProgressStore.encodeStars(stars)
        assertEquals(stars, EnglishLettersProgressStore.decodeStars(encoded))
    }

    @Test
    fun filterAndMatchEnglishInkRespectsCaseModes() {
        val raw = listOf("g", "9", "G", "C", "ab")
        val anyFiltered = filterEnglishInkCandidates(raw, EnglishWriteCaseMode.AnyCase)
        assertEquals(listOf("G", "C"), anyFiltered)
        assertTrue(doesEnglishInkMatch('G', anyFiltered, EnglishWriteCaseMode.AnyCase))

        val lowerFiltered = filterEnglishInkCandidates(listOf("g", "q"), EnglishWriteCaseMode.Lower)
        assertTrue(doesEnglishInkMatch('G', lowerFiltered, EnglishWriteCaseMode.Lower))
        assertFalse(doesEnglishInkMatch('G', lowerFiltered, EnglishWriteCaseMode.Upper))

        // Visually identical shape (C/c) should still match gently in strict Upper/Lower modes.
        val cFiltered = filterEnglishInkCandidates(listOf("c"), EnglishWriteCaseMode.Upper)
        assertTrue(doesEnglishInkMatch('C', cFiltered, EnglishWriteCaseMode.Upper))
    }

    @Test
    fun gameLevelsCycleEndlesslyAfterEighthStage() {
        assertEquals("水星前哨", EnglishGameLevels.stageForNumber(1).name)
        assertEquals("海王星域", EnglishGameLevels.stageForNumber(8).name)
        assertEquals("水星前哨 · 第2圈", EnglishGameLevels.stageForNumber(9).name)
        assertEquals(8, EnglishGameLevels.visibleStages(1).size)
        assertEquals(10, EnglishGameLevels.visibleStages(10).size)
    }
}
