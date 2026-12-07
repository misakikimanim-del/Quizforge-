package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ForgeTheme

/**
 * Shared metallic gold trophy artwork used identically across Home ("All Caught Up")
 * and finished decks/folders (0% due) so the visual reward language is cohesive.
 */
@Composable
fun ForgeGoldTrophyEmblem(
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val isDark = ForgeTheme.palette.isDark
    val semanticsMod = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(
        modifier = semanticsMod.size(size)
    ) {
        val w = this.size.width
        val h = this.size.height
        val sx = w / 24f
        val sy = h / 24f

        val goldHighlight = Color(0xFFFFF3B0)
        val goldBright = Color(0xFFF6C23E)
        val goldMid = Color(0xFFD99310)
        val goldShadow = Color(0xFFA05F04)
        val goldOutline = if (isDark) Color(0xFFFFE082).copy(alpha = 0.72f) else Color(0xFF8C5103).copy(alpha = 0.45f)

        // Subtle warm radial aura behind the chalice
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    goldBright.copy(alpha = if (isDark) 0.30f else 0.24f),
                    Color.Transparent
                ),
                center = Offset(12f * sx, 10.5f * sy),
                radius = 11.5f * minOf(sx, sy)
            ),
            center = Offset(12f * sx, 10.5f * sy),
            radius = 11.5f * minOf(sx, sy)
        )

        // Left & right handles
        val handleStroke = Stroke(
            width = 1.65f * minOf(sx, sy),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val leftHandle = Path().apply {
            moveTo(6.4f * sx, 5.6f * sy)
            cubicTo(3.1f * sx, 5.6f * sy, 2.7f * sx, 10.5f * sy, 6.9f * sx, 11.8f * sy)
        }
        val rightHandle = Path().apply {
            moveTo(17.6f * sx, 5.6f * sy)
            cubicTo(20.9f * sx, 5.6f * sy, 21.3f * sx, 10.5f * sy, 17.1f * sx, 11.8f * sy)
        }
        val handleBrush = Brush.verticalGradient(
            colors = listOf(goldHighlight, goldMid, goldShadow),
            startY = 5f * sy,
            endY = 12.5f * sy
        )
        drawPath(path = leftHandle, brush = handleBrush, style = handleStroke)
        drawPath(path = rightHandle, brush = handleBrush, style = handleStroke)

        // Trophy chalice body
        val cupPath = Path().apply {
            moveTo(6.2f * sx, 4.0f * sy)
            lineTo(17.8f * sx, 4.0f * sy)
            lineTo(17.4f * sx, 9.6f * sy)
            cubicTo(17.1f * sx, 13.4f * sy, 14.7f * sx, 15.6f * sy, 12.0f * sx, 15.8f * sy)
            cubicTo(9.3f * sx, 15.6f * sy, 6.9f * sx, 13.4f * sy, 6.6f * sx, 9.6f * sy)
            close()
        }
        drawPath(
            path = cupPath,
            brush = Brush.linearGradient(
                colors = listOf(goldHighlight, goldBright, goldMid, goldShadow),
                start = Offset(6f * sx, 3.8f * sy),
                end = Offset(18.5f * sx, 15.8f * sy)
            )
        )
        drawPath(
            path = cupPath,
            color = goldOutline,
            style = Stroke(width = 0.7f * minOf(sx, sy), join = StrokeJoin.Round)
        )

        // Top chalice rim band
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(goldBright, goldHighlight, goldMid),
                startX = 5.4f * sx,
                endX = 18.6f * sx
            ),
            topLeft = Offset(5.5f * sx, 3.2f * sy),
            size = Size(13.0f * sx, 1.85f * sy),
            cornerRadius = CornerRadius(0.95f * sx, 0.95f * sy)
        )

        // Left specular sheen on the chalice
        val sheenPath = Path().apply {
            moveTo(8.1f * sx, 5.7f * sy)
            lineTo(9.5f * sx, 5.7f * sy)
            lineTo(9.4f * sx, 9.6f * sy)
            cubicTo(9.4f * sx, 11.4f * sy, 10.1f * sx, 12.8f * sy, 10.8f * sx, 13.6f * sy)
            cubicTo(9.0f * sx, 13.0f * sy, 8.1f * sx, 11.3f * sy, 8.1f * sx, 9.5f * sy)
            close()
        }
        drawPath(path = sheenPath, color = Color.White.copy(alpha = 0.42f))

        // Stem + collar
        val stemPath = Path().apply {
            moveTo(10.6f * sx, 15.4f * sy)
            lineTo(13.4f * sx, 15.4f * sy)
            lineTo(13.8f * sx, 18.5f * sy)
            lineTo(10.2f * sx, 18.5f * sy)
            close()
        }
        drawPath(
            path = stemPath,
            brush = Brush.horizontalGradient(
                colors = listOf(goldMid, goldHighlight, goldShadow),
                startX = 10f * sx,
                endX = 14f * sx
            )
        )

        // Upper pedestal plinth
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(goldMid, goldBright, goldShadow),
                startX = 8f * sx,
                endX = 16f * sx
            ),
            topLeft = Offset(8.1f * sx, 18.2f * sy),
            size = Size(7.8f * sx, 1.55f * sy),
            cornerRadius = CornerRadius(0.75f * sx, 0.75f * sy)
        )

        // Lower pedestal base
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(goldShadow, goldMid, goldShadow),
                startX = 6.5f * sx,
                endX = 17.5f * sx
            ),
            topLeft = Offset(6.6f * sx, 19.6f * sy),
            size = Size(10.8f * sx, 2.0f * sy),
            cornerRadius = CornerRadius(0.95f * sx, 0.95f * sy)
        )

        // Crisp 4-point sparkle accent at top-right rim
        val starCx = 18.9f * sx
        val starCy = 3.5f * sy
        val starR = 1.85f * minOf(sx, sy)
        val starInner = starR * 0.34f
        val starPath = Path().apply {
            moveTo(starCx, starCy - starR)
            lineTo(starCx + starInner, starCy - starInner)
            lineTo(starCx + starR, starCy)
            lineTo(starCx + starInner, starCy + starInner)
            lineTo(starCx, starCy + starR)
            lineTo(starCx - starInner, starCy + starInner)
            lineTo(starCx - starR, starCy)
            lineTo(starCx - starInner, starCy - starInner)
            close()
        }
        drawPath(path = starPath, color = Color(0xFFFFFBE0))
    }
}

