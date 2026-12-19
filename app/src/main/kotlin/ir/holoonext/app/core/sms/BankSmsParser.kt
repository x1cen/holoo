package ir.holoonext.app.core.sms

import ir.holoonext.app.core.jalali.JalaliDate
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class SmsDirection(val labelFa: String) {
    INCOME("واریز"),
    EXPENSE("برداشت"),
}

data class ParsedBankSms(
    val direction: SmsDirection,
    val amountRials: Long,
    val remainingBalanceRials: Long?,
    val accountTail: String?,
    val bankCode: String?,
    val bankName: String,
    val transactionEpochDay: Long,
    val caption: String,
    val dedupeHash: String,
    val sender: String,
    val rawBody: String,
)

/**
 * Pure declarative, offline-first Iranian bank SMS parser.
 * Completely eliminates Holoo 5.4's remote Base64 BeanShell (`bsh.Interpreter.eval`) RCE risk.
 */
object BankSmsParser {

    data class BankSignature(
        val code: String,
        val persianName: String,
        val senderPrefixes: List<String>,
        val bodyKeywords: List<String>,
    )

    val BANK_SIGNATURES: List<BankSignature> = listOf(
        BankSignature("blu", "بلوبانک", listOf("blubank", "982000", "983000", "200040"), listOf("بلوبانک", "بلو", "blu")),
        BankSignature("wepod", "ویپاد", listOf("wepod", "2000500"), listOf("ویپاد", "wepod", "پاسارگاد دیجیتال")),
        BankSignature("bankino", "بانکینو", listOf("bankino"), listOf("بانکینو")),
        BankSignature("mellat", "ملت", listOf("200033", "20003304", "20003305", "98200033", "mellat"), listOf("بانک ملت", "ملت")),
        BankSignature("melli", "ملی", listOf("300017", "98300017", "bmi", "melli"), listOf("بانک ملی", "بام")),
        BankSignature("saderat", "صادرات", listOf("200060", "20004008", "98200060", "bsi"), listOf("بانک صادرات", "صادرات")),
        BankSignature("tejarat", "تجارت", listOf("200070", "98200070", "tejarat"), listOf("بانک تجارت", "تجارت")),
        BankSignature("saman", "سامان", listOf("20000", "9820000", "saman", "sb24"), listOf("بانک سامان", "سامان")),
        BankSignature("pasargad", "پاسارگاد", listOf("1000900", "500019000", "bpi"), listOf("بانک پاسارگاد", "پاسارگاد")),
        BankSignature("keshavarzi", "کشاورزی", listOf("2000911", "300081301", "bki"), listOf("بانک کشاورزی", "کشاورزی")),
        BankSignature("maskan", "مسکن", listOf("300014", "98300014"), listOf("بانک مسکن", "مسکن")),
        BankSignature("sepah", "سپه", listOf("200020", "200021", "200022", "98200020"), listOf("بانک سپه", "سپه")),
        BankSignature("refah", "رفاه", listOf("300066", "300044"), listOf("بانک رفاه", "رفاه")),
        BankSignature("parsian", "پارسیان", listOf("300055", "30007", "50001099"), listOf("بانک پارسیان", "پارسیان")),
        BankSignature("shahr", "شهر", listOf("200035"), listOf("بانک شهر", "شهر")),
        BankSignature("enbank", "اقتصاد نوین", listOf("200050"), listOf("اقتصاد نوین", "اقتصادنوین")),
        BankSignature("resalat", "رسالت", listOf("2000800", "resalat"), listOf("قرض الحسنه رسالت", "بانک رسالت", "رسالت")),
        BankSignature("mehriran", "مهر ایران", listOf("2000999", "3000999", "qmb"), listOf("مهر ایران", "مهر‌ایران")),
        BankSignature("gardeshgari", "گردشگری", listOf("2000300"), listOf("گردشگری")),
        BankSignature("sina", "سینا", listOf("200038"), listOf("بانک سینا", "سینا")),
        BankSignature("sarmaye", "سرمایه", listOf("100088"), listOf("بانک سرمایه", "سرمایه")),
        BankSignature("dey", "دی", listOf("200028", "500028"), listOf("بانک دی")),
        BankSignature("ayandeh", "آینده", listOf("200080", "200081"), listOf("بانک آینده", "آینده")),
        BankSignature("karafarin", "کارآفرین", listOf("200010"), listOf("کارآفرین")),
        BankSignature("postbank", "پست بانک", listOf("200064"), listOf("پست بانک")),
        BankSignature("iranzamin", "ایران زمین", listOf("200018"), listOf("ایران زمین")),
    )

