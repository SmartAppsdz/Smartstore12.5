package com.smartstore.app.ui
import com.smartstore.app.AppStrings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


/* رقم مالي على سطر واحد: يصغّر الخط تلقائياً حتى يتسع للعرض */
@Composable
internal fun FitValueText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    minFontSize: Float = 9f
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val maxWidth = constraints.maxWidth
        var size = style.fontSize.value.takeIf { it > 0f } ?: 18f
        while (size > minFontSize &&
            measurer.measure(AnnotatedString(text), style.copy(fontSize = size.sp), maxLines = 1).size.width > maxWidth
        ) size -= 0.5f
        Text(
            text = text,
            color = color,
            style = style,
            fontSize = size.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Label that stays on one line in every language: it shrinks the font until the text fits its width. */
@Composable
internal fun FitText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    minFontSize: Float = 11f
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val maxWidth = constraints.maxWidth
        var size = style.fontSize.value.takeIf { it > 0f } ?: 14f
        while (size > minFontSize &&
            measurer.measure(AnnotatedString(text), style.copy(fontSize = size.sp), maxLines = 1).size.width > maxWidth
        ) size -= 0.5f
        Text(
            text = text,
            color = color,
            style = style,
            fontSize = size.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun SummaryLine(label: String, value: String, color: Color) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FitText(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        FitValueText(
            text = value,
            color = color,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.weight(1f)
        )
    }
}

/* ─── Unified Premium UI Building Blocks ─────────────────────────────────── */

/** Squircle icon container with subtle tinted fill and optional hairline border. */
@Composable
internal fun SmartIconBadge(
    icon: ImageVector,
    tint: Color,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = 13.dp,
    backgroundAlpha: Float = 0.13f,
    bordered: Boolean = false
) {
    val shape = RoundedCornerShape(cornerRadius)
    val badgeBrush = Brush.linearGradient(
        listOf(
            tint.copy(alpha = (backgroundAlpha + 0.08f).coerceAtMost(0.32f)),
            tint.copy(alpha = (backgroundAlpha - 0.03f).coerceAtLeast(0.06f))
        )
    )
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(badgeBrush)
            .border(
                width = if (bordered) 1.dp else 0.75.dp,
                brush = Brush.linearGradient(
                    listOf(
                        tint.copy(alpha = if (bordered) 0.34f else 0.20f),
                        tint.copy(alpha = 0.06f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/** Pill status badge for stock status, user roles, margins, and counts. */
@Composable
internal fun SmartStatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    leadingDot: Boolean = false,
    bordered: Boolean = false
) {
    Surface(
        color = containerColor,
        shape = CircleShape,
        border = if (bordered) BorderStroke(1.dp, contentColor.copy(alpha = 0.24f)) else null,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(contentColor)
                )
            }
            Text(
                text = text,
                color = contentColor,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Gradient primary button for hero / high-impact actions. */
@Composable
internal fun SmartGradientButton(
    text: String,
    enabled: Boolean = true,
    brush: Brush = BrandButtonBrush,
    height: Dp = 54.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        contentPadding = PaddingValues(),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
            contentColor = Color.White,
            disabledContentColor = Color.White.copy(alpha = 0.72f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 1.dp
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (enabled) Modifier.background(brush, shape)
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}


/* ─── Bento Grids & Minimal Design Primitives ─────────────────────────────── */
internal object BentoDefaults {
    val ScreenPadding: Dp = 16.dp
    val GridGap: Dp = 12.dp
    val TileRadius: Dp = 18.dp
    val HeroRadius: Dp = 20.dp
    val BorderWidth: Dp = 1.dp
}

/** Flat, hairline-bordered Bento Grid tile with optional click action. */
@Composable
internal fun BentoTile(
    modifier: Modifier = Modifier,
    radius: Dp = BentoDefaults.TileRadius,
    containerColor: Color = LocalSmartStoreColors.current.elevatedSurface,
    borderColor: Color = LocalSmartStoreColors.current.cardBorder,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Card(
        shape = RoundedCornerShape(radius),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(BentoDefaults.BorderWidth, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.then(clickMod)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/* ================= نقطة البيع (Seamless POS + Camera Barcode) ================= */
