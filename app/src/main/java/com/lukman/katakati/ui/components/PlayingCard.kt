package com.lukman.katakati.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.Rank
import com.lukman.katakati.game.model.Suit
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.delay
import kotlin.math.min

/** Height / width of a playing card (standard poker card 2.5" × 3.5"). */
const val CARD_ASPECT = 1.4f

fun suitColor(suit: Suit): Color = if (suit.isRed) TableColors.CardRed else TableColors.CardBlack

// ---------------------------------------------------------------------------------------------
// Suit shapes, drawn as vector paths so they look the same on every phone.
// ---------------------------------------------------------------------------------------------

fun DrawScope.drawSuit(suit: Suit, color: Color, topLeft: Offset, size: Float) {
    fun x(v: Float) = topLeft.x + v * size
    fun y(v: Float) = topLeft.y + v * size
    when (suit) {
        Suit.HEARTS -> {
            val p = Path().apply {
                moveTo(x(0.5f), y(0.95f))
                cubicTo(x(0.15f), y(0.68f), x(0f), y(0.5f), x(0f), y(0.3f))
                cubicTo(x(0f), y(0.12f), x(0.14f), y(0f), x(0.29f), y(0f))
                cubicTo(x(0.4f), y(0f), x(0.47f), y(0.06f), x(0.5f), y(0.15f))
                cubicTo(x(0.53f), y(0.06f), x(0.6f), y(0f), x(0.71f), y(0f))
                cubicTo(x(0.86f), y(0f), x(1f), y(0.12f), x(1f), y(0.3f))
                cubicTo(x(1f), y(0.5f), x(0.85f), y(0.68f), x(0.5f), y(0.95f))
                close()
            }
            drawPath(p, color)
        }
        Suit.DIAMONDS -> {
            val p = Path().apply {
                moveTo(x(0.5f), y(0f))
                lineTo(x(0.9f), y(0.5f))
                lineTo(x(0.5f), y(1f))
                lineTo(x(0.1f), y(0.5f))
                close()
            }
            drawPath(p, color)
        }
        Suit.SPADES -> {
            val p = Path().apply {
                moveTo(x(0.5f), y(0f))
                cubicTo(x(0.35f), y(0.2f), x(0f), y(0.38f), x(0f), y(0.6f))
                cubicTo(x(0f), y(0.76f), x(0.12f), y(0.86f), x(0.27f), y(0.86f))
                cubicTo(x(0.37f), y(0.86f), x(0.44f), y(0.81f), x(0.47f), y(0.75f))
                cubicTo(x(0.46f), y(0.86f), x(0.42f), y(0.94f), x(0.33f), y(1f))
                lineTo(x(0.67f), y(1f))
                cubicTo(x(0.58f), y(0.94f), x(0.54f), y(0.86f), x(0.53f), y(0.75f))
                cubicTo(x(0.56f), y(0.81f), x(0.63f), y(0.86f), x(0.73f), y(0.86f))
                cubicTo(x(0.88f), y(0.86f), x(1f), y(0.76f), x(1f), y(0.6f))
                cubicTo(x(1f), y(0.38f), x(0.65f), y(0.2f), x(0.5f), y(0f))
                close()
            }
            drawPath(p, color)
        }
        Suit.CLUBS -> {
            val r = 0.215f * size
            drawCircle(color, r, Offset(x(0.5f), y(0.25f)))
            drawCircle(color, r, Offset(x(0.25f), y(0.56f)))
            drawCircle(color, r, Offset(x(0.75f), y(0.56f)))
            drawCircle(color, 0.13f * size, Offset(x(0.5f), y(0.5f)))
            val stem = Path().apply {
                moveTo(x(0.47f), y(0.55f))
                cubicTo(x(0.46f), y(0.8f), x(0.42f), y(0.92f), x(0.32f), y(1f))
                lineTo(x(0.68f), y(1f))
                cubicTo(x(0.58f), y(0.92f), x(0.54f), y(0.8f), x(0.53f), y(0.55f))
                close()
            }
            drawPath(stem, color)
        }
    }
}

@Composable
fun SuitIcon(suit: Suit, modifier: Modifier = Modifier, color: Color = suitColor(suit)) {
    Canvas(modifier) {
        val s = min(size.width, size.height)
        drawSuit(suit, color, Offset((size.width - s) / 2f, (size.height - s) / 2f), s)
    }
}

// ---------------------------------------------------------------------------------------------
// Card face
// ---------------------------------------------------------------------------------------------

