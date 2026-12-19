package ir.holoonext.app.core

import ir.holoonext.app.core.sms.BankSmsParser
import ir.holoonext.app.core.sms.SmsDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class BankSmsParserTest {
    private val zone = ZoneId.of("Asia/Tehran")
    private val baseMs = LocalDate.of(2026, 12, 19).atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun rejectsOtpAndBirthdaySms() {
        assertNull(BankSmsParser.parse("200033", "بانک ملت رمز پویا: 123456 مبلغ: 500,000 ریال", baseMs, zone))
        assertNull(BankSmsParser.parse("300017", "کد تایید ورود به سامانه بام: 448811", baseMs, zone))
        assertNull(BankSmsParser.parse("blubank", "تولدت مبارک! یک سال پر از اتفاق‌های خوب", baseMs, zone))
    }

    @Test
    fun parsesMajorIranianBanksAndNeobanks() {
        val cases = listOf(
            Triple("200033", "بانک ملت\nبرداشت\nمبلغ: 2,500,000 ریال\nحساب: *4812\nمانده: 14,300,000 ریال\n1405/09/28", Triple("mellat", SmsDirection.EXPENSE, 2_500_000L)),
            Triple("300017", "بانک ملی ایران\nواریز: 18,000,000 ریال\nحساب: 0123456789\nمانده: 25,000,000 ریال", Triple("melli", SmsDirection.INCOME, 18_000_000L)),
            Triple("blubank", "بلوبانک\n250,000 تومان از حساب شما برداشت شد.\nخرید از دیجی کالا\nموجودی: 4,100,000 تومان", Triple("blu", SmsDirection.EXPENSE, 2_500_000L)),
            Triple("blubank", "بلوبانک\n1,000,000 تومان به حساب شما واریز شد.\nموجودی: 5,100,000 تومان", Triple("blu", SmsDirection.INCOME, 10_000_000L)),
            Triple("wepod", "ویپاد\nخرید اینترنتی به مبلغ 850,000 ریال\nکارت: 502229******9901\nمانده: 3,200,000 ریال", Triple("wepod", SmsDirection.EXPENSE, 850_000L)),
            Triple("200060", "بانک صادرات ایران\n+12,000,000 ریال\nحساب: 010998877\nمانده: 30,000,000 ریال", Triple("saderat", SmsDirection.INCOME, 12_000_000L)),
            Triple("200070", "بانک تجارت\nبرداشت 450,000 ریال\nکارت: 627353****1234\nمانده: 900,000 ریال", Triple("tejarat", SmsDirection.EXPENSE, 450_000L)),
            Triple("20000", "بانک سامان\nخرید به مبلغ ۱,۴۵۰,۰۰۰ ریال\nکارت: ۶۲۱۹۸۶****۷۷۴۴\nموجودی: ۴۵,۰۰۰,۰۰۰ ریال", Triple("saman", SmsDirection.EXPENSE, 1_450_000L)),
            Triple("1000900", "بانک پاسارگاد\nواریز مبلغ 5,000,000 ریال به حساب 123456\nمانده: 9,000,000 ریال", Triple("pasargad", SmsDirection.INCOME, 5_000_000L)),
            Triple("2000911", "بانک کشاورزی\nپرداخت قبض مبلغ 320,000 ریال\nحساب: 6037701234\nمانده: 1,200,000 ریال", Triple("keshavarzi", SmsDirection.EXPENSE, 320_000L)),
            Triple("300014", "بانک مسکن\nقسط وام برداشت مبلغ 9,500,000 ریال\nمانده: 2,100,000 ریال", Triple("maskan", SmsDirection.EXPENSE, 9_500_000L)),
            Triple("200020", "بانک سپه\nواریز حقوق مبلغ 220,000,000 ریال\nحساب: 88991122\nمانده: 230,000,000 ریال", Triple("sepah", SmsDirection.INCOME, 220_000_000L)),
            Triple("300066", "بانک رفاه\nبرداشت: 700,000 ریال\nمانده: 1,500,000 ریال", Triple("refah", SmsDirection.EXPENSE, 700_000L)),
            Triple("300055", "بانک پارسیان\nخرید: 1,100,000 ریال\nکارت: 622106****3321\nمانده: 8,000,000 ریال", Triple("parsian", SmsDirection.EXPENSE, 1_100_000L)),
            Triple("2000800", "بانک قرض الحسنه رسالت\nواریز: 3,000,000 ریال\nمانده: 6,000,000 ریال", Triple("resalat", SmsDirection.INCOME, 3_000_000L)),
            Triple("2000999", "بانک مهر ایران\nبرداشت 600,000 ریال\nمانده: 4,000,000 ریال", Triple("mehriran", SmsDirection.EXPENSE, 600_000L)),
            Triple("200035", "بانک شهر\nخرید به مبلغ 510,000 ریال\nمانده: 2,400,000 ریال", Triple("shahr", SmsDirection.EXPENSE, 510_000L)),
            Triple("200050", "بانک اقتصاد نوین\nواریز سود سپرده 1,800,000 ریال\nمانده: 15,000,000 ریال", Triple("enbank", SmsDirection.INCOME, 1_800_000L)),
        )

        for ((sender, body, expected) in cases) {
            val (code, dir, rials) = expected
            val parsed = BankSmsParser.parse(sender, body, baseMs, zone)
            assertNotNull("Failed to parse $code: $body", parsed)
            assertEquals("Bank mismatch for $code", code, parsed!!.bankCode)
            assertEquals("Direction mismatch for $code", dir, parsed.direction)
            assertEquals("Amount mismatch for $code", rials, parsed.amountRials)
        }
    }

    @Test
    fun dedupeHashIsStableForIdenticalSms() {
        val body = "بلوبانک 100,000 تومان از حساب شما برداشت شد. موجودی: 200,000 تومان"
        val p1 = BankSmsParser.parse("blubank", body, baseMs, zone)!!
        val p2 = BankSmsParser.parse("blubank", body, baseMs, zone)!!
        assertEquals(p1.dedupeHash, p2.dedupeHash)
    }

    @Test
    fun extractsJalaliDateAndCardTail() {
        val parsed = BankSmsParser.parse(
            "200033",
            "بانک ملت برداشت مبلغ: 900,000 ریال کارت: 610433****4812 مانده: 5,000,000 ریال 1405/09/28",
            baseMs,
            zone,
        )!!
        assertEquals("4812", parsed.accountTail)
        assertEquals(5_000_000L, parsed.remainingBalanceRials)
        assertEquals(LocalDate.of(2026, 12, 19).toEpochDay(), parsed.transactionEpochDay)
    }
}
