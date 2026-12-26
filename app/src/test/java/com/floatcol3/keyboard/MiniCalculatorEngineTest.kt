package com.floatcol3.keyboard

import com.floatcol3.keyboard.engine.MiniCalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MiniCalculatorEngineTest {

    @Test
    fun evaluatesPrecedenceParenthesesAndUnicodeOperators() {
        assertEquals("1000", MiniCalculatorEngine.evaluate("250×4"))
        assertEquals("14", MiniCalculatorEngine.evaluate("2+3×4"))
        assertEquals("20", MiniCalculatorEngine.evaluate("(2+3)×4"))
        assertEquals("2.5", MiniCalculatorEngine.evaluate("10÷4"))
        assertEquals("-5", MiniCalculatorEngine.evaluate("-10+5"))
        assertEquals("50", MiniCalculatorEngine.evaluate("200×25%"))
    }

    @Test
    fun returnsNullSafelyOnInvalidOrDivideByZero() {
        assertNull(MiniCalculatorEngine.evaluate("10÷0"))
        assertNull(MiniCalculatorEngine.evaluate(""))
        assertNull(MiniCalculatorEngine.evaluate("(5+2"))
    }
}
