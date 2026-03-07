package com.example.myjizhang

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.RowScope.weight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule

data class AppBottomDestination(
    val icon: String,
    val label: String
)

@Composable
fun AppGlassBottomBar(
    destinations: List<AppBottomDestination>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier
) {
    val tabsBackdrop = rememberLayerBackdrop()
    val isLightTheme = !isSystemInDarkTheme()
    val containerColor = if (isLightTheme) Color(0xFFF8FAFF).copy(alpha = 0.42f) else Color(0xFF121212).copy(alpha = 0.48f)
    val activeColor = if (isLightTheme) Color(0xFF1877F2).copy(alpha = 0.18f) else Color(0xFF4EA1FF).copy(alpha = 0.22f)
    val contentColor = if (isLightTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)

    Row(
        modifier = modifier
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .layerBackdrop(tabsBackdrop)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { Capsule() },
                effects = {
                    vibrancy()
                    blur(10.dp.toPx())
                    lens(18.dp.toPx(), 18.dp.toPx())
                },
                highlight = { Highlight.Default.copy(alpha = 0.18f) },
                shadow = { Shadow(alpha = 0.12f) },
                innerShadow = { InnerShadow(radius = 8.dp, alpha = 0.10f) },
                onDrawSurface = { drawRect(containerColor) }
            )
            .height(70.dp)
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        destinations.forEachIndexed { index, destination ->
            val selected = index == selectedIndex
            val itemModifier = if (selected) {
                Modifier.drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur(8.dp.toPx())
                        lens(12.dp.toPx(), 12.dp.toPx(), chromaticAberration = true)
                    },
                    highlight = { Highlight.Default.copy(alpha = 0.24f) },
                    shadow = { Shadow(alpha = 0.18f) },
                    innerShadow = { InnerShadow(radius = 10.dp, alpha = 0.12f) },
                    onDrawSurface = { drawRect(activeColor) }
                )
            } else {
                Modifier
            }

            Box(
                modifier = itemModifier
                    .clip(Capsule())
                    .clickable { onSelected(index) }
                    .fillMaxHeight()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    androidx.compose.material3.Text(destination.icon)
                    androidx.compose.material3.Text(
                        text = destination.label,
                        color = contentColor,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
