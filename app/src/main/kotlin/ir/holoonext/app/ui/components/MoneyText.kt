package ir.holoonext.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import ir.holoonext.app.core.money.CurrencyUnit
import ir.holoonext.app.core.money.MoneyFormatter
import ir.holoonext.app.ui.theme.HolooMotion
import ir.holoonext.app.ui.theme.tabularPersian

@Composable
fun MoneyText(
    rials: Long,
    unit: CurrencyUnit,
    modifier: Modifier = Modifier,
    persianDigits: Boolean = true,
    showUnit: Boolean = true,
    showSign: Boolean = false,
    masked: Boolean = false,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = 1,
) {
    val text = MoneyFormatter.formatAmount(
        rials = rials,
        unit = unit,
        persianDigits = persianDigits,
        showUnit = showUnit,
        showSign = showSign,
        masked = masked,
    )
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            fadeIn(HolooMotion.expressiveFastEffects()) togetherWith
                fadeOut(HolooMotion.expressiveFastEffects())
        },
        modifier = modifier,
        label = "money_mask_fade",
    ) { rendered ->
        val displayRendered = if (!masked && (rendered.startsWith("+") || rendered.startsWith("−"))) {
            val spaceIdx = rendered.indexOf(' ')
            if (spaceIdx > 0) {
                "\u2066${rendered.substring(0, spaceIdx)}\u2069${rendered.substring(spaceIdx)}"
            } else {
                "\u2066$rendered\u2069"
            }
        } else {
            rendered
        }
        Text(
            text = displayRendered,
            style = style.tabularPersian(persianDigits),
            color = color,
            maxLines = maxLines,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
