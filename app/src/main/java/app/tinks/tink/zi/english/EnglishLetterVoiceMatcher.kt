package app.tinks.tink.zi.english

sealed interface EnglishVoiceMatchResult {
    data class Matched(val letter: Char) : EnglishVoiceMatchResult
    data class WrongLetter(val heardLetter: Char) : EnglishVoiceMatchResult
    data object Ignored : EnglishVoiceMatchResult
}

/**
 * Strict single-letter English voice matcher.
 *
 * Unlike the Chinese game (which intentionally allows multi-character phrases), English A-Z
 * modes must ignore background chatter, non-letter words, and full sentences, accepting only
 * crisp utterances that resolve to a single English letter A-Z (including well-known ASR
 * homophones of letter names like "bee" -> B, "see" -> C, "double you" -> W).
 */
object EnglishLetterVoiceMatcher {

    private val exactWordToLetter: Map<String, Char> = mapOf(
        "a" to 'A', "ay" to 'A', "ey" to 'A', "ei" to 'A',
        "b" to 'B', "be" to 'B', "bee" to 'B',
        "c" to 'C', "see" to 'C', "sea" to 'C', "cee" to 'C',
        "d" to 'D', "dee" to 'D',
        "e" to 'E', "ee" to 'E',
        "f" to 'F', "ef" to 'F', "eff" to 'F',
        "g" to 'G', "gee" to 'G', "ji" to 'G',
        "h" to 'H', "aitch" to 'H', "eitch" to 'H',
        "i" to 'I', "eye" to 'I', "aye" to 'I',
        "j" to 'J', "jay" to 'J',
        "k" to 'K', "kay" to 'K', "cay" to 'K',
        "l" to 'L', "el" to 'L', "ell" to 'L',
        "m" to 'M', "em" to 'M',
        "n" to 'N', "en" to 'N',
        "o" to 'O', "oh" to 'O', "owe" to 'O',
        "p" to 'P', "pea" to 'P', "pee" to 'P',
        "q" to 'Q', "cue" to 'Q', "queue" to 'Q', "kew" to 'Q',
        "r" to 'R', "are" to 'R', "ar" to 'R',
        "s" to 'S', "es" to 'S', "ess" to 'S',
        "t" to 'T', "tea" to 'T', "tee" to 'T',
        "u" to 'U', "you" to 'U', "ewe" to 'U', "yew" to 'U',
        "v" to 'V', "vee" to 'V',
        "w" to 'W', "doubleu" to 'W', "doubleyou" to 'W',
        "x" to 'X', "ex" to 'X', "eks" to 'X',
        "y" to 'Y', "why" to 'Y', "wye" to 'Y',
        "z" to 'Z', "zee" to 'Z', "zed" to 'Z',
    )

    private val twoWordLetterAliases: Map<Pair<String, String>, Char> = mapOf(
        ("double" to "u") to 'W',
        ("double" to "you") to 'W',
    )

    /** Hotword phrases (uppercase) biased in Sherpa-ONNX modified_beam_search. */
    private val hotwordPhrases: List<String> = listOf(
        "A", "B", "BE", "BEE", "C", "SEE", "SEA", "D", "DEE", "E", "F", "EF",
        "G", "GEE", "H", "I", "EYE", "J", "JAY", "K", "KAY", "L", "EL", "M", "EM",
        "N", "EN", "O", "OH", "P", "PEA", "Q", "CUE", "R", "ARE", "S", "T", "TEA",
        "U", "YOU", "V", "VEE", "W", "DOUBLE U", "DOUBLE YOU", "X", "EX", "Y", "WHY",
        "Z", "ZEE", "ZED",
    )

    /**
     * Parses a spoken ASR string ONLY if the entire utterance is a single English letter
     * (or at most two rapid repetitions of the exact same letter, e.g. "B B").
     * Rejects sentences, non-letter English words, digits, and non-Latin speech.
     */
    fun parseSingleLetter(rawText: String): Char? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null

        // Reject any non-ASCII-letter characters other than spaces and simple punctuation.
        if (trimmed.any { ch -> !ch.isWhitespace() && ch !in 'A'..'Z' && ch !in 'a'..'z' && ch !in ".,!?'-" }) {
            return null
        }

        val cleaned = trimmed
            .lowercase()
            .replace('-', ' ')
            .replace(Regex("[^a-z\\s]"), " ")
            .trim()
        if (cleaned.isEmpty()) return null

        val words = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty() || words.size > 2) return null

        if (words.size == 1) {
            return exactWordToLetter[words[0]]
        }

        // Two words: either "double u"/"double you", or rapid repetition of the same letter ("b bee").
        twoWordLetterAliases[words[0] to words[1]]?.let { return it }

        val first = exactWordToLetter[words[0]] ?: return null
        val second = exactWordToLetter[words[1]] ?: return null
        return if (first == second) first else null
    }

    fun evaluate(targetLetter: Char, rawText: String): EnglishVoiceMatchResult {
        val target = targetLetter.uppercaseChar()
        val heard = parseSingleLetter(rawText) ?: return EnglishVoiceMatchResult.Ignored
        return if (heard == target) {
            EnglishVoiceMatchResult.Matched(heard)
        } else {
            EnglishVoiceMatchResult.WrongLetter(heard)
        }
    }

    /**
     * Generates BPE-tokenized hotwords lines verified against [tokensText] so Sherpa-ONNX
     * modified_beam_search can boost English letter names without requiring bpe.vocab.
     */
    fun buildHotwordsLines(tokensText: String, boostScore: Float = 2.0f): List<String> {
        val vocab = tokensText.lineSequence()
            .mapNotNull { line -> line.trim().split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotEmpty() } }
            .toSet()
        if (vocab.isEmpty()) return emptyList()

        val result = LinkedHashSet<String>()
        for (phrase in hotwordPhrases) {
            val words = phrase.split(' ')
            val tokenized = mutableListOf<String>()
            var ok = true
            for (word in words) {
                val pieces = greedySegmentBpe("▁$word", vocab)
                if (pieces == null) {
                    ok = false
                    break
                }
                tokenized.addAll(pieces)
            }
            if (ok && tokenized.isNotEmpty()) {
                result.add("${tokenized.joinToString(" ")} :$boostScore")
            }
        }
        return result.toList()
    }

    private fun greedySegmentBpe(wordWithPrefix: String, vocab: Set<String>): List<String>? {
        val out = mutableListOf<String>()
        var i = 0
        while (i < wordWithPrefix.length) {
            var matched: String? = null
            for (end in wordWithPrefix.length downTo (i + 1)) {
                val candidate = wordWithPrefix.substring(i, end)
                if (candidate in vocab) {
                    matched = candidate
                    break
                }
            }
            if (matched == null) return null
            out.add(matched)
            i += matched.length
        }
        return out
    }
}
