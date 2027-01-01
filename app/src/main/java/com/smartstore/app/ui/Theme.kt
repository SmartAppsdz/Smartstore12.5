package com.smartstore.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartstore.app.R
import com.smartstore.app.data.ActivityRegistry

/* ─── Brand Core – SmartStore Fintech Slate & Royal Blue Design System ─── */
val DeepTeal        = Color(0xFF1E3A8A)
val BrightTeal      = Color(0xFF60A5FA)
val ChampagneGold   = Color(0xFFE2E8F0)
val ObsidianBg      = Color(0xFF0B1120)
val GraphiteSurface = Color(0xFF111827)
val WarmOffWhite    = Color(0xFFF4F6F9)
val NavyHeroStart   = Color(0xFF0F172A)
val NavyHeroEnd     = Color(0xFF1E3A8A)
val NavyHeroMid     = Color(0xFF1E293B)
val CyanAccent      = Color(0xFF38BDF8)
val IndigoAccent    = Color(0xFF2563EB)
val BluePrimary     = Color(0xFF1D4ED8)
val EmeraldProfit   = Color(0xFF059669)
val AmberWarn       = Color(0xFFD97706)
val RoseAlert       = Color(0xFFDC2626)

/* ─── Semantic tokens (preserves all 15+ screen references + adds Executive tokens) ─ */
@Immutable
data class SmartStoreSemanticColors(
    val archiveBg: Color,
    val archiveIcon: Color,
    val archiveFg: Color,
    val successFg: Color,
    val successBg: Color,
    val warnFg: Color,
    val warnBg: Color,
    val dangerFg: Color,
    val dangerBg: Color,
    val cardBorder: Color,
    val cardBorderStrong: Color,
    val subtleSurface: Color,
    val elevatedSurface: Color,
    val heroOverlay: Color,
    val dividerSoft: Color,
    val glassBg: Color,
    val glassBorder: Color,
    val shimmerHint: Color,
    val champagneAccent: Color
)

private val LightSemanticColors = SmartStoreSemanticColors(
    archiveBg        = Color(0xFFEFF6FF),
    archiveIcon      = Color(0xFF1D4ED8),
    archiveFg        = Color(0xFF1E3A8A),
    successFg        = Color(0xFF059669),
    successBg        = Color(0xFFD1FAE5).copy(alpha = 0.70f),
    warnFg           = Color(0xFFD97706),
    warnBg           = Color(0xFFFEF3C7).copy(alpha = 0.75f),
    dangerFg         = Color(0xFFDC2626),
    dangerBg         = Color(0xFFFEE2E2).copy(alpha = 0.75f),
    cardBorder       = Color(0xFFE2E8F0),
    cardBorderStrong = Color(0xFFCBD5E1),
    subtleSurface    = Color(0xFFF8FAFC),
    elevatedSurface  = Color(0xFFFFFFFF),
    heroOverlay      = Color(0xFF0F172A),
    dividerSoft      = Color(0xFFE2E8F0),
    glassBg          = Color.White.copy(alpha = 0.10f),
    glassBorder      = Color.White.copy(alpha = 0.18f),
    shimmerHint      = Color(0xFF94A3B8).copy(alpha = 0.14f),
    champagneAccent  = Color(0xFF93C5FD)
)

private val DarkSemanticColors = SmartStoreSemanticColors(
    archiveBg        = Color(0xFF1E293B),
    archiveIcon      = Color(0xFF60A5FA),
    archiveFg        = Color(0xFFDBEAFE),
    successFg        = Color(0xFF34D399),
    successBg        = Color(0xFF064E3B).copy(alpha = 0.55f),
    warnFg           = Color(0xFFFBBF24),
    warnBg           = Color(0xFF78350F).copy(alpha = 0.45f),
    dangerFg         = Color(0xFFF87171),
    dangerBg         = Color(0xFF7F1D1D).copy(alpha = 0.45f),
    cardBorder       = Color(0xFF1F2937),
    cardBorderStrong = Color(0xFF334155),
    subtleSurface    = Color(0xFF0F172A),
    elevatedSurface  = Color(0xFF111827),
    heroOverlay      = Color(0xFF020617),
    dividerSoft      = Color(0xFF1F2937),
    glassBg          = Color.White.copy(alpha = 0.08f),
    glassBorder      = Color.White.copy(alpha = 0.14f),
    shimmerHint      = Color.White.copy(alpha = 0.06f),
    champagneAccent  = Color(0xFF60A5FA)
)

