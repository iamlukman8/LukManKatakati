package com.lukman.katakati.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukman.katakati.audio.Sfx
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.Rank
import com.lukman.katakati.game.model.Suit
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.appContainer
import com.lukman.katakati.ui.components.FeltBackground
import com.lukman.katakati.ui.components.GameCard
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val s = LocalStrings.current
    val sound = appContainer().sound
    val finish by rememberUpdatedState(onFinished)
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.6f) }
    val fan = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        sound.play(Sfx.SHUFFLE, 0.7f)
        launch { alpha.animateTo(1f, tween(500)) }
        launch { scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
        fan.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        delay(900)
        finish()
    }

    FeltBackground {
        Column(
            Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    this.alpha = alpha.value
                    scaleX = scale.value
                    scaleY = scale.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CardFan(fan.value, 78.dp)
            Spacer(Modifier.height(24.dp))
            Text("LukMan", color = TableColors.Cream, fontSize = 22.sp, fontWeight = FontWeight.Medium, letterSpacing = 4.sp)
            Text("ফুটাফুটি তাশ", color = TableColors.GoldLight, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            Text(
                s.splashTagline,
                color = TableColors.Cream.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            s.copyright,
            color = TableColors.Cream.copy(alpha = 0.55f),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 16.dp),
        )
    }
}

/** Three fanned cards (A♠, K♥, Q♦) used as the logo. [spread] goes from 0 (stacked) to 1 (fanned). */
@Composable
fun CardFan(spread: Float, cardWidth: Dp) {
    val cards = listOf(Card(Rank.ACE, Suit.SPADES), Card(Rank.KING, Suit.HEARTS), Card(Rank.QUEEN, Suit.DIAMONDS))
    Box(Modifier.size(cardWidth * 2.8f, cardWidth * 1.75f), contentAlignment = Alignment.Center) {
        cards.forEachIndexed { i, card ->
            GameCard(
                card = card,
                width = cardWidth,
                modifier = Modifier.graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    rotationZ = (i - 1) * 18f * spread
                    translationX = (i - 1) * cardWidth.toPx() * 0.45f * spread
                },
                elevation = 6.dp,
            )
        }
    }
}
