package com.floatcol3.keyboard.engine

/**
 * Pure-Kotlin Korean Hangul syllable composer & decomposer (standard Unicode Hangul block U+AC00..U+D7A3).
 * Supports initial consonants (Choseong), medial vowels + compound vowels (Jungseong),
 * final consonants + compound batchim (Jongseong), batchim splitting on following vowels,
 * and step-by-step Backspace decomposition.
 */
object HangulComposer {

    private const val HANGUL_BASE = 0xAC00
    private const val HANGUL_END = 0xD7A3

    private val CHOSEONG = charArrayOf(
        'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ',
        'ㅅ', 'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
    )

    private val JUNGSEONG = charArrayOf(
        'ㅏ', 'ㅐ', 'ㅑ', 'ㅒ', 'ㅓ', 'ㅔ', 'ㅕ', 'ㅖ', 'ㅗ', 'ㅘ', 'ㅙ',
        'ㅚ', 'ㅛ', 'ㅜ', 'ㅝ', 'ㅞ', 'ㅟ', 'ㅠ', 'ㅡ', 'ㅢ', 'ㅣ'
    )

    private val JONGSEONG = charArrayOf(
        '\u0000', 'ㄱ', 'ㄲ', 'ㄳ', 'ㄴ', 'ㄵ', 'ㄶ', 'ㄷ', 'ㄹ', 'ㄺ', 'ㄻ', 'ㄼ', 'ㄽ', 'ㄾ',
        'ㄿ', 'ㅀ', 'ㅁ', 'ㅂ', 'ㅄ', 'ㅅ', 'ㅆ', 'ㅇ', 'ㅈ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
    )

    private val COMPOUND_VOWELS: Map<Pair<Char, Char>, Char> = mapOf(
        ('ㅗ' to 'ㅏ') to 'ㅘ',
        ('ㅗ' to 'ㅐ') to 'ㅙ',
        ('ㅗ' to 'ㅣ') to 'ㅚ',
        ('ㅜ' to 'ㅓ') to 'ㅝ',
        ('ㅜ' to 'ㅔ') to 'ㅞ',
        ('ㅜ' to 'ㅣ') to 'ㅟ',
        ('ㅡ' to 'ㅣ') to 'ㅢ'
    )

    private val SPLIT_VOWELS: Map<Char, Pair<Char, Char>> =
        COMPOUND_VOWELS.entries.associate { (k, v) -> v to k }

    private val COMPOUND_JONG: Map<Pair<Char, Char>, Char> = mapOf(
        ('ㄱ' to 'ㅅ') to 'ㄳ',
        ('ㄴ' to 'ㅈ') to 'ㄵ',
        ('ㄴ' to 'ㅎ') to 'ㄶ',
        ('ㄹ' to 'ㄱ') to 'ㄺ',
        ('ㄹ' to 'ㅁ') to 'ㄻ',
        ('ㄹ' to 'ㅂ') to 'ㄼ',
        ('ㄹ' to 'ㅅ') to 'ㄽ',
        ('ㄹ' to 'ㅌ') to 'ㄾ',
        ('ㄹ' to 'ㅍ') to 'ㄿ',
        ('ㄹ' to 'ㅎ') to 'ㅀ',
        ('ㅂ' to 'ㅅ') to 'ㅄ'
    )

    private val SPLIT_JONG: Map<Char, Pair<Char, Char>> =
        COMPOUND_JONG.entries.associate { (k, v) -> v to k }

    data class ComposeResult(
        val deleteBeforeCount: Int,
        val textToCommit: String
    )

    fun isHangulJamo(c: Char): Boolean =
        CHOSEONG.indexOf(c) >= 0 || JUNGSEONG.indexOf(c) >= 0

    fun isHangulSyllable(c: Char): Boolean =
        c.code in HANGUL_BASE..HANGUL_END

