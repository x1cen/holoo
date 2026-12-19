package ir.holoonext.app.core

import ir.holoonext.app.core.sms.KeywordRule
import ir.holoonext.app.core.sms.SmsAutoCategorizer
import ir.holoonext.app.core.sms.SmsDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutoCategorizerTest {

    @Test
    fun longestKeywordWinsAndRespectsDirection() {
        val rules = listOf(
            KeywordRule(keyword = "اسنپ", categoryId = 10L, directionFilter = SmsDirection.EXPENSE),
            KeywordRule(keyword = "اسنپ فود|رستوران", categoryId = 20L, directionFilter = SmsDirection.EXPENSE),
            KeywordRule(keyword = "حقوق", categoryId = 30L, directionFilter = SmsDirection.INCOME),
            KeywordRule(keyword = "دیجی", categoryId = 40L, isEnabled = false),
        )
        assertEquals(20L, SmsAutoCategorizer.suggestCategoryId("خرید از اسنپ فود", SmsDirection.EXPENSE, rules))
        assertEquals(10L, SmsAutoCategorizer.suggestCategoryId("پرداخت اسنپ", SmsDirection.EXPENSE, rules))
        assertNull(SmsAutoCategorizer.suggestCategoryId("حقوق", SmsDirection.EXPENSE, rules))
        assertEquals(30L, SmsAutoCategorizer.suggestCategoryId("واریز حقوق آبان", SmsDirection.INCOME, rules))
        assertNull(SmsAutoCategorizer.suggestCategoryId("دیجی کالا", SmsDirection.EXPENSE, rules))
    }
}
