package com.lukman.katakati.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.lukman.katakati.game.model.Suit
import com.lukman.katakati.ui.theme.TableColors
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class ConfettiPiece(
    val x: Float,
    val phase: Float,
    val speed: Float,
    val wobble: Float,
    val spin: Float,
    val size: Float,
    val color: Color,
    val suit: Suit?,
)

/** Falling confetti and tiny card suits for the winner celebration. */
@Composable
fun Confetti(modifier: Modifier = Modifier, count: Int = 90) {
    val pieces = remember {
        val random = Random(2026)
        val colors = listOf(
            TableColors.Gold, TableColors.GoldLight, TableColors.CardRed, Color.White,
            Color(0xFF64B5F6), Color(0xFF81C784), Color(0xFFBA68C8),
        )
        List(count) {
            ConfettiPiece(
                x = random.nextFloat(),
                phase = random.nextFloat(),
                speed = 0.6f + random.nextFloat() * 0.8f,
                wobble = 1f + random.nextFloat() * 2f,
                spin = (random.nextFloat() - 0.5f) * 4f,
                size = 6f + random.nextFloat() * 10f,
                color = colors[random.nextInt(colors.size)],
                suit = if (random.nextInt(6) == 0) Suit.entries[random.nextInt(4)] else null,
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "confetti")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5000, easing = LinearEasing), RepeatMode.Restart),
        label = "confettiTime",
    )
    Canvas(modifier) {
        for (p in pieces) {
            val progress = ((time * p.speed) + p.phase) % 1f
            val y = progress * (size.height + 60f) - 30f
            val x = p.x * size.width + sin(progress * 2f * PI.toFloat() * p.wobble) * 24f
            val angle = progress * 360f * p.spin
            val center = Offset(x, y)
            rotate(angle, center) {
                if (p.suit != null) {
                    val s = p.size * 2.2f
                    drawSuit(p.suit, if (p.suit.isRed) TableColors.CardRed else Color.White, Offset(x - s / 2f, y - s / 2f), s)
                } else {
                    drawRect(p.color, topLeft = Offset(x - p.size / 2f, y - p.size / 4f), size = Size(p.size, p.size / 2f))
                }
            }
        }
    }
}
