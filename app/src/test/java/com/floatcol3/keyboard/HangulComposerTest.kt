package com.floatcol3.keyboard

import com.floatcol3.keyboard.engine.HangulComposer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HangulComposerTest {

    private fun simulateTyping(jamos: String): String {
        val sb = StringBuilder()
        for (ch in jamos) {
            val prev = sb.lastOrNull()
            val res = HangulComposer.compose(prev, ch)
            if (res.deleteBeforeCount > 0 && sb.length >= res.deleteBeforeCount) {
                sb.delete(sb.length - res.deleteBeforeCount, sb.length)
            }
            sb.append(res.textToCommit)
        }
        return sb.toString()
    }

    @Test
    fun composesSimpleKoreanWords() {
        assertEquals("한글", simulateTyping("ㅎㅏㄴㄱㅡㄹ"))
        assertEquals("안녕", simulateTyping("ㅇㅏㄴㄴㅕㅇ"))
        assertEquals("하나", simulateTyping("ㅎㅏㄴㅏ"))
        assertEquals("사랑해", simulateTyping("ㅅㅏㄹㅏㅇㅎㅐ"))
    }

    @Test
    fun composesCompoundVowelsAndBatchimWithSplitting() {
        // Compound vowel: ㄱ + ㅗ + ㅏ -> 과
        assertEquals("과", simulateTyping("ㄱㅗㅏ"))
        // Compound batchim: ㄷ + ㅏ + ㄹ + ㄱ -> 닭
        assertEquals("닭", simulateTyping("ㄷㅏㄹㄱ"))
        // Batchim split when vowel follows: 닭 + ㅏ -> 달가
        assertEquals("달가", simulateTyping("ㄷㅏㄹㄱㅏ"))
        // Simple batchim split: 한 + ㅏ -> 하나
        assertEquals("하나", simulateTyping("ㅎㅏㄴㅏ"))
    }

    @Test
    fun backspaceDecomposesStepByStep() {
        // 닭 -> 달 -> 다 -> ㄷ -> null
        assertEquals("달", HangulComposer.backspace('닭')?.textToCommit)
        assertEquals("다", HangulComposer.backspace('달')?.textToCommit)
        assertEquals("ㄷ", HangulComposer.backspace('다')?.textToCommit)
        assertNull(HangulComposer.backspace('ㄷ'))

        // 과 -> 고 -> ㄱ -> null
        assertEquals("고", HangulComposer.backspace('과')?.textToCommit)
        assertEquals("ㄱ", HangulComposer.backspace('고')?.textToCommit)
        assertNull(HangulComposer.backspace('ㄱ'))
    }
}
