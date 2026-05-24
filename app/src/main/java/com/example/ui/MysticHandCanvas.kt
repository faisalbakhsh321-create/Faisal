package com.example.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.AmethystPrimary
import com.example.ui.theme.AstralSecondary
import com.example.ui.theme.ZenithTertiary

@Composable
fun MysticHandCanvas(
    modifier: Modifier = Modifier,
    isScanning: Boolean = false,
    scanProgress: Float = 0f,
    handType: String? = "water"
) {
    // Continuous rotation for internal orbit rings
    val transition = rememberInfiniteTransition(label = "orbit")
    val orbitRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2
        val cy = h / 2

        // Draw deep mystical background circles & orbit rings
        drawCircle(
            color = AmethystPrimary.copy(alpha = 0.04f),
            radius = cx * 0.95f,
            center = Offset(cx, cy)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AmethystPrimary.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(cx, cy),
                radius = cx * 0.8f
            ),
            radius = cx * 0.8f,
            center = Offset(cx, cy)
        )

        // Astrological orbit guideline
        drawCircle(
            color = ZenithTertiary.copy(alpha = 0.15f),
            radius = cx * 0.72f,
            center = Offset(cx, cy),
            style = Stroke(
                width = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), orbitRotation)
            )
        )

        // --- Custom Draw Stylized Hand Silhouette ---
        val handPath = Path().apply {
            // Wrist base
            moveTo(cx - w * 0.12f, cy + h * 0.40f)
            // Left wrist curve
            quadraticTo(cx - w * 0.18f, cy + h * 0.35f, cx - w * 0.22f, cy + h * 0.22f)
            // Thumb base & Thumb tip
            quadraticTo(cx - w * 0.38f, cy + h * 0.16f, cx - w * 0.36f, cy + h * 0.06f)
            // Thumb inner crook
            quadraticTo(cx - w * 0.26f, cy + h * 0.04f, cx - w * 0.20f, cy + h * 0.10f)
            
            // Index Finger
            lineTo(cx - w * 0.19f, cy - h * 0.22f) // ascent
            quadraticTo(cx - w * 0.14f, cy - h * 0.25f, cx - w * 0.09f, cy - h * 0.22f) // peak
            lineTo(cx - w * 0.06f, cy + h * 0.03f) // inside crease
            
            // Middle Finger
            lineTo(cx - w * 0.05f, cy - h * 0.28f)
            quadraticTo(cx, cy - h * 0.31f, cx + w * 0.05f, cy - h * 0.28f)
            lineTo(cx + w * 0.06f, cy + h * 0.03f)
            
            // Ring Finger
            lineTo(cx + w * 0.07f, cy - h * 0.24f)
            quadraticTo(cx + w * 0.12f, cy - h * 0.27f, cx + w * 0.17f, cy - h * 0.24f)
            lineTo(cx + w * 0.16f, cy + h * 0.05f)
            
            // Pinky Finger
            lineTo(cx + w * 0.19f, cy - h * 0.14f)
            quadraticTo(cx + w * 0.23f, cy - h * 0.16f, cx + w * 0.27f, cy - h * 0.13f)
            lineTo(cx + w * 0.25f, cy + h * 0.15f)
            
            // Outer Palm Side
            quadraticTo(cx + w * 0.28f, cy + h * 0.28f, cx + w * 0.18f, cy + h * 0.37f)
            lineTo(cx + w * 0.12f, cy + h * 0.40f) // right wrist attachment
            close()
        }

        // Draw physical hand border
        drawPath(
            path = handPath,
            color = ZenithTertiary.copy(alpha = 0.28f),
            style = Stroke(width = 3f)
        )

        // Draw translucent hand interior fill
        drawPath(
            path = handPath,
            brush = Brush.verticalGradient(
                colors = listOf(AmethystPrimary.copy(alpha = 0.03f), AmethystPrimary.copy(alpha = 0.12f)),
                startY = cy - h * 0.2f,
                endY = cy + h * 0.4f
            )
        )

        // --- Major Astrological Palm Lines (Hearts, Heads, Lifes) ---

        // 1. LIFE LINE (Dynamic semi-circle from crook around thumb thumb)
        val lifeLinePath = Path().apply {
            moveTo(cx - w * 0.18f, cy + h * 0.08f)
            cubicTo(
                cx - w * 0.16f, cy + h * 0.18f,
                cx - w * 0.22f, cy + h * 0.30f,
                cx - w * 0.03f, cy + h * 0.35f
            )
        }
        drawGlowingLine(lifeLinePath, AstralSecondary)

        // 2. HEAD LINE (Pragmatic intellect - diagonal sweep)
        val headLinePath = Path().apply {
            moveTo(cx - w * 0.18f, cy + h * 0.08f)
            val slopeY = if (handType == "water" || handType == "creative_water") cy + h * 0.26f else cy + h * 0.14f
            val endX = if (handType == "air" || handType == "thinker_air") cx + w * 0.22f else cx + w * 0.12f
            quadraticTo(
                cx, cy + h * 0.12f,
                endX, slopeY
            )
        }
        drawGlowingLine(headLinePath, AmethystPrimary)

        // 3. HEART LINE (Empathy, connecting Pinky across to Index)
        val heartLinePath = Path().apply {
            moveTo(cx + w * 0.23f, cy + h * 0.12f)
            val indexCurveY = if (handType == "fire" || handType == "pioneer_fire") cy + h * 0.02f else cy - h * 0.02f
            cubicTo(
                cx + w * 0.10f, cy + h * 0.08f,
                cx - w * 0.05f, cy + h * 0.07f,
                cx - w * 0.14f, indexCurveY
            )
        }
        drawGlowingLine(heartLinePath, Color(0xFFFF7BB0)) // Luminous pink/red

        // 4. DESTINY LINE (Climbing vertical if present)
        if (handType != "earth" && handType != "healer_earth") {
            val destinyLinePath = Path().apply {
                moveTo(cx, cy + h * 0.36f)
                lineTo(cx - w * 0.02f, cy + h * 0.05f)
            }
            drawGlowingLine(destinyLinePath, ZenithTertiary)
        }

        // --- Major Mount Nodes ---
        // Mount of Jupiter (Index base)
        drawMountNode(Offset(cx - w * 0.13f, cy - h * 0.03f), "♃", ZenithTertiary)
        // Mount of Saturn (Middle base)
        drawMountNode(Offset(cx - w * 0.01f, cy - h * 0.05f), "♄", ZenithTertiary)
        // Mount of Apollo (Ring base)
        drawMountNode(Offset(cx + w * 0.11f, cy - h * 0.03f), "☉", ZenithTertiary)
        // Mount of Mercury (Pinkie base)
        drawMountNode(Offset(cx + w * 0.21f, cy + h * 0.02f), "☿", ZenithTertiary)

        // --- Scanning Anim Indicator Line ---
        if (isScanning) {
            val scanY = (cy - h * 0.32f) + (h * 0.72f * scanProgress)
            
            // Glowing scan gradient bar
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        AstralSecondary.copy(alpha = 0.55f),
                        Color.Transparent
                    )
                ),
                topLeft = Offset(cx - w * 0.35f, scanY - 14f),
                size = androidx.compose.ui.geometry.Size(w * 0.7f, 28f)
            )

            // Bright golden scanning center line
            drawLine(
                color = AstralSecondary,
                start = Offset(cx - w * 0.33f, scanY),
                end = Offset(cx + w * 0.33f, scanY),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )

            // Outer laser scan nodes
            drawCircle(
                color = AstralSecondary,
                radius = 6f,
                center = Offset(cx - w * 0.33f, scanY)
            )
            drawCircle(
                color = AstralSecondary,
                radius = 6f,
                center = Offset(cx + w * 0.33f, scanY)
            )
        }
    }
}
// Extension to draw beautiful glowing lines with semi-transparent halos
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGlowingLine(path: Path, color: Color) {
    // 1. Glow Halo
    drawPath(
        path = path,
        color = color.copy(alpha = 0.13f),
        style = Stroke(width = 12.dpToPx(), cap = StrokeCap.Round)
    )
    drawPath(
        path = path,
        color = color.copy(alpha = 0.3f),
        style = Stroke(width = 6.dpToPx(), cap = StrokeCap.Round)
    )
    // 2. Solid Center Line
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 2.5f.dpToPx(), cap = StrokeCap.Round)
    )
}

// Draw a astrological symbol node on mounts
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMountNode(
    center: Offset,
    symbol: String,
    color: Color
) {
    drawCircle(
        color = color.copy(alpha = 0.08f),
        radius = 20f,
        center = center
    )
    drawCircle(
        color = color.copy(alpha = 0.3f),
        radius = 10f,
        center = center,
        style = Stroke(width = 1.5f)
    )
    // Small core point
    drawCircle(
        color = color,
        radius = 2.5f,
        center = center
    )
}

// Convert DP to PX inside drawScope
private fun androidx.compose.ui.graphics.drawscope.DrawScope.dpToPx(): Float {
    return 4f // approximate multiplier for clean layouts
}
private fun Float.dpToPx(): Float = this * 2.5f
private fun Int.dpToPx(): Float = this.toFloat() * 2.5f