/** Pip positions for number cards, as fractions (x, y) of the inner pip area. */
private fun pipLayout(rank: Rank): List<Pair<Float, Float>> = when (rank) {
    Rank.TWO -> listOf(0.5f to 0f, 0.5f to 1f)
    Rank.THREE -> listOf(0.5f to 0f, 0.5f to 0.5f, 0.5f to 1f)
    Rank.FOUR -> listOf(0f to 0f, 1f to 0f, 0f to 1f, 1f to 1f)
    Rank.FIVE -> listOf(0f to 0f, 1f to 0f, 0.5f to 0.5f, 0f to 1f, 1f to 1f)
    Rank.SIX -> listOf(0f to 0f, 1f to 0f, 0f to 0.5f, 1f to 0.5f, 0f to 1f, 1f to 1f)
    Rank.SEVEN -> listOf(0f to 0f, 1f to 0f, 0.5f to 0.25f, 0f to 0.5f, 1f to 0.5f, 0f to 1f, 1f to 1f)
    Rank.EIGHT -> listOf(0f to 0f, 1f to 0f, 0.5f to 0.25f, 0f to 0.5f, 1f to 0.5f, 0.5f to 0.75f, 0f to 1f, 1f to 1f)
    Rank.NINE -> listOf(
        0f to 0f, 1f to 0f, 0f to 0.333f, 1f to 0.333f, 0.5f to 0.5f,
        0f to 0.667f, 1f to 0.667f, 0f to 1f, 1f to 1f,
    )
    Rank.TEN -> listOf(
        0f to 0f, 1f to 0f, 0.5f to 0.167f, 0f to 0.333f, 1f to 0.333f,
        0f to 0.667f, 1f to 0.667f, 0.5f to 0.833f, 0f to 1f, 1f to 1f,
    )
    else -> emptyList()
}

@Composable
fun CardFace(card: Card, modifier: Modifier = Modifier) {
    val color = suitColor(card.suit)
    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(8))
            .background(TableColors.CardWhite)
            .border(0.8.dp, TableColors.CardEdge, RoundedCornerShape(8)),
    ) {
        val w = maxWidth
        val density = LocalDensity.current
        val rankSize = with(density) { (w * if (card.rank == Rank.TEN) 0.21f else 0.24f).toSp() }
        val indexSuit = w * 0.15f

        // Center artwork
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = w * 0.2f, vertical = w * 0.2f),
        ) {
            when {
                card.rank == Rank.ACE -> AceArt(card, color)
                card.rank.isFace -> FaceArt(card, color, w)
                else -> Canvas(Modifier.fillMaxSize()) {
                    val pip = min(size.width * 0.42f, size.height * 0.22f)
                    val areaW = size.width - pip
                    val areaH = size.height - pip
                    for ((fx, fy) in pipLayout(card.rank)) {
                        val topLeft = Offset(fx * areaW, fy * areaH)
                        val center = Offset(topLeft.x + pip / 2f, topLeft.y + pip / 2f)
                        if (fy > 0.5f) {
                            rotate(180f, center) { drawSuit(card.suit, color, topLeft, pip) }
                        } else {
                            drawSuit(card.suit, color, topLeft, pip)
                        }
                    }
                }
            }
        }

        // Corner indices
        CornerIndex(card, color, rankSize, indexSuit, Modifier.align(Alignment.TopStart).padding(start = w * 0.04f, top = w * 0.03f))
        CornerIndex(
            card, color, rankSize, indexSuit,
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = w * 0.04f, bottom = w * 0.03f)
                .rotate(180f),
        )
    }
}

@Composable
private fun CornerIndex(card: Card, color: Color, rankSize: androidx.compose.ui.unit.TextUnit, suitSize: Dp, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = card.rank.label,
            color = color,
            fontSize = rankSize,
            lineHeight = rankSize,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            maxLines = 1,
            softWrap = false,
        )
        SuitIcon(card.suit, Modifier.size(suitSize), color)
    }
}

@Composable
private fun AceArt(card: Card, color: Color) {
    Canvas(Modifier.fillMaxSize()) {
        val big = min(size.width, size.height) * if (card.suit == Suit.SPADES) 0.95f else 0.7f
        val topLeft = Offset((size.width - big) / 2f, (size.height - big) / 2f)
        if (card.suit == Suit.SPADES) {
            // The ace of spades gets a decorative ring, as on most real decks.
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(TableColors.Gold.copy(alpha = 0.35f), big * 0.62f, c, style = Stroke(width = big * 0.04f))
        }
        drawSuit(card.suit, color, topLeft, big)
    }
}

/** Original court-card artwork: a framed panel with a crown, the letter and the suit. */
@Composable
private fun FaceArt(card: Card, color: Color, cardWidth: Dp) {
    val density = LocalDensity.current
    val letterSize = with(density) { (cardWidth * 0.36f).toSp() }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val corner = CornerRadius(size.width * 0.08f)
            drawRoundRect(
                color = if (card.isRed) Color(0xFFFFEBEE) else Color(0xFFECEFF1),
                cornerRadius = corner,
            )
            drawRoundRect(
                color = TableColors.Gold,
                cornerRadius = corner,
                style = Stroke(width = size.width * 0.05f),
            )
            // Crown
            val cw = size.width * 0.62f
            val ch = cw * 0.55f
            val left = (size.width - cw) / 2f
            val top = size.height * 0.07f
            val crown = Path().apply {
                moveTo(left, top + ch)
                lineTo(left, top + ch * 0.3f)
                lineTo(left + cw * 0.25f, top + ch * 0.62f)
                lineTo(left + cw * 0.5f, top)
                lineTo(left + cw * 0.75f, top + ch * 0.62f)
                lineTo(left + cw, top + ch * 0.3f)
                lineTo(left + cw, top + ch)
                close()
            }
            drawPath(crown, TableColors.Gold)
            drawCircle(color, cw * 0.06f, Offset(left + cw * 0.5f, top + ch * 0.72f))
            // Small suit at the bottom of the panel
            val s = size.width * 0.34f
            drawSuit(card.suit, color, Offset((size.width - s) / 2f, size.height - s - size.height * 0.06f), s)
        }
        Text(
            text = card.rank.label,
            color = color,
            fontSize = letterSize,
            lineHeight = letterSize,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Serif,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = cardWidth * 0.02f),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Card back
