package com.rork.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Brand palette — NUR DOSTAVKA premium dark-blue aesthetic.
 * Deep navy backgrounds, electric blue accents, clean white surfaces.
 */
object Brand {
    // Primary navy — deep cinematic blue-black
    val Navy = Color(0xFF0B1221)
    val NavyDeep = Color(0xFF020617)
    val NavySoft = Color(0xFF111B2E)
    val NavyMist = Color(0xFF1E293B)
    val NavyGlass = Color(0xFF172554)

    // Electric blue accent — bright, energetic, modern
    val Blue = Color(0xFF0EA5E9)
    val BlueDeep = Color(0xFF0284C7)
    val BlueGlow = Color(0xFF38BDF8)
    val BlueSoft = Color(0xFFBAE6FD)
    val BlueDim = Color(0xFF0C4A6E)

    // Secondary accent — cyan spark for highlights
    val Cyan = Color(0xFF22D3EE)
    val CyanSoft = Color(0xFFCFFAFE)

    // Inks
    val Ink = Color(0xFF0F172A)
    val InkMuted = Color(0xFF94A3B8)
    val InkSoft = Color(0xFFCBD5E1)

    // Surfaces — pure white and soft elevated whites for cards on dark
    val Surface = Color(0xFFFFFFFF)
    val SurfaceElevated = Color(0xFFF8FAFC)
    val Cloud = Color(0xFFF1F5F9)
    val CloudDeep = Color(0xFFE2E8F0)
    val Line = Color(0xFFE2E8F0)
    val LineSoft = Color(0xFFF1F5F9)

    // Status
    val Success = Color(0xFF10B981)
    val SuccessSoft = Color(0xFFD1FAE5)
    val Warning = Color(0xFFF59E0B)
    val WarningSoft = Color(0xFFFEF3C7)
    val Danger = Color(0xFFEF4444)
    val DangerSoft = Color(0xFFFEE2E2)
    val Info = Color(0xFF3B82F6)
    val InfoSoft = Color(0xFFDBEAFE)

    // Legacy aliases — mapped to the new electric-blue palette so existing screens
    // that used amber/teal accents compile and are automatically restyled.
    val Amber = Blue
    val AmberDeep = BlueDeep
    val AmberGlow = BlueGlow
    val AmberSoft = BlueSoft
    val Teal = Cyan
    val TealSoft = CyanSoft
    val SurfaceWarm = Surface
}

private val NurDarkColorScheme = darkColorScheme(
    primary = Brand.Blue,
    onPrimary = Color.White,
    primaryContainer = Brand.BlueDeep,
    onPrimaryContainer = Color.White,
    secondary = Brand.Cyan,
    onSecondary = Brand.NavyDeep,
    secondaryContainer = Brand.CyanSoft,
    onSecondaryContainer = Brand.NavyDeep,
    tertiary = Brand.BlueGlow,
    onTertiary = Color.White,
    background = Brand.NavyDeep,
    onBackground = Color.White,
    surface = Brand.Surface,
    onSurface = Brand.Ink,
    surfaceVariant = Brand.SurfaceElevated,
    onSurfaceVariant = Brand.InkMuted,
    outline = Brand.Line,
    outlineVariant = Brand.LineSoft,
    error = Brand.Danger,
    onError = Color.White,
)

private val NurShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(40.dp),
)

private val NurTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.Black, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.8).sp),
    displayMedium = TextStyle(fontWeight = FontWeight.Black, fontSize = 40.sp, lineHeight = 48.sp, letterSpacing = (-1.0).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.4.sp),
)

@Composable
fun AppTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NurDarkColorScheme,
        typography = NurTypography,
        shapes = NurShapes,
        content = content
    )
}
