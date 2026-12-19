package ir.holoonext.app.core.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ir.holoonext.app.R
import ir.holoonext.app.core.money.MoneyFormatter
import ir.holoonext.app.data.local.AppPreferences
import ir.holoonext.app.data.local.HolooDatabase
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = AppPreferences(applicationContext).preferences.first()
        if (!prefs.remindersEnabled) return Result.success()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        ensureChannels(applicationContext)
        val existingDb = (applicationContext as? ir.holoonext.app.HolooApplication)?.container?.database
        val db = existingDb ?: HolooDatabase.create(applicationContext)
        val shouldClose = existingDb == null
        try {
            val todayEpoch = LocalDate.now().toEpochDay()
            val dueChecks = db.checkDao().getDueChecks(maxDay = todayEpoch + 3)
                .filter { it.alarmEnabled && it.dueEpochDay - it.alarmDaysBefore <= todayEpoch }
            if (dueChecks.isNotEmpty()) {
                val total = dueChecks.sumOf { it.amountRials }
                val amtText = MoneyFormatter.formatAmount(total, prefs.currencyUnit, prefs.persianDigits, masked = prefs.hideBalances)
                val text = "${dueChecks.size} چک نزدیک یا سررسیدگذشته — مجموع $amtText"
                postNotification(
                    id = 1001,
                    channelId = CHANNEL_CHECKS,
                    title = "یادآور چک‌ها",
                    body = text,
                )
            }

            val dueInstallments = db.loanDao().getDueInstallments(maxDay = todayEpoch + 3)
            if (dueInstallments.isNotEmpty()) {
                val total = dueInstallments.sumOf { it.amountRials }
                val amtText = MoneyFormatter.formatAmount(total, prefs.currencyUnit, prefs.persianDigits, masked = prefs.hideBalances)
                val text = "${dueInstallments.size} قسط نزدیک یا معوق — مجموع $amtText"
                postNotification(
                    id = 1002,
                    channelId = CHANNEL_LOANS,
                    title = "یادآور اقساط وام",
                    body = text,
                )
            }

            val dueRecurring = db.planningDao().getDueRecurring(maxDay = todayEpoch)
            if (dueRecurring.isNotEmpty()) {
                postNotification(
                    id = 1003,
                    channelId = CHANNEL_RECURRING,
                    title = "پرداخت‌های دوره‌ای آماده ثبت",
                    body = "${dueRecurring.size} تراکنش دوره‌ای سررسید شده است",
                )
            }
        } finally {
            if (shouldClose) db.close()
        }
        return Result.success()
    }

    private fun postNotification(id: Int, channelId: String, title: String, body: String) {
        val intent = applicationContext.packageManager
            .getLaunchIntentForPackage(applicationContext.packageName)
            ?.apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP }
            ?: Intent().setPackage(applicationContext.packageName)
        val pending = PendingIntent.getActivity(
            applicationContext,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val publicNotif = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("هلو پلاس")
            .setContentText("یادآور مالی جدید دارید")
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        val notif = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotif)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(id, notif)
    }

    companion object {
        const val CHANNEL_CHECKS = "checks_channel"
        const val CHANNEL_LOANS = "loans_channel"
        const val CHANNEL_RECURRING = "recurring_channel"
        private const val WORK_NAME = "holoo_daily_reminders"

        fun ensureChannels(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_CHECKS, context.getString(R.string.notif_channel_checks), NotificationManager.IMPORTANCE_DEFAULT)
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_LOANS, context.getString(R.string.notif_channel_loans), NotificationManager.IMPORTANCE_DEFAULT)
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_RECURRING, context.getString(R.string.notif_channel_recurring), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<ReminderWorker>(12, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req,
            )
        }
    }
}