// ---------------------------------------------------------------------------------------------

@Composable
fun CardBack(modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .clip(RoundedCornerShape(8))
            .background(TableColors.BackRed),
    ) {
        val inset = size.width * 0.07f
        val inner = Size(size.width - inset * 2, size.height - inset * 2)
        val corner = CornerRadius(size.width * 0.05f)
        // Lattice pattern
        clipRect(inset, inset, size.width - inset, size.height - inset) {
            val step = size.width / 7f
            val stroke = Stroke(width = size.width * 0.018f)
            var start = -size.height
            while (start < size.width + size.height) {
                drawLine(TableColors.BackRedLight, Offset(start, 0f), Offset(start + size.height, size.height), stroke.width)
                drawLine(TableColors.BackRedLight, Offset(start + size.height, 0f), Offset(start, size.height), stroke.width)
                start += step
            }
        }
        drawRoundRect(
            color = TableColors.Cream.copy(alpha = 0.85f),
            topLeft = Offset(inset, inset),
            size = inner,
            cornerRadius = corner,
            style = Stroke(width = size.width * 0.025f),
        )
        // Center medallion
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.width * 0.22f
        drawCircle(TableColors.BackRed, r, c)
        drawCircle(TableColors.Gold, r, c, style = Stroke(width = size.width * 0.03f))
        val d = r * 0.62f
        val diamond = Path().apply {
            moveTo(c.x, c.y - d)
            lineTo(c.x + d * 0.7f, c.y)
            lineTo(c.x, c.y + d)
            lineTo(c.x - d * 0.7f, c.y)
            close()
        }
        drawPath(diamond, TableColors.Gold)
    }
}

// ---------------------------------------------------------------------------------------------
// Animated / sized cards
// ---------------------------------------------------------------------------------------------

/** A card that flips (3D) between its face and its back whenever [faceUp] changes. */
@Composable
fun FlipCard(
    card: Card,
    faceUp: Boolean,
    modifier: Modifier = Modifier,
    durationMs: Int = 380,
    delayMs: Int = 0,
) {
    val rotation by animateFloatAsState(
        targetValue = if (faceUp) 0f else 180f,
        animationSpec = tween(durationMillis = durationMs, delayMillis = delayMs, easing = FastOutSlowInEasing),
        label = "cardFlip",
    )
    val density = LocalDensity.current.density
    Box(
        modifier.graphicsLayer {
            rotationY = rotation
            cameraDistance = 14f * density
        },
    ) {
        if (rotation <= 90f) CardFace(card, Modifier.fillMaxSize()) else CardBack(Modifier.fillMaxSize())
    }
}

/**
 * A playing card of a given [width] with shadow and optional highlight / hint border.
 * Pass card = null to draw a face-down card.
 */
@Composable
fun GameCard(
    card: Card?,
    width: Dp,
    modifier: Modifier = Modifier,
    faceUp: Boolean = true,
    highlighted: Boolean = false,
    hint: Boolean = false,
    flipDelayMs: Int = 0,
    elevation: Dp = 3.dp,
    /** When true, a card that appears face-up starts face-down and flips over. */
    startFaceDown: Boolean = false,
) {
    // Delay the flip itself (not just the animation) so a whole hand can flip in a wave.
    var shownFaceUp by remember { mutableStateOf(faceUp && !startFaceDown) }
    LaunchedEffect(faceUp) {
        if (faceUp != shownFaceUp && flipDelayMs > 0) delay(flipDelayMs.toLong())
        shownFaceUp = faceUp
    }
    val shape = RoundedCornerShape(8)
    val border = when {
        highlighted -> Modifier.border(3.dp, TableColors.Gold, shape)
        hint -> Modifier.border(2.dp, TableColors.GoldLight.copy(alpha = 0.9f), shape)
        else -> Modifier
    }
    Box(
        modifier
            .size(width, width * CARD_ASPECT)
            .shadow(elevation, shape)
            .then(border),
    ) {
        if (card == null) {
            CardBack(Modifier.fillMaxSize())
        } else {
            FlipCard(card, shownFaceUp, Modifier.fillMaxSize())
        }
    }
}
