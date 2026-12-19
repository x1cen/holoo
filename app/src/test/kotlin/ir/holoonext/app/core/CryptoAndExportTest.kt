package ir.holoonext.app.core

import ir.holoonext.app.core.export.CsvExporter
import ir.holoonext.app.core.export.XlsxExporter
import ir.holoonext.app.core.security.BackupCrypto
import ir.holoonext.app.core.security.PinCrypto
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class CryptoAndExportTest {

    @Test
    fun pinHashAndConstantTimeVerify() {
        val rec = PinCrypto.hashPin("1384")
        assertTrue(PinCrypto.verifyPin("1384", rec))
        assertFalse(PinCrypto.verifyPin("1385", rec))
        assertFalse(rec.hashBase64.contains("1384"))
    }

    @Test
    fun aesGcmBackupRoundTripAndWrongPassphraseRejected() {
        val secret = """{"accounts":[{"title":"بلوبانک"}]}""".toByteArray(Charsets.UTF_8)
        val encrypted = BackupCrypto.encrypt(secret, "StrongPass!1405")
        assertTrue(BackupCrypto.isEncrypted(encrypted))
        assertFalse(encrypted.toString(Charsets.UTF_8).contains("بلوبانک"))

        val decrypted = BackupCrypto.decrypt(encrypted, "StrongPass!1405")
        assertArrayEquals(secret, decrypted)

        val wrong = runCatching { BackupCrypto.decrypt(encrypted, "WrongPass") }
        assertTrue(wrong.isFailure)
    }

    @Test
    fun csvIncludesUtf8BomAndRfc4180Escaping() {
        val bytes = CsvExporter.export(
            headers = listOf("عنوان", "مبلغ"),
            rows = listOf(listOf("خرید، \"تست\"", "۱۰۰,۰۰۰"))
        )
        assertTrue(bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte())
        val text = String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        assertTrue(text.contains("\"خرید، \"\"تست\"\"\""))
    }

    @Test
    fun xlsxIsValidRtlOoxmlZipArchive() {
        val bytes = XlsxExporter.export(
            sheetName = "تراکنش‌ها",
            headers = listOf("تاریخ", "شرح", "مبلغ"),
            rows = listOf(listOf("۱۴۰۵/۰۹/۲۸", "رستوران", "۳۵۰,۰۰۰")),
        )
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                entries[e.name] = zis.readBytes().toString(Charsets.UTF_8)
                e = zis.nextEntry
            }
        }
        assertTrue("[Content_Types].xml" in entries)
        assertTrue("xl/workbook.xml" in entries)
        assertTrue("xl/worksheets/sheet1.xml" in entries)
        assertTrue(entries["xl/worksheets/sheet1.xml"]!!.contains("rightToLeft=\"1\""))
        assertTrue(entries["xl/worksheets/sheet1.xml"]!!.contains("رستوران"))
    }

    @Test
    fun aesGcmHeaderTamperingIsRejected() {
        val secret = """{"accounts":[{"title":"ملی"}]}""".toByteArray(Charsets.UTF_8)
        val encrypted = BackupCrypto.encrypt(secret, "StrongPass!1405")
        val tampered = encrypted.copyOf()
        // Flip a byte inside the iterations field (bytes 6..9), covered by HPLUS2 full-header AAD
        tampered[9] = (tampered[9].toInt() xor 0x01).toByte()
        val result = runCatching { BackupCrypto.decrypt(tampered, "StrongPass!1405") }
        assertTrue(result.isFailure)
    }

    @Test
    fun csvNeutralizesFormulaInjectionWhileKeepingNumbers() {
        val bytes = CsvExporter.export(
            headers = listOf("شرح", "مبلغ"),
            rows = listOf(
                listOf("=CMD|' /C calc'!A0", "100"),
                listOf("+SUM(A1:A2)", "200"),
                listOf("@SUM(1,2)", "-1,250,000"),
            ),
        )
        val text = String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        assertTrue(text.contains("'=CMD|' /C calc'!A0"))
        assertTrue(text.contains("'+SUM(A1:A2)"))
        assertTrue(text.contains("'@SUM(1,2)"))
        assertTrue(text.contains(",\"-1,250,000\"") || text.contains(",-1,250,000"))
    }
}
