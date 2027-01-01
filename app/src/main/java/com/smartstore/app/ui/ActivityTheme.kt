package com.smartstore.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * الهوية البصرية المخصصة لكل نشاط تجاري فوق القاعدة الفاخرة لـ SmartStore.
 */
@Immutable
data class ActivityVisualIdentity(
    val code: String,
    val primaryLight: Color,
    val primaryDark: Color,
    val accent: Color,
    val accentSoftLight: Color,
    val accentSoftDark: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val icon: ImageVector
) {
    fun primary(darkTheme: Boolean): Color = if (darkTheme) primaryDark else primaryLight
    fun accentSoft(darkTheme: Boolean): Color = if (darkTheme) accentSoftDark else accentSoftLight
    fun heroBrush(): Brush = Brush.linearGradient(listOf(heroStart, heroMid, heroEnd))
    fun buttonBrush(): Brush = Brush.horizontalGradient(listOf(primaryLight, accent))
}

object ActivityVisualCatalog {
    val GENERAL = ActivityVisualIdentity(
        code = "general",
        primaryLight = Color(0xFF1D4ED8),
        primaryDark = Color(0xFF60A5FA),
        accent = Color(0xFF38BDF8),
        accentSoftLight = Color(0xFFEFF6FF),
        accentSoftDark = Color(0xFF1E3A8A),
        heroStart = Color(0xFF0F172A),
        heroMid = Color(0xFF1E293B),
        heroEnd = Color(0xFF1E3A8A),
        icon = SmartIcons.ActivityGeneral
    )

    private val MAP = mapOf(
        "electronics" to ActivityVisualIdentity(
            code = "electronics",
            primaryLight = Color(0xFF0369A1),
            primaryDark = Color(0xFF38BDF8),
            accent = Color(0xFF22D3EE),
            accentSoftLight = Color(0xFFE0F7FA),
            accentSoftDark = Color(0xFF082E42),
            heroStart = Color(0xFF030B14),
            heroMid = Color(0xFF08243E),
            heroEnd = Color(0xFF0B4263),
            icon = SmartIcons.ActivityElectronics
        ),
        "clothing" to ActivityVisualIdentity(
            code = "clothing",
            primaryLight = Color(0xFF1D4ED8),
            primaryDark = Color(0xFF60A5FA),
            accent = Color(0xFF38BDF8),
            accentSoftLight = Color(0xFFEFF6FF),
            accentSoftDark = Color(0xFF1E3A8A),
            heroStart = Color(0xFF0F172A),
            heroMid = Color(0xFF1E293B),
            heroEnd = Color(0xFF1E3A8A),
            icon = SmartIcons.ActivityClothing
        ),
        "restaurant" to ActivityVisualIdentity(
            code = "restaurant",
            primaryLight = Color(0xFFB45309),
            primaryDark = Color(0xFFFBBF24),
            accent = Color(0xFFF59E0B),
            accentSoftLight = Color(0xFFFFF7ED),
            accentSoftDark = Color(0xFF331D08),
            heroStart = Color(0xFF120A05),
            heroMid = Color(0xFF2E190B),
            heroEnd = Color(0xFF522D0E),
            icon = SmartIcons.ActivityRestaurant
        ),
        "pharmacy" to ActivityVisualIdentity(
            code = "pharmacy",
            primaryLight = Color(0xFF047857),
            primaryDark = Color(0xFF34D399),
            accent = Color(0xFF10B981),
            accentSoftLight = Color(0xFFECFDF5),
            accentSoftDark = Color(0xFF082E24),
            heroStart = Color(0xFF030F0C),
            heroMid = Color(0xFF082C24),
            heroEnd = Color(0xFF0E4D3E),
            icon = SmartIcons.ActivityPharmacy
        ),
        "grocery" to ActivityVisualIdentity(
            code = "grocery",
            primaryLight = Color(0xFF15803D),
            primaryDark = Color(0xFF4ADE80),
            accent = Color(0xFF22C55E),
            accentSoftLight = Color(0xFFF0FDF4),
            accentSoftDark = Color(0xFF0B2E19),
            heroStart = Color(0xFF040E07),
            heroMid = Color(0xFF0B2B16),
            heroEnd = Color(0xFF144A26),
            icon = SmartIcons.ActivityGrocery
        ),
        "retail" to ActivityVisualIdentity(
            code = "retail",
            primaryLight = Color(0xFF1D4ED8),
            primaryDark = Color(0xFF80D5CB),
            accent = Color(0xFFC9A227),
            accentSoftLight = Color(0xFFEFF6FF),
            accentSoftDark = Color(0xFF1E3A8A),
            heroStart = Color(0xFF0F172A),
            heroMid = Color(0xFF0B3A3B),
            heroEnd = Color(0xFF0B0F14),
            icon = SmartIcons.ActivityRetail
        ),
        "services" to ActivityVisualIdentity(
            code = "services",
            primaryLight = Color(0xFF1D4ED8),
            primaryDark = Color(0xFF2DD4BF),
            accent = Color(0xFF14B8A6),
            accentSoftLight = Color(0xFFF0FDFA),
            accentSoftDark = Color(0xFF082B2B),
            heroStart = Color(0xFF030D0D),
            heroMid = Color(0xFF092A2B),
            heroEnd = Color(0xFF0F4C4B),
            icon = SmartIcons.ActivityServices
        ),
        "wholesale" to ActivityVisualIdentity(
            code = "wholesale",
            primaryLight = Color(0xFF9A3412),
            primaryDark = Color(0xFFFB923C),
            accent = Color(0xFFF97316),
            accentSoftLight = Color(0xFFFFF7ED),
            accentSoftDark = Color(0xFF30170B),
            heroStart = Color(0xFF120804),
            heroMid = Color(0xFF2C140A),
            heroEnd = Color(0xFF52230E),
            icon = SmartIcons.ActivityWholesale
        ),
        "general" to GENERAL
    )

    fun forType(code: String): ActivityVisualIdentity = MAP[code] ?: GENERAL
}

val LocalActivityIdentity = staticCompositionLocalOf { ActivityVisualCatalog.GENERAL }

/**
 * شارة أنيقة تعرض أيقونة النشاط ونقطة لونه المميزة.
 */
@Composable
fun ActivityIdentityPill(
    label: String,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = androidx.compose.foundation.isSystemInDarkTheme()
) {
    val identity = LocalActivityIdentity.current
    val fg = identity.primary(darkTheme)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = identity.accentSoft(darkTheme),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(fg, CircleShape)
            )
            Icon(
                imageVector = identity.icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * شريحة مصغّرة لعرض خاصية منتج داخل بطاقات المخزون وشاشة البيع.
 */
@Composable
fun AttributeChipBadge(
    text: String,
    tone: String = "accent",
    modifier: Modifier = Modifier,
    darkTheme: Boolean = androidx.compose.foundation.isSystemInDarkTheme()
) {
    val identity = LocalActivityIdentity.current
    val sc = LocalSmartStoreColors.current
    val (bg, fg) = when (tone) {
        "warn" -> sc.warnBg to sc.warnFg
        "danger" -> sc.dangerBg to sc.dangerFg
        "success" -> sc.successBg to sc.successFg
        else -> identity.accentSoft(darkTheme) to identity.primary(darkTheme)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(0.8.dp, fg.copy(alpha = 0.22f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