    // Reject OTP, dynamic passwords, login codes, birthday & promo greetings
    private val JUNK_PATTERN = Regex(
        """(رمز\s*(پویا|دوم|اول|یکبار|عبور|کارت)|پسورد|کد\s*(تایید|ورود|فعالسازی|امنیتی)|احراز\s*هویت|تبریک|تولد|otp|cvv2|verification\s*code)""",
        RegexOption.IGNORE_CASE
    )

    private val INCOME_WORDS = Regex("""(واریز|بستانکار|دریافت\s*وجه|افزایش\s*موجودی|سود\s*سپرده|حقوق|برگشت\s*خرید|اصلاحیه\s*واریز|نشست|\+)""")
    private val EXPENSE_WORDS = Regex("""(برداشت|بدهکار|خرید|پرداخت|انتقال\s*وجه\s*از|کسر|کارت\s*به\s*کارت\s*از|کارمزد|قبض|شارژ|قسط)""")

    // Ordered amount capture patterns
    private val AMOUNT_LABELED = Regex(
        """(?:مبلغ|خرید|برداشت|واریز|انتقال|پرداخت|بدهکار|بستانکار)\s*[:=\-]?\s*([0-9][0-9,]{2,})\s*(ریال|تومان|rial|toman|IRR)?""",
        RegexOption.IGNORE_CASE
    )
    private val SIGNED_AMOUNT = Regex(
        """([+\-])\s*([0-9][0-9,]{2,})\s*(ریال|تومان|rial|toman|IRR)?""",
        RegexOption.IGNORE_CASE
    )
    private val AMOUNT_WITH_UNIT = Regex(
        """([0-9][0-9,]{2,})\s*(ریال|تومان|rial|toman|IRR)""",
        RegexOption.IGNORE_CASE
    )
    private val AMOUNT_AT_LINE_START = Regex(
        """^([0-9][0-9,]{3,})[\r\n]"""
    )

    private val BALANCE_PATTERN = Regex(
        """(?:مانده|موجودی|balance|م\.?\s*حساب)\s*[:=\-]?\s*([0-9][0-9,]*)\s*(ریال|تومان|rial|toman|IRR)?""",
        RegexOption.IGNORE_CASE
    )

    private val ACCOUNT_PATTERN = Regex(
        """(?:حساب|کارت|از|به|شماره\s*حساب|ش\.?حساب|شماره\s*کارت)\s*[:=\-]?\s*([0-9.*\-]{4,22})"""
    )

    private val DATE_JALALI_PATTERN = Regex("""(1[34]\d{2}|\d{2})/(1[0-2]|0?[1-9])/(3[01]|[12]\d|0?[1-9])""")

    private val CAPTION_KEYWORDS = listOf(
        "خرید اینترنتی", "خرید", "کارت به کارت", "پایا", "ساتنا", "پل", "پرداخت قبض",
        "قبض", "قسط", "حقوق", "یارانه", "سود", "کارمزد", "شارژ", "انتقال", "برداشت از خودپرداز",
        "خودپرداز", "واریز", "برداشت"
    )

