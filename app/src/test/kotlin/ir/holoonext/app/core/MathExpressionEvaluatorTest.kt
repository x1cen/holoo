package ir.holoonext.app.core

import ir.holoonext.app.core.money.MathExpressionEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MathExpressionEvaluatorTest {

    @Test
    fun evaluatesPrecedenceAndParentheses() {
        assertEquals(250_000L, MathExpressionEvaluator.evaluate("100,000 + 50,000 × 3"))
        assertEquals(450_000L, MathExpressionEvaluator.evaluate("(100000 + 50000) * 3"))
        assertEquals(50_000L, MathExpressionEvaluator.evaluate("۱۵۰,۰۰۰ ÷ ۳"))
        assertEquals(80_000L, MathExpressionEvaluator.evaluate("100000 − 20000"))
    }

    @Test
    fun safeRejectsInvalidAndDivisionByZero() {
        assertNull(MathExpressionEvaluator.evaluate("100 / 0"))
        assertNull(MathExpressionEvaluator.evaluate("(100 + 20"))
        assertNull(MathExpressionEvaluator.evaluate("abc"))
        assertNull(MathExpressionEvaluator.evaluate(""))
    }

    @Test
    fun operatorReplacementAndDetection() {
        assertEquals("100×", MathExpressionEvaluator.appendOperator("100+", "×"))
        assertEquals("−", MathExpressionEvaluator.appendOperator("", "−"))
        assertTrue(MathExpressionEvaluator.hasOperator("100+50"))
        assertFalse(MathExpressionEvaluator.hasOperator("100,000"))
    }

    @Test
    fun rejectsDeepNestingAndOversizedExpressionsWithoutCrash() {
        assertNull(MathExpressionEvaluator.evaluate("(".repeat(200) + "1" + ")".repeat(200)))
        assertNull(MathExpressionEvaluator.evaluate("1+".repeat(100) + "1"))
    }
}
