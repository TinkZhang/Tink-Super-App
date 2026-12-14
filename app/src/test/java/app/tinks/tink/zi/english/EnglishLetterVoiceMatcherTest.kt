package app.tinks.tink.zi.english

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EnglishLetterVoiceMatcherTest {

    @Test
    fun parsesAllTwentySixSingleLettersAndHomophones() {
        for (letter in ENGLISH_ALPHABET) {
            assertEquals(letter, EnglishLetterVoiceMatcher.parseSingleLetter(letter.toString()))
            assertEquals(letter, EnglishLetterVoiceMatcher.parseSingleLetter(letter.lowercase()))
        }
        assertEquals('B', EnglishLetterVoiceMatcher.parseSingleLetter("bee"))
        assertEquals('B', EnglishLetterVoiceMatcher.parseSingleLetter("be."))
        assertEquals('C', EnglishLetterVoiceMatcher.parseSingleLetter("see"))
        assertEquals('C', EnglishLetterVoiceMatcher.parseSingleLetter("sea"))
        assertEquals('G', EnglishLetterVoiceMatcher.parseSingleLetter("gee"))
        assertEquals('I', EnglishLetterVoiceMatcher.parseSingleLetter("eye"))
        assertEquals('J', EnglishLetterVoiceMatcher.parseSingleLetter("jay"))
        assertEquals('K', EnglishLetterVoiceMatcher.parseSingleLetter("kay"))
        assertEquals('O', EnglishLetterVoiceMatcher.parseSingleLetter("oh"))
        assertEquals('P', EnglishLetterVoiceMatcher.parseSingleLetter("pea"))
        assertEquals('Q', EnglishLetterVoiceMatcher.parseSingleLetter("cue"))
        assertEquals('Q', EnglishLetterVoiceMatcher.parseSingleLetter("queue"))
        assertEquals('R', EnglishLetterVoiceMatcher.parseSingleLetter("are"))
        assertEquals('T', EnglishLetterVoiceMatcher.parseSingleLetter("tea"))
        assertEquals('U', EnglishLetterVoiceMatcher.parseSingleLetter("you"))
        assertEquals('W', EnglishLetterVoiceMatcher.parseSingleLetter("double u"))
        assertEquals('W', EnglishLetterVoiceMatcher.parseSingleLetter("double you"))
        assertEquals('W', EnglishLetterVoiceMatcher.parseSingleLetter("double-u"))
        assertEquals('Y', EnglishLetterVoiceMatcher.parseSingleLetter("why"))
        assertEquals('Z', EnglishLetterVoiceMatcher.parseSingleLetter("zee"))
        assertEquals('Z', EnglishLetterVoiceMatcher.parseSingleLetter("zed"))
    }

    @Test
    fun allowsTwoRapidRepetitionsOfSameLetterOnly() {
        assertEquals('B', EnglishLetterVoiceMatcher.parseSingleLetter("b bee"))
        assertEquals('C', EnglishLetterVoiceMatcher.parseSingleLetter("C see"))
        assertNull(EnglishLetterVoiceMatcher.parseSingleLetter("a b"))
        assertNull(EnglishLetterVoiceMatcher.parseSingleLetter("b b b"))
    }

    @Test
    fun rejectsSentencesNonLetterWordsAndChineseSpeech() {
        assertNull(EnglishLetterVoiceMatcher.parseSingleLetter(""))
        assertNull(EnglishLetterVoiceMatcher.parseSingleLetter("   "))
        assertNull(EnglishLetterVoiceMatcher.parseSingleLetter("hello world"))
        assertNull(EnglishLetterVoiceMatcher.parseSingleLetter("this is a"))
        assertNull(EnglishLetterVoiceMatcher.parseSingleLetter("apple"))
        assertNull(EnglishLetterVoiceMatcher.parseSingleLetter("okay"))
        assertNull(EnglishLetterVoiceMatcher.parseSingleLetter("the"))
        assertNull(EnglishLetterVoiceMatcher.parseSingleLetter("你好"))
        assertNull(EnglishLetterVoiceMatcher.parseSingleLetter("字母 A"))
        assertNull(EnglishLetterVoiceMatcher.parseSingleLetter("123"))
    }

    @Test
    fun evaluateDistinguishesMatchedWrongLetterAndIgnored() {
        assertEquals(
            EnglishVoiceMatchResult.Matched('M'),
            EnglishLetterVoiceMatcher.evaluate('m', "em"),
        )
        assertEquals(
            EnglishVoiceMatchResult.WrongLetter('D'),
            EnglishLetterVoiceMatcher.evaluate('B', "dee"),
        )
        assertEquals(
            EnglishVoiceMatchResult.Ignored,
            EnglishLetterVoiceMatcher.evaluate('B', "hello there"),
        )
    }

    @Test
    fun buildHotwordsLinesTokenizesAgainstVocab() {
        val sampleVocab = """
            <blk> 0
            ▁A 1
            ▁B 2
            ▁BE 3
            E 4
            ▁DO 5
            U 6
            BLE 7
            ▁YOU 8
        """.trimIndent()
        val lines = EnglishLetterVoiceMatcher.buildHotwordsLines(sampleVocab, boostScore = 2.0f)
        assertTrue(lines.contains("▁A :2.0"))
        assertTrue(lines.contains("▁B :2.0"))
        assertTrue(lines.contains("▁BE E :2.0"))
        assertTrue(lines.contains("▁DO U BLE ▁YOU :2.0"))
    }
}
