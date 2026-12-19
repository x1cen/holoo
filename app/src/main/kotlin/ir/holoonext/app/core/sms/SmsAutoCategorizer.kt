package ir.holoonext.app.core.sms

data class KeywordRule(
    val keyword: String,
    val categoryId: Long,
    val directionFilter: SmsDirection? = null,
    val isEnabled: Boolean = true,
)

/**
 * Pure Kotlin keyword auto-categorizer supporting pipe-separated alternatives (e.g. "اسنپ|تپسی").
 * Longest matching keyword wins so specific rules override generic ones.
 */
object SmsAutoCategorizer {

    fun suggestCategoryId(
        text: String,
        direction: SmsDirection,
        rules: List<KeywordRule>,
    ): Long? {
        val normalized = BankSmsParser.normalizeText(text).lowercase()
        var bestCategoryId: Long? = null
        var bestScore = 0
        for (rule in rules) {
            if (!rule.isEnabled) continue
            if (rule.directionFilter != null && rule.directionFilter != direction) continue
            val alternatives = rule.keyword.split('|', '،', ',')
                .map { BankSmsParser.normalizeText(it).lowercase() }
                .filter { it.isNotBlank() }
            for (term in alternatives) {
                if (normalized.contains(term) && term.length > bestScore) {
                    bestScore = term.length
                    bestCategoryId = rule.categoryId
                }
            }
        }
        return bestCategoryId
    }
}