/**
 * Framed metallic gold trophy tile used on Home's "All Caught Up" card.
 */
@Composable
fun ForgeGoldTrophyShowcase(
    modifier: Modifier = Modifier,
    boxSize: Dp = 52.dp,
    trophySize: Dp = 34.dp
) {
    val isDark = ForgeTheme.palette.isDark
    val containerBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF3D2E10),
                Color(0xFF281E0A)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFF8DF),
                Color(0xFFFDE6A2)
            )
        )
    }
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFFDF73),
            Color(0xFFC8820A)
        )
    )

    Box(
        modifier = modifier
            .size(boxSize)
            .clip(RoundedCornerShape(16.dp))
            .background(containerBrush)
            .border(
                width = 1.5.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(16.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        ForgeGoldTrophyEmblem(
            size = trophySize,
            contentDescription = "All caught up gold trophy"
        )
    }
}

/**
 * Compact metallic gold trophy pill shown on decks with 0% due cards instead of "0% due".
 */
@Composable
fun ForgeGoldTrophyBadge(
    modifier: Modifier = Modifier,
    label: String = "Caught up"
) {
    val isDark = ForgeTheme.palette.isDark
    val containerColor = if (isDark) Color(0xFF33250B) else Color(0xFFFFF5D6)
    val borderColor = if (isDark) Color(0xFFE0A82E).copy(alpha = 0.58f) else Color(0xFFD49212).copy(alpha = 0.52f)
    val labelColor = if (isDark) Color(0xFFFFD86E) else Color(0xFF7A4B00)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(0.9.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            ForgeGoldTrophyEmblem(size = 13.dp)
            if (label.isNotEmpty()) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = labelColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
