package ir.holoonext.app.core

import ir.holoonext.app.core.money.CurrencyUnit
import ir.holoonext.app.core.money.MoneyFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyFormatterTest {

    @Test
    fun losslessRialTomanFormatting() {
        val rials = 12_500_000L
        assertEquals("۱,۲۵۰,۰۰۰ تومان", MoneyFormatter.formatAmount(rials, CurrencyUnit.TOMAN, true, true))
        assertEquals("۱۲,۵۰۰,۰۰۰ ریال", MoneyFormatter.formatAmount(rials, CurrencyUnit.RIAL, true, true))
        assertEquals("1,250,000 تومان", MoneyFormatter.formatAmount(rials, CurrencyUnit.TOMAN, false, true))
        assertEquals("•••••• تومان", MoneyFormatter.formatAmount(rials, CurrencyUnit.TOMAN, true, true, masked = true))
    }

    @Test
    fun persianWordsAndDualPreview() {
        assertEquals("یک میلیون و دویست و پنجاه هزار تومان", MoneyFormatter.toPersianWords(12_500_000L, CurrencyUnit.TOMAN))
        assertEquals("صفر تومان", MoneyFormatter.toPersianWords(0L, CurrencyUnit.TOMAN))
        assertEquals("معادل ۵۰۰,۰۰۰ ریال", MoneyFormatter.dualPreview(50_000L, CurrencyUnit.TOMAN))
        assertEquals("معادل ۵,۰۰۰ تومان", MoneyFormatter.dualPreview(50_000L, CurrencyUnit.RIAL))
    }

    @Test
    fun handlesHugeSixtyFourBitBalancesAndNegatives() {
        val huge = 150_000_000_000_000L // 15 trillion Toman
        val formatted = MoneyFormatter.formatAmount(huge, CurrencyUnit.TOMAN, persianDigits = false, showUnit = false)
        assertEquals("15,000,000,000,000", formatted)
        assertTrue(MoneyFormatter.formatAmount(-50_000L, CurrencyUnit.TOMAN).startsWith("−"))
        assertEquals("۱۲.۵ م", MoneyFormatter.formatCompact(125_000_000L, CurrencyUnit.TOMAN))
    }
}