    fun normalizeText(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            sb.append(
                when (ch) {
                    in '۰'..'۹' -> ('0'.code + (ch - '۰')).toChar()
                    in '٠'..'٩' -> ('0'.code + (ch - '٠')).toChar()
                    'ي', 'ى' -> 'ی'
                    'ك' -> 'ک'
                    '،', '٬' -> ','
                    'ـ' -> ' '
                    '−', '–', '—' -> '-'
                    '\u200F', '\u200E', '\u202A', '\u202B', '\u202C' -> ' '
                    else -> ch
                }
            )
        }
        return sb.toString()
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace(Regex("[ \\t]+"), " ")
            .trim()
    }

    fun isJunkOrOtp(normalizedBody: String): Boolean = JUNK_PATTERN.containsMatchIn(normalizedBody)

    fun detectBank(sender: String, normalizedBody: String): BankSignature? {
        val cleanSender = sender.lowercase().replace("+", "").replace(" ", "")
        val compactBody = normalizedBody.lowercase()
        // Check body signature first because shared aggregators often send multiple banks
        for (sig in BANK_SIGNATURES) {
            if (sig.bodyKeywords.any { compactBody.contains(it.lowercase()) }) return sig
        }
        for (sig in BANK_SIGNATURES) {
            if (sig.senderPrefixes.any { cleanSender.contains(it.lowercase()) }) return sig
        }
        return null
    }

    fun parse(
        sender: String,
        body: String,
        receivedMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ParsedBankSms? {
        val normalized = normalizeText(body)
        if (normalized.length < 8) return null
        if (isJunkOrOtp(normalized)) return null

        val bank = detectBank(sender, normalized)
        val hasBankingCue = bank != null ||
            normalized.contains("مانده") ||
            normalized.contains("موجودی") ||
            normalized.contains("حساب") ||
            normalized.contains("کارت") ||
            normalized.contains("واریز") ||
            normalized.contains("برداشت") ||
            normalized.contains("خرید") ||
            normalized.contains("پایا") ||
            normalized.contains("ساتنا")
        if (!hasBankingCue) return null

        // Determine sign/amount
        val signedMatch = SIGNED_AMOUNT.find(normalized)
        val labeledMatch = AMOUNT_LABELED.find(normalized)
        val unitMatch = AMOUNT_WITH_UNIT.findAll(normalized)
            .firstOrNull { m ->
                val prefix = normalized.substring((m.range.first - 14).coerceAtLeast(0), m.range.first)
                !prefix.contains("مانده") && !prefix.contains("موجودی") && !prefix.contains("balance", ignoreCase = true)
            }
        val lineStartMatch = AMOUNT_AT_LINE_START.find(normalized)

        var amountDigits: String? = null
        var unitToken: String? = null
        var signHint: SmsDirection? = null

        when {
            labeledMatch != null -> {
                amountDigits = labeledMatch.groupValues[1]
                unitToken = labeledMatch.groupValues[2].ifBlank { null }
            }
            signedMatch != null -> {
                signHint = if (signedMatch.groupValues[1] == "+") SmsDirection.INCOME else SmsDirection.EXPENSE
                amountDigits = signedMatch.groupValues[2]
                unitToken = signedMatch.groupValues[3].ifBlank { null }
            }
            unitMatch != null -> {
                amountDigits = unitMatch.groupValues[1]
                unitToken = unitMatch.groupValues[2].ifBlank { null }
            }
            lineStartMatch != null -> {
                amountDigits = lineStartMatch.groupValues[1]
            }
        }

        val rawAmount = amountDigits?.replace(",", "")?.toLongOrNull() ?: return null
        if (rawAmount <= 0L) return null

        // Detect unit: default is Rial for Iranian bank SMS unless "تومان"/"toman" explicitly present
        val isToman = when {
            unitToken != null -> unitToken.contains("تومان") || unitToken.equals("toman", ignoreCase = true)
            normalized.contains("تومان") && !normalized.contains("ریال") -> true
            else -> false
        }
        val amountRials = runCatching {
            if (isToman) Math.multiplyExact(rawAmount, 10L) else rawAmount
        }.getOrNull() ?: return null

        // Determine transaction direction
        val direction = detectDirection(normalized, signHint) ?: return null

        // Extract remaining balance (if present)
        val balanceMatch = BALANCE_PATTERN.find(normalized)
        val remainingBalanceRials = balanceMatch?.let { m ->
            val v = m.groupValues[1].replace(",", "").toLongOrNull() ?: return@let null
            val bUnit = m.groupValues[2]
            val balToman = bUnit.contains("تومان") || bUnit.equals("toman", ignoreCase = true) || (bUnit.isBlank() && isToman)
            if (balToman) runCatching { Math.multiplyExact(v, 10L) }.getOrNull() else v
        }

        // Extract account/card tail (last 4 digits when masked/long)
        val accountTail = extractAccountTail(normalized)

        // Extract transaction date (Jalali date in body, else SMS received date)
        val fallbackDay = Instant.ofEpochMilli(receivedMillis).atZone(zoneId).toLocalDate()
        val txEpochDay = extractJalaliEpochDay(normalized) ?: fallbackDay.toEpochDay()

        // Extract concise Persian caption
        val caption = extractCaption(normalized, direction)

        val dedupeHash = sha256Hex("${sender.trim().lowercase()}|$direction|$amountRials|$txEpochDay|${accountTail.orEmpty()}|${remainingBalanceRials ?: ""}")

        return ParsedBankSms(
            direction = direction,
            amountRials = amountRials,
            remainingBalanceRials = remainingBalanceRials,
            accountTail = accountTail,
            bankCode = bank?.code,
            bankName = bank?.persianName ?: "بانک",
            transactionEpochDay = txEpochDay,
            caption = caption,
            dedupeHash = dedupeHash,
            sender = sender.trim(),
            rawBody = body,
        )
    }

    private fun detectDirection(normalized: String, signHint: SmsDirection?): SmsDirection? {
        // Explicit Blu/Wepod/Melli phrases take top precedence
        val hasIncomeExact = normalized.contains("واریز") ||
            normalized.contains("بستانکار") ||
            normalized.contains("به حساب") && !normalized.contains("از حساب") ||
            normalized.contains("پول نشست") ||
            normalized.contains("برگشت خرید") ||
            normalized.contains("سود سپرده") ||
            normalized.contains("واریز حقوق")
        val hasExpenseExact = normalized.contains("برداشت") ||
            normalized.contains("بدهکار") ||
            normalized.contains("خرید") && !normalized.contains("برگشت خرید") ||
            normalized.contains("پرداخت") ||
            normalized.contains("انتقال از") ||
            normalized.contains("کسر از")

        return when {
            signHint != null -> signHint
            hasIncomeExact && !hasExpenseExact -> SmsDirection.INCOME
            hasExpenseExact && !hasIncomeExact -> SmsDirection.EXPENSE
            // When both appear (e.g. "برداشت برای خرید"), look at first occurrence
            INCOME_WORDS.containsMatchIn(normalized) && EXPENSE_WORDS.containsMatchIn(normalized) -> {
                val iPos = INCOME_WORDS.find(normalized)?.range?.first ?: Int.MAX_VALUE
                val ePos = EXPENSE_WORDS.find(normalized)?.range?.first ?: Int.MAX_VALUE
                if (iPos < ePos) SmsDirection.INCOME else SmsDirection.EXPENSE
            }
            INCOME_WORDS.containsMatchIn(normalized) -> SmsDirection.INCOME
            EXPENSE_WORDS.containsMatchIn(normalized) -> SmsDirection.EXPENSE
            else -> null
        }
    }

    private fun extractAccountTail(normalized: String): String? {
        val m = ACCOUNT_PATTERN.find(normalized) ?: return null
        val raw = m.groupValues[1]
        val digits = raw.filter { it in '0'..'9' }
        if (digits.length < 4) return null
        return digits.takeLast(4)
    }

    private fun extractJalaliEpochDay(normalized: String): Long? {
        val m = DATE_JALALI_PATTERN.find(normalized) ?: return null
        val rawY = m.groupValues[1].toIntOrNull() ?: return null
        val y = if (rawY < 100) 1400 + rawY else rawY
        val month = m.groupValues[2].toIntOrNull() ?: return null
        val day = m.groupValues[3].toIntOrNull() ?: return null
        return runCatching { JalaliDate(y, month, day).toEpochDay() }.getOrNull()
    }

    private fun extractCaption(normalized: String, direction: SmsDirection): String {
        for (kw in CAPTION_KEYWORDS) {
            if (normalized.contains(kw)) return kw
        }
        return if (direction == SmsDirection.INCOME) "واریز بانکی" else "برداشت بانکی"
    }

    private fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
