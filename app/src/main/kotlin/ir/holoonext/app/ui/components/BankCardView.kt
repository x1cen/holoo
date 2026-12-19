package ir.holoonext.app.ui.components

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.holoonext.app.core.money.CurrencyUnit
import ir.holoonext.app.data.local.entity.AccountEntity
import ir.holoonext.app.data.local.entity.AccountType
import ir.holoonext.app.data.local.entity.BankEntity
import ir.holoonext.app.ui.theme.parseHexColor
import ir.holoonext.app.ui.theme.tabularPersian

@Composable
fun BankCardView(
    account: AccountEntity,
    bank: BankEntity?,
    balanceRials: Long,
    unit: CurrencyUnit,
    persianDigits: Boolean,
    masked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onCopied: ((String) -> Unit)? = null,
) {
    val startColor = parseHexColor(bank?.brandHexStart ?: account.colorHex, Color(0xFF0F766E))
    val endColor = parseHexColor(bank?.brandHexEnd ?: "#042F2E", Color(0xFF042F2E))
    val context = LocalContext.current

    Surface(
        modifier = modifier
            .width(268.dp)
            .height(158.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 2.dp,
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(startColor, endColor)))
                .padding(18.dp),
        ) {
            // Subtle decorative geometric accent
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .align(Alignment.BottomStart)
                    .offset(x = (-30).dp, y = 34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (account.accountType == AccountType.BANK) Icons.Rounded.CreditCard else Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = account.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = bank?.persianName ?: account.accountType.labelFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                        }
                    }

                    val copyTarget = account.cardNumber.ifBlank { account.sheba.ifBlank { account.accountNumber } }
                    if (copyTarget.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = ClipData.newPlainText("card", copyTarget).apply {
                                    description.extras = PersistableBundle().apply {
                                        val key = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            ClipDescription.EXTRA_IS_SENSITIVE
                                        } else {
                                            "android.content.extra.IS_SENSITIVE"
                                        }
                                        putBoolean(key, true)
                                    }
                                }
                                cm?.setPrimaryClip(clip)
                                onCopied?.invoke("شماره کارت/حساب کپی شد")
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "کپی شماره کارت",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                Column {
                    Text(
                        text = "موجودی فعلی",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                    MoneyText(
                        rials = balanceRials,
                        unit = unit,
                        persianDigits = persianDigits,
                        masked = masked,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }

                Spacer(Modifier.height(10.dp))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val pan = formatMaskedCard(account.cardNumber, account.accountNumber)
                    Text(
                        text = pan,
                        style = MaterialTheme.typography.labelMedium.tabularPersian(false),
                        color = Color.White.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun formatMaskedCard(card: String, accNo: String): String {
    val digits = card.filter { it.isDigit() }
    if (digits.length >= 16) {
        return "${digits.take(4)}  ••••  ••••  ${digits.takeLast(4)}"
    }
    if (digits.length >= 4) {
        return "••••  ••••  ${digits.takeLast(4)}"
    }
    val acc = accNo.trim()
    return if (acc.isNotBlank()) acc else "کیف پول آفلاین"
}
