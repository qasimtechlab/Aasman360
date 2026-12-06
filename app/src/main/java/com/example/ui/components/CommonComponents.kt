package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun AasmanLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension * 0.31f

        // Earth core gradient
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.35f), tertiary.copy(alpha = 0.15f), Color.Transparent),
                center = center,
                radius = radius * 1.6f
            ),
            radius = radius * 1.45f,
            center = center
        )
        drawCircle(
            color = primary,
            radius = radius,
            center = center,
            style = Stroke(width = this.size.minDimension * 0.06f)
        )
        // Latitude / longitude arcs
        drawOval(
            color = secondary.copy(alpha = 0.6f),
            topLeft = Offset(center.x - radius * 0.45f, center.y - radius),
            size = androidx.compose.ui.geometry.Size(radius * 0.9f, radius * 2f),
            style = Stroke(width = this.size.minDimension * 0.03f)
        )
        drawLine(
            color = secondary.copy(alpha = 0.6f),
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = this.size.minDimension * 0.03f
        )

        // Tilted orbital rings
        rotate(degrees = -28f, pivot = center) {
            drawOval(
                color = primary,
                topLeft = Offset(center.x - radius * 1.55f, center.y - radius * 0.48f),
                size = androidx.compose.ui.geometry.Size(radius * 3.1f, radius * 0.96f),
                style = Stroke(width = this.size.minDimension * 0.045f, cap = StrokeCap.Round)
            )
            // Satellite node
            drawCircle(
                color = secondary,
                radius = this.size.minDimension * 0.065f,
                center = Offset(center.x + radius * 1.45f, center.y - radius * 0.14f)
            )
        }
        rotate(degrees = 26f, pivot = center) {
            drawOval(
                color = tertiary.copy(alpha = 0.85f),
                topLeft = Offset(center.x - radius * 1.48f, center.y - radius * 0.42f),
                size = androidx.compose.ui.geometry.Size(radius * 2.96f, radius * 0.84f),
                style = Stroke(width = this.size.minDimension * 0.035f)
            )
        }
    }
}

@Composable
fun OrbitalLoadingIndicator(
    label: String = "Acquiring telemetry...",
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "orbit_loader")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(56.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = primary.copy(alpha = 0.25f), radius = 14.dp.toPx(), center = c)
            drawCircle(color = primary, radius = 24.dp.toPx(), center = c, style = Stroke(width = 2.dp.toPx()))
            rotate(angle, pivot = c) {
                drawCircle(
                    color = secondary,
                    radius = 4.dp.toPx(),
                    center = Offset(c.x + 24.dp.toPx(), c.y)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun GlassControlPanel(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun DataFreshnessBadge(
    source: String,
    updatedLabel: String,
    isFromCache: Boolean,
    isOffline: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tint = when {
        isOffline -> MaterialTheme.colorScheme.error
        isFromCache -> Color(0xFFFFB74D)
        else -> MaterialTheme.colorScheme.secondary
    }
    val icon = when {
        isOffline -> Icons.Rounded.CloudOff
        isFromCache -> Icons.Rounded.Cached
        else -> Icons.Rounded.CloudDone
    }
    val statusText = when {
        isOffline -> "OFFLINE CACHE"
        isFromCache -> "CACHED"
        else -> "LIVE SYNC"
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.12f))
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = statusText,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "$statusText • $source • $updatedLabel",
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TelemetryStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(1.dp, accent.copy(alpha = 0.16f), MaterialTheme.shapes.small)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun NoticeBanner(
    text: String,
    isWarning: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = if (isWarning) Color(0xFFFFB74D) else MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.35f), MaterialTheme.shapes.small)
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = "Notice",
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
