package com.example.interviewtrainer.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val WarmDarkColorScheme = darkColorScheme(
    primary = WarmCopper,
    secondary = WarmAmber,
    tertiary = ChampagneGold,
    background = WarmObsidianBg,
    surface = WarmGlassSurface,
    onPrimary = WarmObsidianBg,
    onSecondary = WarmObsidianBg,
    onBackground = CrispWarmWhite,
    onSurface = CrispWarmWhite,
    surfaceVariant = Color(0xFF26211D),
    onSurfaceVariant = MutedSandTaupe,
    error = SoftCoral
)

private val WarmLightColorScheme = lightColorScheme(
    primary = WarmCopper,
    secondary = WarmAmber,
    tertiary = SoftCopper,
    background = PorcelainWarmLightBg,
    surface = WarmLightSurface,
    onPrimary = Color.White,
    onSecondary = WarmObsidianBg,
    onBackground = DarkEspressoText,
    onSurface = DarkEspressoText,
    surfaceVariant = Color(0xFFE7E5E4),
    onSurfaceVariant = MutedBrownText,
    error = SoftCoral
)

@Composable
fun AIInterviewTrainerTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) WarmDarkColorScheme else WarmLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

fun Modifier.warmGlassCard(
    cornerRadius: Dp = 18.dp,
    borderWidth: Dp = 1.dp,
    containerColor: Color = WarmGlassSurface,
    copperAlpha: Float = 0.40f,
    goldAlpha: Float = 0.15f
): Modifier = composed {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    this
        .clip(shape)
        .background(containerColor)
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(
                colors = listOf(
                    SoftCopper.copy(alpha = copperAlpha),
                    WarmCopper.copy(alpha = copperAlpha * 0.7f),
                    SoftGold.copy(alpha = goldAlpha)
                ),
                start = Offset(0f, 0f),
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            ),
            shape = shape
        )
}

@Composable
fun WarmObsidianBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WarmObsidianBg)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        WarmBronzeGlow.copy(alpha = 0.45f),
                        DeepEspressoGlow.copy(alpha = 0.30f),
                        Color.Transparent
                    ),
                    center = Offset(540f, 180f),
                    radius = 950f
                )
            ),
        content = content
    )
}

@Composable
fun CopperGoldGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(22.dp)
    val gradient = Brush.horizontalGradient(
        colors = if (enabled) listOf(WarmCopper, WarmAmber, SoftGold)
        else listOf(Color(0xFF3F3A36), Color(0xFF292522))
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = shape,
                ambientColor = WarmCopper,
                spotColor = WarmAmber
            )
            .clip(shape)
            .background(gradient)
            .border(
                width = 1.dp,
                color = ChampagneGold.copy(alpha = if (enabled) 0.45f else 0.1f),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 15.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            icon?.invoke()
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (enabled) WarmObsidianBg else MutedSandTaupe
            )
        }
    }
}