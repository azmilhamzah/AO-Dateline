package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.TaskPriority
import com.example.ui.theme.KronoAmberGlow
import com.example.ui.theme.KronoGlassBorder
import com.example.ui.theme.KronoGlassBorderSubtle
import com.example.ui.theme.KronoGlassSurface
import com.example.ui.theme.KronoMauveSpotlight
import com.example.ui.theme.KronoOrangeRim
import com.example.ui.theme.KronoPlumBase
import com.example.ui.theme.KronoPlumDeep
import com.example.ui.theme.KronoPlumMid
import com.example.ui.theme.PriorityAColor
import com.example.ui.theme.PriorityBColor
import com.example.ui.theme.PriorityCColor
import com.example.ui.theme.PriorityDColor
import com.example.ui.theme.PriorityEColor

fun TaskPriority.accentColor(): Color = when (this) {
    TaskPriority.A -> PriorityAColor
    TaskPriority.B -> PriorityBColor
    TaskPriority.C -> PriorityCColor
    TaskPriority.D -> PriorityDColor
    TaskPriority.E -> PriorityEColor
}

@Composable
fun KronoAtmosphericBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        KronoPlumDeep,
                        KronoPlumBase,
                        KronoPlumDeep
                    )
                )
            )
            .drawBehind {
                // Warm amber-orange edge aura inspired by the studio frame glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            KronoOrangeRim.copy(alpha = 0.28f),
                            KronoAmberGlow.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(x = size.width * 0.92f, y = size.height * 0.08f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(x = size.width * 0.92f, y = size.height * 0.08f)
                )

                // Soft rose-mauve studio spotlight in the upper center
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            KronoMauveSpotlight.copy(alpha = 0.55f),
                            KronoPlumMid.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(x = size.width * 0.42f, y = size.height * 0.26f),
                        radius = size.maxDimension * 0.62f
                    ),
                    radius = size.maxDimension * 0.62f,
                    center = Offset(x = size.width * 0.42f, y = size.height * 0.26f)
                )

                // Subtle bottom-left warm amber floor reflection
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            KronoOrangeRim.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(x = size.width * 0.1f, y = size.height * 0.96f),
                        radius = size.maxDimension * 0.48f
                    ),
                    radius = size.maxDimension * 0.48f,
                    center = Offset(x = size.width * 0.1f, y = size.height * 0.96f)
                )
            },
        content = content
    )
}

fun Modifier.kronoGlassSurface(
    shape: Shape = RoundedCornerShape(26.dp),
    fillColor: Color = KronoGlassSurface,
    borderColor: Color = KronoGlassBorder,
    borderWidth: Dp = 1.dp
): Modifier = this
    .clip(shape)
    .background(fillColor)
    .border(width = borderWidth, color = borderColor, shape = shape)

fun Modifier.kronoSubtleGlass(
    shape: Shape = RoundedCornerShape(20.dp)
): Modifier = this
    .clip(shape)
    .background(Color(0x1EFFFFFF))
    .border(width = 1.dp, color = KronoGlassBorderSubtle, shape = shape)
