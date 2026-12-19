package ir.holoonext.app.core.export

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

/**
 * Generates RFC-4180 CSV with UTF-8 BOM and spreadsheet formula-injection neutralization
 * so Persian text opens accurately and safely in Microsoft Excel & Google Sheets.
 */
object CsvExporter {

    private val PURE_NUMERIC = Regex("""^[+-]?[0-9۰-۹,٬،.]+$""")

    fun export(headers: List<String>, rows: List<List<String>>): ByteArray {
        val sb = StringBuilder()
        sb.appendLine(headers.joinToString(",") { escape(it) })
        for (row in rows) {
            sb.appendLine(row.joinToString(",") { escape(it) })
        }
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        val body = sb.toString().toByteArray(StandardCharsets.UTF_8)
        return ByteArrayOutputStream(bom.size + body.size).use { out ->
            out.write(bom)
            out.write(body)
            out.toByteArray()
        }
    }

    private fun escape(field: String): String {
        val safe = if (
            field.isNotEmpty() &&
            field[0] in charArrayOf('=', '+', '-', '@', '\t', '\r') &&
            !PURE_NUMERIC.matches(field)
        ) {
            "'$field"
        } else {
            field
        }
        val needsQuote = safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuote) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else {
            safe
        }
    }
}
