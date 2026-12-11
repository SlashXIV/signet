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
    ChevronUp,
    ChevronDown,
    Shield,
    Search,
    Outline,
    PagesGrid,
    CropMargins,
    AxisLock,
    ReturnJump,
    StarOutline,
    StarFilled,
    Share,
    Print,
    Copy,
    Trash,
    Lock,
    ExternalLink,
    Plus,
    TextReflow,
    DoublePage,
    Tools,
    Scissors,
    ExportImage,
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
            SignetIconKind.Back, SignetIconKind.ChevronPrev -> {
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
            SignetIconKind.ChevronUp -> {
                val p = Path().apply {
                    moveTo(x(6f), y(15f))
                    lineTo(x(12f), y(9f))
                    lineTo(x(18f), y(15f))
                }
                drawPath(p, color = tint, style = stroke)
            }
            SignetIconKind.ChevronDown -> {
                val p = Path().apply {
                    moveTo(x(6f), y(9f))
                    lineTo(x(12f), y(15f))
                    lineTo(x(18f), y(9f))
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
            SignetIconKind.Search -> {
                drawCircle(tint, radius = x(6.5f), center = Offset(x(10.5f), y(10.5f)), style = stroke)
                drawLine(tint, Offset(x(15.5f), y(15.5f)), Offset(x(20f), y(20f)), strokeWidth, StrokeCap.Round)
            }
            SignetIconKind.Outline -> {
                drawLine(tint, Offset(x(5f), y(7f)), Offset(x(19f), y(7f)), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(x(5f), y(12f)), Offset(x(15f), y(12f)), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(x(5f), y(17f)), Offset(x(17f), y(17f)), strokeWidth, StrokeCap.Round)
            }
            SignetIconKind.PagesGrid -> {
                val r = CornerRadius(x(1.5f), y(1.5f))
                val sq = Size(x(6.5f), y(6.5f))
                drawRoundRect(tint, Offset(x(4f), y(4f)), sq, r, style = stroke)
                drawRoundRect(tint, Offset(x(13.5f), y(4f)), sq, r, style = stroke)
                drawRoundRect(tint, Offset(x(4f), y(13.5f)), sq, r, style = stroke)
                drawRoundRect(tint, Offset(x(13.5f), y(13.5f)), sq, r, style = stroke)
            }
            SignetIconKind.CropMargins -> {
                val p1 = Path().apply {
                    moveTo(x(7f), y(3f))
                    lineTo(x(7f), y(17f))
                    lineTo(x(21f), y(17f))
                }
                val p2 = Path().apply {
                    moveTo(x(3f), y(7f))
                    lineTo(x(17f), y(7f))
                    lineTo(x(17f), y(21f))
                }
                drawPath(p1, color = tint, style = stroke)
                drawPath(p2, color = tint, style = stroke)
            }
            SignetIconKind.AxisLock -> {
                drawLine(tint, Offset(x(4f), y(12f)), Offset(x(20f), y(12f)), strokeWidth, StrokeCap.Round)
                val left = Path().apply {
                    moveTo(x(7f), y(9f)); lineTo(x(4f), y(12f)); lineTo(x(7f), y(15f))
                }
                val right = Path().apply {
                    moveTo(x(17f), y(9f)); lineTo(x(20f), y(12f)); lineTo(x(17f), y(15f))
                }
                drawPath(left, color = tint, style = stroke)
                drawPath(right, color = tint, style = stroke)
            }
            SignetIconKind.ReturnJump -> {
                val arrow = Path().apply {
                    moveTo(x(9f), y(14f))
                    lineTo(x(5f), y(10f))
                    lineTo(x(9f), y(6f))
                }
                val arc = Path().apply {
                    moveTo(x(5f), y(10f))
                    lineTo(x(14f), y(10f))
                    cubicTo(x(18.5f), y(10f), x(18.5f), y(19f), x(14f), y(19f))
                    lineTo(x(11f), y(19f))
                }
                drawPath(arrow, color = tint, style = stroke)
                drawPath(arc, color = tint, style = stroke)
            }
            SignetIconKind.StarOutline, SignetIconKind.StarFilled -> {
                val p = Path().apply {
                    moveTo(x(12f), y(3.5f))
                    lineTo(x(14.7f), y(9f))
                    lineTo(x(20.6f), y(9.8f))
                    lineTo(x(16.3f), y(14f))
                    lineTo(x(17.3f), y(20f))
                    lineTo(x(12f), y(17.1f))
                    lineTo(x(6.7f), y(20f))
                    lineTo(x(7.7f), y(14f))
                    lineTo(x(3.4f), y(9.8f))
                    lineTo(x(9.3f), y(9f))
                    close()
                }
                if (kind == SignetIconKind.StarFilled) {
                    drawPath(p, color = tint)
                } else {
                    drawPath(p, color = tint, style = stroke)
                }
            }
            SignetIconKind.Share -> {
                drawCircle(tint, radius = x(2.3f), center = Offset(x(17.5f), y(6f)), style = stroke)
                drawCircle(tint, radius = x(2.3f), center = Offset(x(6.5f), y(12f)), style = stroke)
                drawCircle(tint, radius = x(2.3f), center = Offset(x(17.5f), y(18f)), style = stroke)
                drawLine(tint, Offset(x(8.6f), y(10.8f)), Offset(x(15.4f), y(7.2f)), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(x(8.6f), y(13.2f)), Offset(x(15.4f), y(16.8f)), strokeWidth, StrokeCap.Round)
            }
            SignetIconKind.Print -> {
                drawRoundRect(tint, Offset(x(6f), y(4f)), Size(x(12f), y(5f)), CornerRadius(x(1f), y(1f)), style = stroke)
                drawRoundRect(tint, Offset(x(4f), y(9f)), Size(x(16f), y(8f)), CornerRadius(x(2f), y(2f)), style = stroke)
                drawRoundRect(tint, Offset(x(7f), y(14f)), Size(x(10f), y(6f)), CornerRadius(x(1f), y(1f)), style = stroke)
            }
            SignetIconKind.Copy -> {
                drawRoundRect(tint, Offset(x(9f), y(9f)), Size(x(11f), y(11f)), CornerRadius(x(2f), y(2f)), style = stroke)
                val back = Path().apply {
                    moveTo(x(5f), y(15f))
                    lineTo(x(5f), y(5f))
                    lineTo(x(15f), y(5f))
                }
                drawPath(back, color = tint, style = stroke)
            }
            SignetIconKind.Trash -> {
                drawLine(tint, Offset(x(4f), y(7f)), Offset(x(20f), y(7f)), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(x(9f), y(4f)), Offset(x(15f), y(4f)), strokeWidth, StrokeCap.Round)
                val body = Path().apply {
                    moveTo(x(6.5f), y(7f))
                    lineTo(x(7.5f), y(20f))
                    lineTo(x(16.5f), y(20f))
                    lineTo(x(17.5f), y(7f))
                }
                drawPath(body, color = tint, style = stroke)
            }
            SignetIconKind.Lock -> {
                drawRoundRect(tint, Offset(x(5f), y(11f)), Size(x(14f), y(9f)), CornerRadius(x(2f), y(2f)), style = stroke)
                val shackle = Path().apply {
                    moveTo(x(8f), y(11f))
                    lineTo(x(8f), y(8f))
                    cubicTo(x(8f), y(4.5f), x(16f), y(4.5f), x(16f), y(8f))
                    lineTo(x(16f), y(11f))
                }
                drawPath(shackle, color = tint, style = stroke)
            }
            SignetIconKind.ExternalLink -> {
                val box = Path().apply {
                    moveTo(x(14f), y(5f))
                    lineTo(x(19f), y(5f))
                    lineTo(x(19f), y(10f))
                }
                drawPath(box, color = tint, style = stroke)
                drawLine(tint, Offset(x(10f), y(14f)), Offset(x(19f), y(5f)), strokeWidth, StrokeCap.Round)
                val frame = Path().apply {
                    moveTo(x(17f), y(13f))
                    lineTo(x(17f), y(19f))
                    lineTo(x(5f), y(19f))
                    lineTo(x(5f), y(7f))
                    lineTo(x(11f), y(7f))
                }
                drawPath(frame, color = tint, style = stroke)
            }
            SignetIconKind.Plus -> {
                drawLine(tint, Offset(x(12f), y(5f)), Offset(x(12f), y(19f)), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(x(5f), y(12f)), Offset(x(19f), y(12f)), strokeWidth, StrokeCap.Round)
            }
            SignetIconKind.TextReflow -> {
                drawLine(tint, Offset(x(4f), y(6f)), Offset(x(20f), y(6f)), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(x(4f), y(11f)), Offset(x(17f), y(11f)), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(x(4f), y(16f)), Offset(x(20f), y(16f)), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(x(4f), y(20.5f)), Offset(x(13f), y(20.5f)), strokeWidth, StrokeCap.Round)
            }
            SignetIconKind.DoublePage -> {
                drawRoundRect(tint, Offset(x(3f), y(5f)), Size(x(8f), y(14f)), CornerRadius(x(1.5f), y(1.5f)), style = stroke)
                drawRoundRect(tint, Offset(x(13f), y(5f)), Size(x(8f), y(14f)), CornerRadius(x(1.5f), y(1.5f)), style = stroke)
            }
            SignetIconKind.Tools -> {
                val p = Path().apply {
                    moveTo(x(14.5f), y(4.5f))
                    lineTo(x(19.5f), y(9.5f))
                    lineTo(x(9.5f), y(19.5f))
                    lineTo(x(4.5f), y(19.5f))
                    lineTo(x(4.5f), y(14.5f))
                    close()
                }
                drawPath(p, color = tint, style = stroke)
                drawLine(tint, Offset(x(12f), y(7f)), Offset(x(17f), y(12f)), strokeWidth, StrokeCap.Round)
            }
            SignetIconKind.Scissors -> {
                drawCircle(tint, radius = x(2.6f), center = Offset(x(6.5f), y(7.5f)), style = stroke)
                drawCircle(tint, radius = x(2.6f), center = Offset(x(6.5f), y(16.5f)), style = stroke)
                drawLine(tint, Offset(x(8.8f), y(8.8f)), Offset(x(19.5f), y(16.5f)), strokeWidth, StrokeCap.Round)
                drawLine(tint, Offset(x(8.8f), y(15.2f)), Offset(x(19.5f), y(7.5f)), strokeWidth, StrokeCap.Round)
            }
            SignetIconKind.ExportImage -> {
                drawRoundRect(tint, Offset(x(3.5f), y(4.5f)), Size(x(17f), y(15f)), CornerRadius(x(2f), y(2f)), style = stroke)
                drawCircle(tint, radius = x(1.6f), center = Offset(x(8.5f), y(9.5f)))
                val m = Path().apply {
                    moveTo(x(5.5f), y(17.5f))
                    lineTo(x(10.5f), y(12.5f))
                    lineTo(x(13.5f), y(15.5f))
                    lineTo(x(16.5f), y(11.5f))
                    lineTo(x(19f), y(17.5f))
                }
                drawPath(m, color = tint, style = stroke)
            }
        }
    }
}
