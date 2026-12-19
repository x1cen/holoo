package ir.holoonext.app.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import ir.holoonext.app.MainActivity
import ir.holoonext.app.core.jalali.EpochDayRange
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.core.money.MoneyFormatter
import ir.holoonext.app.data.local.AppPreferences
import ir.holoonext.app.data.local.HolooDatabase
import ir.holoonext.app.data.repository.ReportAnalytics
import kotlinx.coroutines.flow.first

class HolooGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = AppPreferences(context).preferences.first()
        val existingDb = (context.applicationContext as? ir.holoonext.app.HolooApplication)?.container?.database
        val db = existingDb ?: HolooDatabase.create(context)
        val shouldClose = existingDb == null
        val totalWorth: Long
        val monthInc: Long
        val monthExp: Long
        try {
            val accounts = db.accountDao().getAll()
            val txs = db.transactionDao().getAll()
            val today = JalaliDate.today()
            val range = EpochDayRange.forJalaliMonth(today.year, today.month)
            totalWorth = ReportAnalytics.computeAccountBalances(accounts, txs).sumOf { it.balanceRials }
            val totals = ReportAnalytics.computePeriodTotals(txs, range)
            monthInc = totals.first
            monthExp = totals.second
        } finally {
            if (shouldClose) db.close()
        }

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color(0xFF0F766E))
                    .cornerRadius(20.dp)
                    .padding(14.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "موجودی کل هلو پلاس",
                    style = TextStyle(color = ColorProvider(Color(0xFFCCFBF1)), fontSize = 12.sp),
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = MoneyFormatter.formatAmount(totalWorth, prefs.currencyUnit, prefs.persianDigits, masked = prefs.hideBalances),
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 20.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(GlanceModifier.height(10.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    Text(
                        text = "درآمد: ${MoneyFormatter.formatCompact(monthInc, prefs.currencyUnit, prefs.persianDigits)}",
                        style = TextStyle(color = ColorProvider(Color(0xFF6EE7B7)), fontSize = 12.sp),
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    Text(
                        text = "هزینه: ${MoneyFormatter.formatCompact(monthExp, prefs.currencyUnit, prefs.persianDigits)}",
                        style = TextStyle(color = ColorProvider(Color(0xFFFCA5A5)), fontSize = 12.sp),
                        modifier = GlanceModifier.defaultWeight(),
                    )
                }
            }
        }
    }
}

class HolooGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HolooGlanceWidget()
}