val LocalSmartStoreColors = staticCompositionLocalOf { LightSemanticColors }

/* ─── Reusable Executive Fintech Brushes ────────────────────────────────── */
val BrandHeroBrush: Brush
    get() = Brush.linearGradient(
        listOf(
            Color(0xFF0F172A),
            Color(0xFF1E293B),
            Color(0xFF1E3A8A)
        )
    )

val BrandButtonBrush: Brush
    get() = Brush.horizontalGradient(
        listOf(
            Color(0xFF1D4ED8),
            Color(0xFF2563EB)
        )
    )

val BrandEmblemBrush: Brush
    get() = Brush.linearGradient(
        listOf(
            Color(0xFF0F172A),
            Color(0xFF1E3A8A),
            Color(0xFF2563EB)
        )
    )

/* ─── Light scheme (from smartstore_jetpack_compose_theme.kt.md) ─────────── */
private val LightColors = lightColorScheme(
    primary                 = Color(0xFF1D4ED8),
    onPrimary               = Color(0xFFFFFFFF),
    primaryContainer        = Color(0xFFEFF6FF),
    onPrimaryContainer      = Color(0xFF1E3A8A),
    secondary               = Color(0xFF475569),
    onSecondary             = Color(0xFFFFFFFF),
    secondaryContainer      = Color(0xFFE2E8F0),
    onSecondaryContainer    = Color(0xFF0F172A),
    tertiary                = Color(0xFF059669),
    onTertiary              = Color(0xFFFFFFFF),
    tertiaryContainer       = Color(0xFFD1FAE5),
    onTertiaryContainer     = Color(0xFF065F46),
    error                   = Color(0xFFDC2626),
    onError                 = Color(0xFFFFFFFF),
    errorContainer          = Color(0xFFFEE2E2),
    onErrorContainer        = Color(0xFF991B1B),
    background              = Color(0xFFF4F6F9),
    onBackground            = Color(0xFF0F172A),
    surface                 = Color(0xFFFFFFFF),
    onSurface               = Color(0xFF0F172A),
    surfaceVariant          = Color(0xFFF1F5F9),
    onSurfaceVariant        = Color(0xFF64748B),
    surfaceContainerLowest  = Color(0xFFFFFFFF),
    surfaceContainerLow     = Color(0xFFF8FAFC),
    surfaceContainer        = Color(0xFFF1F5F9),
    surfaceContainerHigh    = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFCBD5E1),
    outline                 = Color(0xFF94A3B8),
    outlineVariant          = Color(0xFFE2E8F0),
    inverseSurface          = Color(0xFF0F172A),
    inverseOnSurface        = Color(0xFFF8FAFC),
    inversePrimary          = Color(0xFF93C5FD),
    scrim                   = Color(0xFF020617)
)

/* ─── Dark scheme – Slate & Royal Blue ──────────────────────────────────── */
private val DarkColors = darkColorScheme(
    primary                 = Color(0xFF60A5FA),
    onPrimary               = Color(0xFF0F172A),
    primaryContainer        = Color(0xFF1E3A8A),
    onPrimaryContainer      = Color(0xFFDBEAFE),
    secondary               = Color(0xFF94A3B8),
    onSecondary             = Color(0xFF0F172A),
    secondaryContainer      = Color(0xFF1E293B),
    onSecondaryContainer    = Color(0xFFE2E8F0),
    tertiary                = Color(0xFF34D399),
    onTertiary              = Color(0xFF064E3B),
    tertiaryContainer       = Color(0xFF065F46),
    onTertiaryContainer     = Color(0xFFD1FAE5),
    error                   = Color(0xFFF87171),
    onError                 = Color(0xFF7F1D1D),
    errorContainer          = Color(0xFF7F1D1D),
    onErrorContainer        = Color(0xFFFEE2E2),
    background              = Color(0xFF0B1120),
    onBackground            = Color(0xFFF1F5F9),
    surface                 = Color(0xFF111827),
    onSurface               = Color(0xFFF1F5F9),
    surfaceVariant          = Color(0xFF1E293B),
    onSurfaceVariant        = Color(0xFF94A3B8),
    surfaceContainerLowest  = Color(0xFF020617),
    surfaceContainerLow     = Color(0xFF0F172A),
    surfaceContainer        = Color(0xFF111827),
    surfaceContainerHigh    = Color(0xFF1E293B),
    surfaceContainerHighest = Color(0xFF334155),
    outline                 = Color(0xFF475569),
    outlineVariant          = Color(0xFF1F2937),
    inverseSurface          = Color(0xFFF1F5F9),
    inverseOnSurface        = Color(0xFF0F172A),
    inversePrimary          = Color(0xFF1D4ED8),
    scrim                   = Color(0xFF000000)
)

