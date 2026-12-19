package ir.holoonext.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.holoonext.app.core.jalali.JalaliDate
import ir.holoonext.app.core.security.PinCrypto
import ir.holoonext.app.ui.theme.HolooMotion
import ir.holoonext.app.ui.theme.tabularPersian
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PinLockOverlay(
    pinRecord: PinCrypto.PinRecord,
    biometricEnabled: Boolean,
    persianDigits: Boolean,
    failedAttempts: Int,
    lockoutUntilMillis: Long,
    onRecordFailure: (attempts: Int, lockoutUntilMillis: Long) -> Unit,
    onClearFailures: () -> Unit,
    onRequestBiometric: () -> Unit,
    onUnlocked: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var verifying by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(lockoutUntilMillis) {
        nowMillis = System.currentTimeMillis()
        while (nowMillis < lockoutUntilMillis) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val remainingSeconds = ((lockoutUntilMillis - nowMillis).coerceAtLeast(0L) + 999L) / 1000L
    val isLockedOut = remainingSeconds > 0L

    fun onDigitPressed(digit: String) {
        if (isLockedOut || verifying || entered.length >= 4) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        errorMsg = null
        val next = entered + digit
        entered = next
        if (next.length == 4) {
            verifying = true
            scope.launch {
                val ok = withContext(Dispatchers.Default) {
                    PinCrypto.verifyPin(next, pinRecord)
                }
                verifying = false
                if (ok) {
                    entered = ""
                    onClearFailures()
                    onUnlocked()
                } else {
                    val nextAttempts = failedAttempts + 1
                    val cooldownMs = when {
                        nextAttempts >= 10 -> 300_000L
                        nextAttempts >= 8 -> 60_000L
                        nextAttempts >= 5 -> 30_000L
                        else -> 0L
                    }
                    val until = if (cooldownMs > 0L) System.currentTimeMillis() + cooldownMs else 0L
                    onRecordFailure(nextAttempts, until)
                    errorMsg = if (cooldownMs > 0L) {
                        val secs = cooldownMs / 1000L
                        "تلاش بیش از حد — لطفاً ${if (persianDigits) JalaliDate.toPersianDigits(secs.toString()) else secs} ثانیه صبر کنید"
                    } else {
                        "رمز عبور اشتباه است"
                    }
                    entered = ""
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text("هلو پلاس قفل است", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(6.dp))
            val statusText = when {
                isLockedOut -> {
                    val shown = if (persianDigits) JalaliDate.toPersianDigits(remainingSeconds.toString()) else remainingSeconds.toString()
                    "تلاش بیش از حد — لطفاً $shown ثانیه صبر کنید"
                }
                verifying -> "در حال بررسی رمز..."
                else -> errorMsg ?: "رمز ۴ رقمی خود را وارد کنید"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall.tabularPersian(persianDigits),
                color = if (isLockedOut || errorMsg != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(22.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(4) { idx ->
                    val filled = idx < entered.length
                    val dotColor by animateColorAsState(
                        targetValue = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        animationSpec = HolooMotion.expressiveFastEffects(),
                        label = "pin_dot_$idx",
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            Spacer(Modifier.height(30.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            row.forEach { d ->
                                PinKey(
                                    label = if (persianDigits) JalaliDate.toPersianDigits(d) else d,
                                    enabled = !isLockedOut && !verifying,
                                    modifier = Modifier.weight(1f),
                                ) { onDigitPressed(d) }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (biometricEnabled) {
                            Surface(
                                onClick = onRequestBiometric,
                                enabled = !isLockedOut && !verifying,
                                modifier = Modifier.weight(1f).height(62.dp),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Fingerprint,
                                        contentDescription = "ورود با اثر انگشت",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        PinKey(
                            label = if (persianDigits) "۰" else "0",
                            enabled = !isLockedOut && !verifying,
                            modifier = Modifier.weight(1f),
                        ) { onDigitPressed("0") }
                        Surface(
                            onClick = {
                                if (!verifying && entered.isNotEmpty()) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    entered = entered.dropLast(1)
                                }
                            },
                            enabled = !isLockedOut && !verifying,
                            modifier = Modifier.weight(1f).height(62.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "پاک کردن")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKey(
    label: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(62.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall.tabularPersian(false),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            )
        }
    }
}
