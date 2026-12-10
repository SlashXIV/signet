package com.gabrielifrim.signet.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Icônes au trait dessinées dans la même graisse (DESIGN.md § 3 bis : jamais
 * de glyphe Unicode ni d'emoji à la place d'une icône).
 */
enum class SignetIconKind {
    Back,
    Close,
    FolderOpen,
    PageTheme,
    Settings,
    RibbonOutline,
    RibbonFilled,
    ZoomReset,
    ChevronPrev,
    ChevronNext,
    Shield,
}

@Composable
fun SignetIcon(
    kind: SignetIconKind,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = (w * 0.085f).coerceAtLeast(1.8f)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun x(v: Float) = v / 24f * w
        fun y(v: Float) = v / 24f * h

        when (kind) {
            SignetIconKind.Back -> {
                val p = Path().apply {
                    moveTo(x(15f), y(6f))
                    lineTo(x(9f), y(12f))
                    lineTo(x(15f), y(18f))
                }
                drawPath(p, color = tint, style = stroke)
            }
            SignetIconKind.Close -> {
                drawLine(tint, Offset(x(6f), y(6f)), Offset(x(18f), y(18f)), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(x(18f), y(6f)), Offset(x(6f), y(18f)), strokeWidth, StrokeCap.Round)
            }
            SignetIconKind.FolderOpen -> {
                val p = Path().apply {
                    moveTo(x(3f), y(7f))
                    lineTo(x(10f), y(7f))
                    lineTo(x(12f), y(9f))
                    lineTo(x(21f), y(9f))
                    lineTo(x(21f), y(18f))
                    lineTo(x(3f), y(18f))
                    close()
                }
                drawPath(p, color = tint, style = stroke)
            }
            SignetIconKind.PageTheme -> {
                drawCircle(tint, radius = x(4f), center = Offset(x(12f), y(12f)), style = stroke)
                val rays = listOf(
                    Offset(12f, 3f) to Offset(12f, 5.2f),
                    Offset(12f, 18.8f) to Offset(12f, 21f),
                    Offset(3f, 12f) to Offset(5.2f, 12f),
                    Offset(18.8f, 12f) to Offset(21f, 12f),
                    Offset(5.6f, 5.6f) to Offset(7.2f, 7.2f),
                    Offset(16.8f, 16.8f) to Offset(18.4f, 18.4f),
                    Offset(18.4f, 5.6f) to Offset(16.8f, 7.2f),
                    Offset(7.2f, 16.8f) to Offset(5.6f, 18.4f),
                )
                rays.forEach { (a, b) ->
                    drawLine(tint, Offset(x(a.x), y(a.y)), Offset(x(b.x), y(b.y)), strokeWidth, StrokeCap.Round)
                }
            }
            SignetIconKind.Settings -> {
                drawLine(tint, Offset(x(4f), y(8f)), Offset(x(20f), y(8f)), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(x(4f), y(16f)), Offset(x(20f), y(16f)), strokeWidth, StrokeCap.Round)
                drawCircle(tint, radius = x(2.4f), center = Offset(x(9f), y(8f)))
                drawCircle(tint, radius = x(2.4f), center = Offset(x(15f), y(16f)))
            }
            SignetIconKind.RibbonOutline, SignetIconKind.RibbonFilled -> {
                val p = Path().apply {
                    moveTo(x(7f), y(4f))
                    lineTo(x(17f), y(4f))
                    lineTo(x(17f), y(20f))
                    lineTo(x(12f), y(16.2f))
                    lineTo(x(7f), y(20f))
                    close()
                }
                if (kind == SignetIconKind.RibbonFilled) {
                    drawPath(p, color = tint)
                } else {
                    drawPath(p, color = tint, style = stroke)
                }
            }
            SignetIconKind.ZoomReset -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(x(4f), y(4f)),
                    size = Size(x(16f), y(16f)),
                    cornerRadius = CornerRadius(x(2.5f), y(2.5f)),
                    style = stroke,
                )
                drawLine(tint, Offset(x(9f), y(12f)), Offset(x(15f), y(12f)), strokeWidth, StrokeCap.Round)
            }
            SignetIconKind.ChevronPrev -> {
                val p = Path().apply {
                    moveTo(x(15f), y(6f))
                    lineTo(x(9f), y(12f))
                    lineTo(x(15f), y(18f))
                }
                drawPath(p, color = tint, style = stroke)
            }
            SignetIconKind.ChevronNext -> {
                val p = Path().apply {
                    moveTo(x(9f), y(6f))
                    lineTo(x(15f), y(12f))
                    lineTo(x(9f), y(18f))
                }
                drawPath(p, color = tint, style = stroke)
            }
            SignetIconKind.Shield -> {
                val p = Path().apply {
                    moveTo(x(12f), y(3f))
                    lineTo(x(19f), y(6f))
                    lineTo(x(19f), y(12f))
                    cubicTo(x(19f), y(16.4f), x(16f), y(19.2f), x(12f), y(21f))
                    cubicTo(x(8f), y(19.2f), x(5f), y(16.4f), x(5f), y(12f))
                    lineTo(x(5f), y(6f))
                    close()
                }
                drawPath(p, color = tint, style = stroke)
            }
        }
    }
}
