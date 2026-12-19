package ir.holoonext.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.holoonext.app.ui.theme.HolooMotion

/**
 * RTL-safe animated pill segmented control.
 * Replaces Material 3's SingleChoiceSegmentedButtonRow, whose itemShape corners
 * invert visually under LayoutDirection.Rtl.
 */
@Composable
fun HolooSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedColors: List<Color>? = null,
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val activeBg = selectedColors?.getOrNull(idx) ?: MaterialTheme.colorScheme.primary
                val activeFg = if (selectedColors == null) {
                    MaterialTheme.colorScheme.onPrimary
                } else if (activeBg.luminance() > 0.22f) {
                    Color(0xFF071311)
                } else {
                    Color.White
                }
                val containerColor by animateColorAsState(
                    targetValue = if (selected) activeBg else Color.Transparent,
                    animationSpec = HolooMotion.expressiveFastEffects(),
                    label = "seg_bg_$idx",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) activeFg else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = HolooMotion.expressiveFastEffects(),
                    label = "seg_fg_$idx",
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelect(idx)
                            },
                        ),
                    shape = RoundedCornerShape(12.dp),
                    color = containerColor,
                    shadowElevation = if (selected) 1.dp else 0.dp,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
