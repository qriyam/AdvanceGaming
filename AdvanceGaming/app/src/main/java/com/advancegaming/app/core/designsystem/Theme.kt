package com.advancegaming.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.advancegaming.app.R

// ---------- ফন্ট ----------
val HindSiliguriFamily = FontFamily(
    Font(R.font.hind_siliguri_regular, FontWeight.Normal),
    Font(R.font.hind_siliguri_medium, FontWeight.Medium),
    Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
    Font(R.font.hind_siliguri_bold, FontWeight.Bold),
)

// ---------- রঙ (Light) ----------
object AgColors {
    val Background = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFF111827)
    val TextSecondary = Color(0xFF6B7280)
    val Accent = Color(0xFF6D4AFF)
    val AccentSoft = Color(0xFFF1EEFF)
    val AccentDark = Color(0xFF3B22B8)
    val Success = Color(0xFF16A36A)
    val Warning = Color(0xFFF59E0B)
    val Error = Color(0xFFDC2626)
    val Surface = Color(0xFFF8FAFC)
    val Border = Color(0xFFE5E7EB)

    /** Gradient brush for hero/banner backgrounds */
    fun gradientHero(primary: Color): androidx.compose.ui.graphics.Brush =
        androidx.compose.ui.graphics.Brush.verticalGradient(
            colors = listOf(primary, primary.copy(alpha = 0.72f))
        )
}

// ---------- রঙ (Dark) ----------
object AgColorsDark {
    val Background = Color(0xFF0F172A)
    val Surface = Color(0xFF1E293B)
    val SurfaceVariant = Color(0xFF334155)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFE2E8F0)
    val Accent = Color(0xFF2563EB)           // vibrant blue in dark
    val AccentSoft = Color(0xFF1E3A8A)
    val AccentDark = Color(0xFF60A5FA)
    val Border = Color(0xFF334155)
    val Success = Color(0xFF34C87A)
    val Warning = Color(0xFFFBBF24)
    val Error = Color(0xFFFF5A5A)
}

/** 8dp spacing system */
object Spacing {
    val xs = 4.dp; val sm = 8.dp; val md = 16.dp; val lg = 24.dp; val xl = 32.dp
}

// ---------- Color Schemes ----------
private val LightColors = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEFF6FF),
    onPrimaryContainer = Color(0xFF1D4ED8),
    secondary = AgColors.TextSecondary,
    onSecondary = Color.White,
    secondaryContainer = AgColors.AccentSoft,
    onSecondaryContainer = AgColors.AccentDark,
    background = AgColors.Background,
    onBackground = AgColors.TextPrimary,
    surface = AgColors.Background,
    onSurface = AgColors.TextPrimary,
    surfaceVariant = AgColors.Surface,
    onSurfaceVariant = AgColors.TextSecondary,
    outline = AgColors.Border,
    outlineVariant = AgColors.Border,
    error = AgColors.Error,
    onError = Color.White,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = AgColors.Surface,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFF93C5FD),
    secondary = AgColorsDark.TextSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E3A8A),
    onSecondaryContainer = Color(0xFF93C5FD),
    background = AgColorsDark.Background,
    onBackground = Color.White,
    surface = AgColorsDark.Surface,
    onSurface = Color.White,
    surfaceVariant = AgColorsDark.SurfaceVariant,
    onSurfaceVariant = AgColorsDark.TextSecondary,
    outline = AgColorsDark.Border,
    outlineVariant = AgColorsDark.Border,
    error = AgColorsDark.Error,
    onError = Color.White,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = AgColorsDark.Background,
    surfaceContainerLow = AgColorsDark.Surface,
    surfaceContainer = AgColorsDark.Surface,
    surfaceContainerHigh = AgColorsDark.SurfaceVariant,
    surfaceContainerHighest = AgColorsDark.SurfaceVariant,
)

// ---------- Typography (Hind Siliguri font) ----------
private fun agStyle(
    size: Float,
    lineHeight: Float,
    weight: FontWeight = FontWeight.Normal,
) = TextStyle(
    fontFamily = HindSiliguriFamily,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
)

private val AgTypography = Typography(
    displaySmall   = agStyle(34f, 42f, FontWeight.Bold),
    headlineLarge  = agStyle(30f, 38f, FontWeight.Bold),
    headlineMedium = agStyle(26f, 34f, FontWeight.Bold),
    headlineSmall  = agStyle(22f, 30f, FontWeight.Bold),
    titleLarge     = agStyle(20f, 28f, FontWeight.SemiBold),
    titleMedium    = agStyle(16f, 24f, FontWeight.SemiBold),
    titleSmall     = agStyle(14f, 20f, FontWeight.SemiBold),
    bodyLarge      = agStyle(16f, 24f),
    bodyMedium     = agStyle(14f, 20f),
    bodySmall      = agStyle(12f, 16f),
    labelLarge     = agStyle(14f, 20f, FontWeight.Medium),
    labelMedium    = agStyle(12f, 16f, FontWeight.Medium),
    labelSmall     = agStyle(11f, 16f, FontWeight.Medium),
)

private val AgShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small      = RoundedCornerShape(8.dp),
    medium     = RoundedCornerShape(12.dp),
    large      = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

// ---------- Theme composable ----------
@Composable
fun AdvanceGamingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography  = AgTypography,
        shapes      = AgShapes,
        content     = content,
    )
}