/* ─── Shapes ─────────────────────────────────────────────────────────────── */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small      = RoundedCornerShape(8.dp),
    medium     = RoundedCornerShape(16.dp),
    large      = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

/* ─── Typography – Noto Kufi Arabic + Tabular Numbers ────────────────────── */
val AppFontFamily = FontFamily(
    Font(R.font.noto_kufi_arabic_regular, FontWeight.Normal),
    Font(R.font.noto_kufi_arabic_regular, FontWeight.Medium),
    Font(R.font.noto_kufi_arabic_bold, FontWeight.SemiBold),
    Font(R.font.noto_kufi_arabic_bold, FontWeight.Bold),
    Font(R.font.noto_kufi_arabic_bold, FontWeight.ExtraBold)
)

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = AppFontFamily,
        fontSize = 28.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontSize = 19.sp,
        lineHeight = 27.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    ),
    titleSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    ),
    bodyLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontSize = 14.5.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = "tnum"
    ),
    bodySmall = TextStyle(
        fontFamily = AppFontFamily,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    )
)

private val LatinTypography = AppTypography.copy(
    displayLarge = AppTypography.displayLarge.copy(fontFamily = FontFamily.Default),
    displayMedium = AppTypography.displayMedium.copy(fontFamily = FontFamily.Default),
    displaySmall = AppTypography.displaySmall.copy(fontFamily = FontFamily.Default),
    headlineLarge = AppTypography.headlineLarge.copy(fontFamily = FontFamily.Default),
    headlineMedium = AppTypography.headlineMedium.copy(fontFamily = FontFamily.Default),
    headlineSmall = AppTypography.headlineSmall.copy(fontFamily = FontFamily.Default),
    titleLarge = AppTypography.titleLarge.copy(fontFamily = FontFamily.Default),
    titleMedium = AppTypography.titleMedium.copy(fontFamily = FontFamily.Default),
    titleSmall = AppTypography.titleSmall.copy(fontFamily = FontFamily.Default),
    bodyLarge = AppTypography.bodyLarge.copy(fontFamily = FontFamily.Default),
    bodyMedium = AppTypography.bodyMedium.copy(fontFamily = FontFamily.Default),
    bodySmall = AppTypography.bodySmall.copy(fontFamily = FontFamily.Default),
    labelLarge = AppTypography.labelLarge.copy(fontFamily = FontFamily.Default),
    labelMedium = AppTypography.labelMedium.copy(fontFamily = FontFamily.Default),
    labelSmall = AppTypography.labelSmall.copy(fontFamily = FontFamily.Default)
)

@Composable
fun SmartStoreTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val activityType = try { ActivityRegistry.activeType(ctx) } catch (_: Exception) { "general" }
    val identity = ActivityVisualCatalog.forType(activityType)
    val semantic = if (darkTheme) DarkSemanticColors else LightSemanticColors
    // Noto Kufi is optimized for Arabic; Latin languages use the platform's native sans family.
    val typography = if (Tr.lang == "ar") AppTypography else LatinTypography
    val scheme = if (darkTheme) {
        DarkColors.copy(
            primary = identity.primaryDark,
            secondary = identity.accent,
            primaryContainer = identity.accentSoftDark,
            onPrimaryContainer = identity.primaryDark
        )
    } else {
        LightColors.copy(
            primary = identity.primaryLight,
            secondary = identity.accent,
            primaryContainer = identity.accentSoftLight,
            onPrimaryContainer = identity.primaryLight
        )
    }
    CompositionLocalProvider(
        LocalSmartStoreColors provides semantic,
        LocalActivityIdentity provides identity
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            shapes = AppShapes,
            content = content
        )
    }
}