    /**
     * Computes the edit needed when [inputChar] is typed right after [prevChar] (if any).
     */
    fun compose(prevChar: Char?, inputChar: Char): ComposeResult {
        if (prevChar == null || !isHangulJamo(inputChar)) {
            return ComposeResult(0, inputChar.toString())
        }

        val inputCho = CHOSEONG.indexOf(inputChar)
        val inputJung = JUNGSEONG.indexOf(inputChar)

        // Case 1: Previous character is a standalone consonant (Choseong) + input is a vowel -> syllable
        val prevChoIdx = CHOSEONG.indexOf(prevChar)
        if (prevChoIdx >= 0 && inputJung >= 0) {
            return ComposeResult(1, buildSyllable(prevChoIdx, inputJung, 0).toString())
        }

        // Case 2: Previous character is a standalone vowel + input forms compound vowel
        val prevJungIdx = JUNGSEONG.indexOf(prevChar)
        if (prevJungIdx >= 0 && inputJung >= 0) {
            val combined = COMPOUND_VOWELS[prevChar to inputChar]
            if (combined != null) {
                return ComposeResult(1, combined.toString())
            }
        }

        // Case 3: Previous character is a composed Hangul syllable
        if (isHangulSyllable(prevChar)) {
            val sIndex = prevChar.code - HANGUL_BASE
            val cho = sIndex / (21 * 28)
            val jung = (sIndex % (21 * 28)) / 28
            val jong = sIndex % 28

            if (inputJung >= 0) {
                // Typing a vowel
                if (jong == 0) {
                    // Try compound medial vowel (e.g. 고 + ㅏ -> 과)
                    val combinedVowel = COMPOUND_VOWELS[JUNGSEONG[jung] to inputChar]
                    if (combinedVowel != null) {
                        val newJung = JUNGSEONG.indexOf(combinedVowel)
                        return ComposeResult(1, buildSyllable(cho, newJung, 0).toString())
                    }
                    return ComposeResult(0, inputChar.toString())
                } else {
                    // Split batchim to become initial consonant of new syllable (e.g. 한 + ㅏ -> 하나, 닭 + ㅏ -> 달가)
                    val jongChar = JONGSEONG[jong]
                    val split = SPLIT_JONG[jongChar]
                    return if (split != null) {
                        val keptJongIdx = JONGSEONG.indexOf(split.first)
                        val movedChoIdx = CHOSEONG.indexOf(split.second)
                        val firstSyl = buildSyllable(cho, jung, keptJongIdx)
                        val secondSyl = buildSyllable(movedChoIdx, inputJung, 0)
                        ComposeResult(1, "$firstSyl$secondSyl")
                    } else {
                        val movedChoIdx = CHOSEONG.indexOf(jongChar)
                        if (movedChoIdx >= 0) {
                            val firstSyl = buildSyllable(cho, jung, 0)
                            val secondSyl = buildSyllable(movedChoIdx, inputJung, 0)
                            ComposeResult(1, "$firstSyl$secondSyl")
                        } else {
                            ComposeResult(0, inputChar.toString())
                        }
                    }
                }
            } else if (inputCho >= 0) {
                // Typing a consonant
                if (jong == 0) {
                    val newJong = JONGSEONG.indexOf(inputChar)
                    if (newJong > 0) {
                        return ComposeResult(1, buildSyllable(cho, jung, newJong).toString())
                    }
                } else {
                    val combinedJong = COMPOUND_JONG[JONGSEONG[jong] to inputChar]
                    if (combinedJong != null) {
                        val newJong = JONGSEONG.indexOf(combinedJong)
                        return ComposeResult(1, buildSyllable(cho, jung, newJong).toString())
                    }
                }
            }
        }

        return ComposeResult(0, inputChar.toString())
    }

    /**
     * Step-by-step Backspace decomposition for a Hangul syllable:
     * 닭 -> 달 -> 다 -> ㄷ -> delete
     * Returns null if [prevChar] is not a composed Hangul syllable (caller should do normal delete).
     */
    fun backspace(prevChar: Char?): ComposeResult? {
        if (prevChar == null || !isHangulSyllable(prevChar)) return null
        val sIndex = prevChar.code - HANGUL_BASE
        val cho = sIndex / (21 * 28)
        val jung = (sIndex % (21 * 28)) / 28
        val jong = sIndex % 28

        if (jong != 0) {
            val splitJong = SPLIT_JONG[JONGSEONG[jong]]
            val newJong = if (splitJong != null) JONGSEONG.indexOf(splitJong.first) else 0
            return ComposeResult(1, buildSyllable(cho, jung, newJong).toString())
        }

        val splitVowel = SPLIT_VOWELS[JUNGSEONG[jung]]
        if (splitVowel != null) {
            val newJung = JUNGSEONG.indexOf(splitVowel.first)
            return ComposeResult(1, buildSyllable(cho, newJung, 0).toString())
        }

        return ComposeResult(1, CHOSEONG[cho].toString())
    }

    private fun buildSyllable(cho: Int, jung: Int, jong: Int): Char =
        (HANGUL_BASE + (cho * 21 + jung) * 28 + jong).toChar()
}
