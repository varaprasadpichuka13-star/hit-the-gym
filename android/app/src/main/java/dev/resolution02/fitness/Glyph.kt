package dev.resolution02.fitness

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

enum class Symbol { Back, Menu, Search, Notifications, Today, Food, Category, Timer, Dismiss, Next }

@Composable
fun Glyph(symbol: Symbol, ink: Color = colors.primary, labelled: Boolean = true) {
    Canvas(Modifier.size(24.dp).semantics { if (labelled) contentDescription = symbol.name }) {
        val u = size.width / 24
        val stroke = Stroke(1.75f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x: Int, y: Int, a: Int, b: Int) =
            drawLine(ink, Offset(x*u, y*u), Offset(a*u, b*u), stroke.width, StrokeCap.Round)
        fun box(x: Int, y: Int, w: Int, h: Int, r: Int) =
            drawRoundRect(ink, Offset(x*u, y*u), Size(w*u, h*u), CornerRadius(r*u), stroke)
        when (symbol) {
            Symbol.Dismiss -> {
                line(6,6,18,18)
                line(6,18,18,6)
            }
            Symbol.Next -> {
                line(9,6,15,12)
                line(15,12,9,18)
            }
            Symbol.Back -> {
                line(4,12,20,12)
                line(4,12,11,5)
                line(4,12,11,19)
            }
            Symbol.Menu -> repeat(3) { line(3,6+6*it,21,6+6*it) }
            Symbol.Search -> {
                drawCircle(ink, 7.5f*u, Offset(10.5f*u,10.5f*u), style = stroke)
                line(16,16,21,21)
            }
            Symbol.Notifications -> {
                drawPath(Path().apply {
                    moveTo(4*u,17*u)
                    cubicTo(8*u,13*u,3*u,4*u,12*u,4*u)
                    cubicTo(21*u,4*u,16*u,13*u,20*u,17*u)
                    close()
                }, ink, style = stroke)
                line(12,2,12,4)
                drawArc(ink, 30f, 120f, false, Offset(10*u,17*u), Size(4*u,4*u), style = stroke)
            }
            Symbol.Food -> {
                line(5,4,5,10)
                line(8,4,8,20)
                line(11,4,11,10)
                line(5,10,11,10)
                line(18,4,18,20)
                line(15,11,18,11)
                line(15,8,15,11)
                line(15,8,18,4)
            }
            Symbol.Today -> {
                box(3,5,18,16,3)
                line(7,3,7,7)
                line(17,3,17,7)
                line(3,10,21,10)
                drawCircle(ink, 1.8f*u, Offset(12*u,15.5f*u))
            }
            Symbol.Category -> repeat(4) { box(3+11*(it%2),3+11*(it/2),7,7,2) }
            Symbol.Timer -> {
                drawCircle(ink, 8*u, Offset(12*u,14*u), style = stroke)
                line(10,2,14,2)
                line(18,8,20,6)
                line(12,14,15,11)
            }
        }
    }
}
