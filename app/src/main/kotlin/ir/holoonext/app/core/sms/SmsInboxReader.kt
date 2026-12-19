package ir.holoonext.app.core.sms

import android.content.Context
import android.provider.Telephony
import java.time.LocalDate
import java.time.ZoneId

/**
 * Reads user-selected date window from Android SMS inbox (only when READ_SMS is granted).
 * Never transmits SMS contents off-device.
 */
object SmsInboxReader {

    fun scanInbox(
        context: Context,
        startDate: LocalDate,
        endDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<ParsedBankSms> {
        val startMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = endDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val results = mutableListOf<ParsedBankSms>()

        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
        )
        val selection = "${Telephony.Sms.DATE} >= ? AND ${Telephony.Sms.DATE} < ?"
        val args = arrayOf(startMillis.toString(), endMillis.toString())

        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            projection,
            selection,
            args,
            "${Telephony.Sms.DATE} DESC",
        )?.use { cursor ->
            val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
            val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
            while (cursor.moveToNext()) {
                val sender = if (addrIdx >= 0) cursor.getString(addrIdx).orEmpty() else ""
                val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                val dateMs = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
                val parsed = BankSmsParser.parse(sender, body, dateMs, zoneId)
                if (parsed != null) results.add(parsed)
            }
        }
        return results
    }
}
