package com.example.interviewtrainer.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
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

val LocalIsDarkTheme = staticCompositionLocalOf { true }

data class AdaptiveWarmColors(
    val background: Color,
    val glassSurface: Color,
    val glassElevated: Color,
    val inputSurface: Color,
    val dialogSurface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentText: Color,
    val userBubble: Color,
    val dividerColor: Color
)

private val DarkWarmPalette = AdaptiveWarmColors(
    background = WarmObsidianBg,
    glassSurface = WarmGlassSurface,
    glassElevated = Color(0xD9261E18),
    inputSurface = Color(0xFF231E1A),
    dialogSurface = Color(0xFF1C1916),
    textPrimary = CrispWarmWhite,
    textSecondary = MutedSandTaupe,
    accentText = ChampagneGold,
    userBubble = UserBubbleCopper,
    dividerColor = SoftCopper.copy(alpha = 0.22f)
)

private val LightWarmPalette = AdaptiveWarmColors(
    background = PorcelainWarmLightBg,
    glassSurface = Color(0xEBFFFFFF),
    glassElevated = Color(0xFFF7F2EB),
    inputSurface = Color(0xFFF2ECE4),
    dialogSurface = Color(0xFFFFFDFB),
    textPrimary = DarkEspressoText,
    textSecondary = MutedBrownText,
    accentText = Color(0xFFB45309),
    userBubble = Color(0xFFFDE68A),
    dividerColor = WarmCopper.copy(alpha = 0.22f)
)

object WarmTheme {
    val colors: AdaptiveWarmColors
        @Composable
        @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkWarmPalette else LightWarmPalette
}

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
    tertiary = Color(0xFFB45309),
    background = PorcelainWarmLightBg,
    surface = WarmLightSurface,
    onPrimary = Color.White,
    onSecondary = DarkEspressoText,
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

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

fun Modifier.warmGlassCard(
    cornerRadius: Dp = 18.dp,
    borderWidth: Dp = 1.dp,
    containerColor: Color? = null,
    copperAlpha: Float = 0.40f,
    goldAlpha: Float = 0.15f
): Modifier = composed {
    val isDark = LocalIsDarkTheme.current
    val resolvedContainer = containerColor ?: WarmTheme.colors.glassSurface
    val shape: Shape = RoundedCornerShape(cornerRadius)

    this
        .shadow(
            elevation = if (isDark) 0.dp else 4.dp,
            shape = shape,
            ambientColor = WarmCopper.copy(alpha = 0.16f),
            spotColor = WarmAmber.copy(alpha = 0.16f)
        )
        .clip(shape)
        .background(resolvedContainer)
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(
                colors = listOf(
                    SoftCopper.copy(alpha = if (isDark) copperAlpha else copperAlpha * 1.15f),
                    WarmCopper.copy(alpha = copperAlpha * 0.75f),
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
    val isDark = LocalIsDarkTheme.current
    val bgColor = WarmTheme.colors.background
    val glowPrimary = if (isDark) WarmBronzeGlow.copy(alpha = 0.45f) else Color(0xFFFDE68A).copy(alpha = 0.45f)
    val glowSecondary = if (isDark) DeepEspressoGlow.copy(alpha = 0.30f) else Color(0xFFFED7AA).copy(alpha = 0.35f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .background(
                Brush.radialGradient(
                    colors = listOf(glowPrimary, glowSecondary, Color.Transparent),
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
        else listOf(Color(0xFF9CA3AF), Color(0xFF6B7280))
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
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
                color = WarmObsidianBg
            )
        }
    }
}