package com.lukman.katakati.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.lukman.katakati.AppContainer
import com.lukman.katakati.net.ClientSession
import com.lukman.katakati.net.HostSession
import com.lukman.katakati.net.OnlineSession
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lukman.katakati.game.engine.GameEngine
import com.lukman.katakati.game.engine.Scoring
import com.lukman.katakati.game.model.Card
import com.lukman.katakati.game.model.GamePhase
import com.lukman.katakati.game.model.GameState
import com.lukman.katakati.game.model.PlayerState
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.appContainer
import com.lukman.katakati.ui.appViewModel
import com.lukman.katakati.ui.components.CARD_ASPECT
import com.lukman.katakati.ui.components.ConfirmDialog
import com.lukman.katakati.ui.components.FeltBackground
import com.lukman.katakati.ui.components.GameCard
import com.lukman.katakati.ui.components.PlayerAvatar
import com.lukman.katakati.ui.components.StatPill
import com.lukman.katakati.ui.components.TableButton
import com.lukman.katakati.ui.result.RoundResultScreen
import com.lukman.katakati.ui.result.WinnerScreen
import com.lukman.katakati.ui.theme.TableColors
import kotlinx.coroutines.delay

/** Plain holder used to compare a value with the previous composition without causing recomposition. */
private class Previous<T>(var value: T)

@Composable
fun GameScreen(online: Boolean, onExitToMenu: () -> Unit, onNewGame: () -> Unit) {
    val container = appContainer()
    val controller: GameController? = if (!online) {
        appViewModel { GameViewModel(it.gameRepository, it.settings, it.sound, null, it::endOnlineSession) }
    } else {
        when (val session = remember { container.onlineSession }) {
            is HostSession -> appViewModel {
                GameViewModel(it.gameRepository, it.settings, it.sound, session, it::endOnlineSession, onlineResult(it, session))
            }
            is ClientSession -> appViewModel {
                OnlineClientViewModel(session, it.gameRepository, it.settings, it.sound, it::endOnlineSession, onlineResult(it, session))
            }
            null -> null
        }
    }
    if (controller == null) {
        MissingGame(onExitToMenu)
        return
    }
    GameScreenContent(controller, onExitToMenu, onNewGame)
}

/** Internet games also count on the player's online profile. */
private fun onlineResult(container: AppContainer, session: OnlineSession): (GameState, Int) -> Unit =
    if (session.onlineUid == null) { _, _ -> } else { game, seat -> container.online.recordGameResult(game, seat) }

@Composable
private fun GameScreenContent(controller: GameController, onExitToMenu: () -> Unit, onNewGame: () -> Unit) {
    val ui by controller.ui.collectAsStateWithLifecycle()
    val container = appContainer()
    val s = LocalStrings.current

    var showPause by remember { mutableStateOf(false) }
    var showScores by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var confirmRestart by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }

    // Card games are slow-paced: keep the screen awake while at the table.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val exit: () -> Unit = {
        controller.leave()
        onExitToMenu()
    }
    val newGame: () -> Unit = {
        controller.leave()
        onNewGame()
    }
    val online = ui.role != TableRole.LOCAL
    val inControl = ui.role != TableRole.CLIENT

    val game = ui.game
    BackHandler {
        if (game != null && game.phase == GamePhase.PLAYING) showPause = true else if (online) confirmLeave = true else exit()
    }

    if (ui.loading) {
        LoadingTable()
    } else if (ui.missingGame || game == null) {
        MissingGame(exit)
    } else if (game.phase == GamePhase.ROUND_OVER && ui.animation == null) {
        RoundResultScreen(
            game = game,
            canContinue = inControl,
            onNextRound = controller::startNextRound,
            onShowScores = { showScores = true },
            onExit = { if (online) confirmLeave = true else exit() },
        )
    } else if (game.phase == GamePhase.GAME_OVER && ui.animation == null) {
        WinnerScreen(
            game = game,
            canRematch = inControl,
            hostGone = ui.sessionEnded,
            onRematch = controller::restartGame,
            onNewGame = newGame,
            onMenu = exit,
            onShowScores = { showScores = true },
        )
    } else {
        GameTable(
            ui = ui,
            game = game,
            controller = controller,
            onMenu = { showPause = true },
            onScores = { showScores = true },
            onToggleSound = { container.settings.update { it.copy(soundEnabled = !it.soundEnabled) } },
        )
    }

    if (showPause && game != null) {
        PauseMenuDialog(
            showRestart = inControl,
            exitLabel = if (online) s.leaveGame else s.saveAndExit,
            onResume = { showPause = false },
            onScores = { showPause = false; showScores = true },
            onRules = { showPause = false; showRules = true },
            onRestart = { showPause = false; confirmRestart = true },
            onExit = {
                showPause = false
                if (online) confirmLeave = true else exit()
            },
        )
    }
    if (showScores && game != null) {
        ScoreSheetDialog(game = game, onDismiss = { showScores = false })
    }
    if (showRules) {
        RulesDialog(onDismiss = { showRules = false })
    }
    if (confirmRestart) {
        ConfirmDialog(
            title = s.restartGame,
            message = s.restartConfirm,
            confirmText = s.restart,
            onConfirm = { confirmRestart = false; controller.restartGame() },
            onDismiss = { confirmRestart = false },
        )
    }
    if (confirmLeave) {
        ConfirmDialog(
            title = s.leaveGameTitle,
            message = if (ui.role == TableRole.HOST) s.leaveHostMessage else s.leaveClientMessage,
            confirmText = s.leaveGame,
            onConfirm = { confirmLeave = false; exit() },
            onDismiss = { confirmLeave = false },
        )
    }
    if (ui.sessionEnded && game?.phase != GamePhase.GAME_OVER) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(s.connectionEndedTitle) },
            text = { Text(s.connectionEndedMessage) },
            confirmButton = { TextButton(onClick = exit) { Text(s.mainMenu, color = TableColors.GoldLight) } },
            containerColor = Color(0xFF123F27),
            titleContentColor = TableColors.GoldLight,
            textContentColor = TableColors.Cream,
        )
    }
}

@Composable
private fun LoadingTable() {
    FeltBackground {
        CircularProgressIndicator(color = TableColors.Gold, modifier = Modifier.align(Alignment.Center))
    }
}

@Composable
private fun MissingGame(onExit: () -> Unit) {
    val s = LocalStrings.current
    FeltBackground {
        Column(
            Modifier.align(Alignment.Center).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(s.noSavedGame, color = TableColors.Cream, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(20.dp))
            TableButton(s.mainMenu, onExit, primary = true)
        }
    }
}

// =============================================================================================
// The table
// =============================================================================================

@Composable
private fun GameTable(
    ui: GameUiState,
    game: GameState,
    controller: GameController,
    onMenu: () -> Unit,
    onScores: () -> Unit,
    onToggleSound: () -> Unit,
) {
    val view = buildTableView(ui) ?: return
    val registry = remember { PositionRegistry() }
    val flights = remember { mutableStateListOf<Flight>() }
    val flightKeys = remember { Previous(0L) }
    val timings = AnimTimings.of(ui.settings.fastAnimations)
    val viewer = ui.viewerIndex

    // ---- Move animations: start the flying cards for each stage ----
    val anim = ui.animation
    LaunchedEffect(anim?.id, anim?.stage) {
        if (anim != null) launchMoveFlights(anim, viewer, registry, flights, flightKeys, timings)
    }

    // ---- Dealing animation ----
    LaunchedEffect(ui.dealId) {
        if (ui.dealing) launchDealFlights(game, viewer, registry, flights, flightKeys, timings)
    }

    // Tapping the draw pile shows its known last card (the cut card) full size for 3 seconds.
    var cutPreviewId by remember { mutableIntStateOf(0) }
    var cutPreviewVisible by remember { mutableStateOf(false) }
    LaunchedEffect(cutPreviewId) {
        if (cutPreviewId > 0) {
            cutPreviewVisible = true
            delay(3_000)
            cutPreviewVisible = false
        }
    }

    // Detect "the whole hand just turned face-up" to flip the cards in a wave.
    val previousFaceUp = remember { Previous(view.handFaceUp) }
    val revealingHand = view.handFaceUp && !previousFaceUp.value
    previousFaceUp.value = view.handFaceUp

    FeltBackground {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TableTopBar(
                game = game,
                showUndo = ui.role == TableRole.LOCAL,
                canUndo = ui.canUndo,
                soundOn = ui.settings.soundEnabled,
                onMenu = onMenu,
                onUndo = controller::undo,
                onToggleSound = onToggleSound,
                onScores = onScores,
            )

            OpponentsRow(game, view, ui, registry)

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DrawPile(
                    count = view.drawPileCount,
                    cutCard = if (ui.showingCut) null else game.cutCardInPile,
                    registry = registry,
                    onCutCardClick = { cutPreviewId++ },
                )
                Spacer(Modifier.width(10.dp))
                TurnBanner(game, ui, Modifier.weight(1f))
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            ) {
                CenterArea(view, ui, registry, timings, Modifier.fillMaxSize())
                val cut = game.cutCard
                if (cut != null) {
                    CutCardReveal(
                        visible = ui.showingCut,
                        card = cut,
                        dealerName = game.players[game.dealer].name,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                CaptureToast(ui.captureEvent, Modifier.align(Alignment.TopCenter))
                NoticeToast(ui.notice, ui.noticeId, ui.noticeName, Modifier.align(Alignment.BottomCenter))
            }

            MyInfoBar(
                player = game.players[viewer],
                index = viewer,
                active = game.currentPlayer == viewer && game.phase == GamePhase.PLAYING,
                captured = view.capturedCounts[viewer],
                roundPoints = view.capturedPoints[viewer],
                quota = Scoring.roundQuota(game.playerCount),
                canPlay = view.inputEnabled && ui.selectedCardId != null,
                showPlayButton = !game.players[viewer].isComputer,
                onPlay = controller::playSelected,
                registry = registry,
            )

            HandArea(
                view = view,
                selectedId = ui.selectedCardId,
                dealing = ui.dealing,
                revealingHand = revealingHand,
                registry = registry,
                onCardClick = controller::onCardTapped,
            )
        }

        FlightLayer(flights, registry)

        val previewCard = game.cutCardInPile
        if (cutPreviewVisible && previewCard != null) {
            CutCardPreview(previewCard, onClose = { cutPreviewVisible = false })
        }

        if (ui.awaitingHandoff) {
            val next = game.players[game.currentPlayer]
            HandoffOverlay(
                nextName = next.name,
                nextIndex = game.currentPlayer,
                canUndo = ui.canUndo,
                onReady = controller::confirmHandoff,
                onUndo = controller::undo,
            )
        }
    }
}

private suspend fun launchMoveFlights(
    anim: MoveAnimation,
    viewer: Int,
    registry: PositionRegistry,
    flights: SnapshotStateList<Flight>,
    keys: Previous<Long>,
    t: AnimTimings,
) {
    when (anim.stage) {
        MoveStage.PLACING -> {
            // Wait one frame so the (still invisible) target slot in the center has been measured.
            withFrameNanos { }
            val from = if (anim.fromViewerHand) {
                registry["hc_${anim.played.id}"] ?: registry["hand"]
            } else {
                registry["seat_${anim.playerIndex}"]
            }
            val to = registry["tc_${anim.played.id}"] ?: registry["center"]
            if (from != null && to != null) {
                flights += Flight(
                    key = ++keys.value,
                    card = anim.played,
                    from = from,
                    to = to,
                    width = registry.centerCardWidth,
                    delayMs = 0,
                    durationMs = t.place,
                    showFace = true,
                    flipMidway = !anim.fromViewerHand,
                )
            }
        }
        MoveStage.COLLECTING -> launchCollectFlights(anim.collected, anim.playerIndex, registry, flights, keys, t)
        MoveStage.DRAWING -> {
            val drawn = anim.drawn ?: return
            // Wait one frame so the (still invisible) slot of the drawn card has been measured.
            withFrameNanos { }
            val from = registry["pile"] ?: return
            val to = registry["tc_${drawn.id}"] ?: registry["center"] ?: return
            flights += Flight(
                key = ++keys.value,
                card = drawn,
                from = from,
                to = to,
                width = registry.centerCardWidth,
                delayMs = 0,
                durationMs = t.draw,
                showFace = true,
                flipMidway = true,
            )
        }
        MoveStage.DRAW_COLLECTING -> launchCollectFlights(anim.drawCollected, anim.playerIndex, registry, flights, keys, t)
        MoveStage.REVEAL, MoveStage.DRAW_REVEAL -> Unit
    }
}

/** Collected cards fly from their place in the center to the collecting player's seat. */
private fun launchCollectFlights(
    cards: List<Card>,
    seat: Int,
    registry: PositionRegistry,
    flights: SnapshotStateList<Flight>,
    keys: Previous<Long>,
    t: AnimTimings,
) {
    val to = registry["seat_$seat"] ?: return
    cards.forEachIndexed { i, card ->
        val from = registry["tc_${card.id}"] ?: return@forEachIndexed
        val stagger = i * 40
        flights += Flight(
            key = ++keys.value,
            card = card,
            from = from,
            to = to,
            width = registry.centerCardWidth,
            delayMs = stagger,
            durationMs = (t.collect - stagger).coerceAtLeast(180),
            showFace = true,
            endScale = 0.4f,
            endAlpha = 0.15f,
            arc = 0.08f,
        )
    }
}

private suspend fun launchDealFlights(
    game: GameState,
    viewer: Int,
    registry: PositionRegistry,
    flights: SnapshotStateList<Flight>,
    keys: Previous<Long>,
    t: AnimTimings,
) {
    withFrameNanos { }
    val pile = registry["pile"] ?: return
    val order = GameEngine.dealOrder(game.playerCount, game.roundStarter)
    val start = if (game.cutCard != null) t.cutReveal else 0
    order.forEachIndexed { k, seat ->
        val to = (if (seat == viewer) registry["hand"] else registry["seat_$seat"]) ?: return@forEachIndexed
        flights += Flight(
            key = ++keys.value,
            card = null,
            from = pile,
            to = to,
            width = 40.dp,
            delayMs = start + t.dealLead + k * t.dealStagger,
            durationMs = t.dealFlight,
            showFace = false,
            endScale = if (seat == viewer) 1.4f else 0.6f,
            endAlpha = 0.6f,
        )
    }
    val center = registry["center"] ?: return
    repeat(GameEngine.CENTER_CARD_COUNT) { i ->
        flights += Flight(
            key = ++keys.value,
            card = null,
            from = pile,
            to = center,
            width = 40.dp,
            delayMs = start + t.dealLead + (order.size + i) * t.dealStagger,
            durationMs = t.dealFlight,
            showFace = false,
            endScale = 1.3f,
            endAlpha = 0.3f,
        )
    }
}

// =============================================================================================
// Table pieces
// =============================================================================================

@Composable
private fun TableTopBar(
    game: GameState,
    showUndo: Boolean,
    canUndo: Boolean,
    soundOn: Boolean,
    onMenu: () -> Unit,
    onUndo: () -> Unit,
    onToggleSound: () -> Unit,
    onScores: () -> Unit,
) {
    val s = LocalStrings.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMenu) {
            Icon(Icons.Filled.Menu, contentDescription = s.menu, tint = TableColors.Cream)
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.roundLabel(game.roundNumber), style = MaterialTheme.typography.titleMedium, color = TableColors.GoldLight)
                if (game.tieBreak) {
                    Spacer(Modifier.width(6.dp))
                    StatPill(s.tieBreakRound, color = Color(0xAAB71C1C))
                }
                if (game.players.any { it.isComputer }) {
                    Spacer(Modifier.width(6.dp))
                    StatPill(s.difficultyName(game.difficulty), color = Color(0x55D4AF37))
                }
            }
            Text(s.targetLabel(GameEngine.WINNING_SCORE), style = MaterialTheme.typography.bodySmall, color = TableColors.Cream.copy(alpha = 0.75f))
        }
        if (showUndo) {
            IconButton(onClick = onUndo, enabled = canUndo) {
                Icon(
                    Icons.AutoMirrored.Filled.Undo,
                    contentDescription = s.undo,
                    tint = if (canUndo) TableColors.GoldLight else TableColors.Cream.copy(alpha = 0.3f),
                )
            }
        }
        IconButton(onClick = onToggleSound) {
            Icon(
                if (soundOn) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                contentDescription = s.sound,
                tint = TableColors.Cream,
            )
        }
        IconButton(onClick = onScores) {
            Icon(Icons.Filled.Leaderboard, contentDescription = s.scoreboard, tint = TableColors.Cream)
        }
    }
}

@Composable
private fun OpponentsRow(game: GameState, view: TableView, ui: GameUiState, registry: PositionRegistry) {
    val n = game.playerCount
    val seats = (1 until n).map { (ui.viewerIndex + it) % n }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        seats.forEach { idx ->
            val active = game.phase == GamePhase.PLAYING && game.currentPlayer == idx && !ui.dealing
            OpponentSeat(
                player = game.players[idx],
                index = idx,
                active = active,
                thinking = active && ui.computerThinking,
                handCount = view.handCounts[idx],
                captured = view.capturedCounts[idx],
                roundPoints = view.capturedPoints[idx],
                quota = Scoring.roundQuota(game.playerCount),
                modifier = Modifier
                    .weight(1f)
                    .trackPosition(registry, "seat_$idx"),
            )
        }
    }
}

@Composable
private fun activeGlow(active: Boolean): Float {
    if (!active) return 0f
    val transition = rememberInfiniteTransition(label = "seatGlow")
    val value by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "seatGlowAlpha",
    )
    return value
}

@Composable
private fun OpponentSeat(
    player: PlayerState,
    index: Int,
    active: Boolean,
    thinking: Boolean,
    handCount: Int,
    captured: Int,
    roundPoints: Int,
    quota: Int,
    modifier: Modifier = Modifier,
) {
    val s = LocalStrings.current
    val glow = activeGlow(active)
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (active) Color(0x40D4AF37) else TableColors.Panel)
            .border(if (active) 2.dp else 1.dp, if (active) TableColors.Gold.copy(alpha = glow) else TableColors.PanelBorder, shape)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayerAvatar(player.name, index, player.isComputer, 26.dp)
            Spacer(Modifier.width(5.dp))
            Text(
                if (active) "▶ ${player.name}" else player.name,
                color = if (active) TableColors.GoldLight else TableColors.Cream,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(4.dp))
        MiniHand(handCount)
        Spacer(Modifier.height(4.dp))
        StatPill(
            "${s.scoreShort} ${s.num(player.totalScore)}",
            color = if (active) TableColors.GoldDark else Color(0x33000000),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (thinking) s.thinking else s.seatSummary(captured, roundPoints, quota),
            color = if (active) TableColors.GoldLight else TableColors.Cream.copy(alpha = 0.75f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MiniHand(count: Int) {
    val shown = count.coerceAtMost(8)
    val cardW = 15.dp
    val step = 7.dp
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(if (shown == 0) 0.dp else cardW + step * (shown - 1)).height(cardW * CARD_ASPECT)) {
            for (i in 0 until shown) {
                GameCard(card = null, width = cardW, modifier = Modifier.offset(x = step * i), elevation = 1.dp)
            }
        }
        Spacer(Modifier.width(4.dp))
        Text("×${LocalStrings.current.num(count)}", color = TableColors.Cream, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun DrawPile(count: Int, cutCard: Card?, registry: PositionRegistry, onCutCardClick: () -> Unit) {
    val s = LocalStrings.current
    val layers = when {
        count == 0 -> 0
        count < 6 -> 1
        count < 14 -> 2
        else -> 3
    }
    Row(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = cutCard != null, onClick = onCutCardClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp + (layers * 2).dp, 44.dp * CARD_ASPECT + (layers * 2).dp)
                .trackPosition(registry, "pile"),
        ) {
            if (layers == 0) {
                Box(
                    Modifier
                        .size(44.dp, 44.dp * CARD_ASPECT)
                        .border(1.5.dp, TableColors.Cream.copy(alpha = 0.35f), RoundedCornerShape(8)),
                )
            }
            if (cutCard != null) {
                // The known cut card lies face-up at the bottom of the pile, peeking out.
                GameCard(
                    card = cutCard,
                    width = 40.dp,
                    modifier = Modifier
                        .offset(x = 14.dp, y = 6.dp)
                        .graphicsLayer { rotationZ = 14f },
                    elevation = 1.dp,
                )
            }
            // When only the cut card is left, no face-down cards are drawn on top of it.
            val backs = if (count == 1 && cutCard != null) 0 else layers
            for (i in 0 until backs) {
                GameCard(card = null, width = 44.dp, modifier = Modifier.offset(x = (i * 2).dp, y = ((layers - 1 - i) * 2).dp), elevation = 2.dp)
            }
        }
        Spacer(Modifier.width(if (cutCard != null) 16.dp else 6.dp))
        Column {
            Text(s.drawPile, color = TableColors.Cream.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
            Text(s.num(count), color = TableColors.GoldLight, style = MaterialTheme.typography.titleLarge)
            if (cutCard != null) {
                Text(s.lastCardIs(cutCard.displayName), color = TableColors.Cream.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun TurnBanner(game: GameState, ui: GameUiState, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    val current = game.players[game.currentPlayer]
    val text = when {
        ui.showingCut -> s.cutBanner(game.players[game.dealer].name)
        ui.dealing -> s.dealingBy(game.players[game.dealer].name)
        ui.awaitingServer -> s.sendingMove
        ui.computerThinking -> s.computerThinking(current.name)
        ui.animation != null -> s.turnOf(game.players[ui.animation.playerIndex].name)
        game.currentPlayer == ui.viewerIndex && !current.isComputer -> s.yourTurn(current.name)
        current.isRemote -> s.remoteTurn(current.name)
        else -> s.turnOf(current.name)
    }
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .clip(shape)
            .background(Color(0x66000000))
            .border(1.dp, TableColors.Gold.copy(alpha = 0.6f), shape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "▶ $text",
            color = TableColors.GoldLight,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun fitCenterCardWidth(count: Int, maxW: Dp, maxH: Dp, gap: Dp): Dp {
    var w = 74.dp
    while (w > 34.dp) {
        val perRow = ((maxW + gap) / (w + gap)).toInt().coerceAtLeast(1)
        val rows = (count + perRow - 1) / perRow
        val h = w * CARD_ASPECT * rows + gap * (rows - 1)
        if (h <= maxH - 12.dp) return w
        w -= 2.dp
    }
    return 34.dp
}

@Composable
private fun CenterArea(view: TableView, ui: GameUiState, registry: PositionRegistry, t: AnimTimings, modifier: Modifier) {
    val s = LocalStrings.current
    BoxWithConstraints(modifier.trackPosition(registry, "center"), contentAlignment = Alignment.Center) {
        val gap = 7.dp
        val count = view.tableCards.size.coerceAtLeast(GameEngine.CENTER_CARD_COUNT)
        val cardW = fitCenterCardWidth(count, maxWidth, maxHeight, gap)
        registry.centerCardWidth = cardW
        val perRow = ((maxWidth + gap) / (cardW + gap)).toInt().coerceAtLeast(1)

        if (view.tableCards.isEmpty() && !ui.dealing) {
            Text(s.tableEmpty, color = TableColors.Cream.copy(alpha = 0.6f), style = MaterialTheme.typography.bodyMedium)
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(gap),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            view.tableCards.chunked(perRow).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { card ->
                        key(card.id) {
                            val index = view.tableCards.indexOf(card)
                            TableCard(
                                card = card,
                                width = cardW,
                                hidden = ui.dealing || card.id in view.hiddenTableIds,
                                highlighted = card.id in view.highlightedTableIds,
                                faceUp = !ui.dealing,
                                flipDelayMs = index * t.flipStagger,
                                registry = registry,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableCard(
    card: Card,
    width: Dp,
    hidden: Boolean,
    highlighted: Boolean,
    faceUp: Boolean,
    flipDelayMs: Int,
    registry: PositionRegistry,
) {
    val pulse = if (highlighted) {
        val transition = rememberInfiniteTransition(label = "capturePulse")
        val v by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.09f,
            animationSpec = infiniteRepeatable(tween(320), RepeatMode.Reverse),
            label = "capturePulseScale",
        )
        v
    } else {
        1f
    }
    GameCard(
        card = card,
        width = width,
        modifier = Modifier
            .trackPosition(registry, "tc_${card.id}")
            .graphicsLayer {
                alpha = if (hidden) 0f else 1f
                scaleX = pulse
                scaleY = pulse
                translationY = if (highlighted) -6.dp.toPx() else 0f
            },
        faceUp = faceUp,
        highlighted = highlighted,
        flipDelayMs = flipDelayMs,
        elevation = if (highlighted) 10.dp else 4.dp,
    )
}

@Composable
private fun CaptureToast(event: CaptureEvent?, modifier: Modifier) {
    val s = LocalStrings.current
    var visibleId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(event?.id) {
        if (event != null) {
            visibleId = event.id
            delay(1700)
            if (visibleId == event.id) visibleId = null
        }
    }
    if (event != null) {
        AnimatedVisibility(
            visible = visibleId == event.id,
            enter = fadeIn() + scaleIn(initialScale = 0.7f),
            exit = fadeOut(),
            modifier = modifier,
        ) {
            val shape = RoundedCornerShape(50)
            Text(
                text = if (event.fromDraw) {
                    s.drawCaptureMessage(event.playerName, event.cards, event.points)
                } else {
                    s.captureMessage(event.playerName, event.cards, event.points)
                },
                color = Color(0xFF2B1D00),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(shape)
                    .background(TableColors.GoldLight)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun NoticeToast(notice: TableNotice?, noticeId: Long, noticeName: String?, modifier: Modifier) {
    val s = LocalStrings.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(noticeId) {
        if (notice != null && noticeId > 0) {
            visible = true
            delay(if (notice == TableNotice.PLAYER_LEFT) 3200 else 1400)
            visible = false
        }
    }
    if (notice != null) {
        AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = modifier) {
            val shape = RoundedCornerShape(50)
            Text(
                text = when (notice) {
                    TableNotice.NOT_YOUR_TURN -> s.notYourTurn
                    TableNotice.PLEASE_WAIT -> s.pleaseWait
                    TableNotice.SELECT_CARD -> s.selectCardFirst
                    TableNotice.PLAYER_LEFT -> s.playerLeft(noticeName.orEmpty())
                    TableNotice.MOVE_REJECTED -> s.moveRejected
                },
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .clip(shape)
                    .background(Color(0xCCB71C1C))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun MyInfoBar(
    player: PlayerState,
    index: Int,
    active: Boolean,
    captured: Int,
    roundPoints: Int,
    quota: Int,
    canPlay: Boolean,
    showPlayButton: Boolean,
    onPlay: () -> Unit,
    registry: PositionRegistry,
) {
    val s = LocalStrings.current
    val glow = activeGlow(active)
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(shape)
            .background(if (active) Color(0x40D4AF37) else TableColors.Panel)
            .border(if (active) 2.dp else 1.dp, if (active) TableColors.Gold.copy(alpha = glow) else TableColors.PanelBorder, shape)
            .trackPosition(registry, "seat_$index")
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerAvatar(player.name, index, player.isComputer, 36.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                player.name,
                color = TableColors.Cream,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StatPill("${s.scoreShort} ${s.num(player.totalScore)}")
                StatPill("${s.collectedShort} ${s.num(captured)}")
                StatPill(s.roundPointsShort(roundPoints, quota), color = Color(0x55D4AF37))
            }
        }
        if (showPlayButton) {
            Spacer(Modifier.width(6.dp))
            TableButton(
                text = s.play,
                onClick = onPlay,
                primary = true,
                enabled = canPlay,
            )
        }
    }
}

@Composable
private fun HandArea(
    view: TableView,
    selectedId: String?,
    dealing: Boolean,
    revealingHand: Boolean,
    registry: PositionRegistry,
    onCardClick: (Card) -> Unit,
) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(150.dp)
            .trackPosition(registry, "hand")
            .alpha(if (dealing) 0f else 1f),
    ) {
        val n = view.handCards.size
        val cardW = (maxWidth / 5.2f).coerceIn(54.dp, 78.dp)
        val sidePadding = 10.dp
        val available = maxWidth - sidePadding * 2
        val step = if (n <= 1) 0.dp else minOf(cardW + 6.dp, (available - cardW) / (n - 1))
        val span = cardW + step * (n - 1).coerceAtLeast(0)
        val startX = (maxWidth - span) / 2
        val mid = (n - 1) / 2f
        val crowded = n > 8

        view.handCards.forEachIndexed { i, card ->
            key(card.id) {
                val selected = selectedId == card.id
                val lift by animateDpAsState(if (selected) 24.dp else 0.dp, label = "cardLift")
                val rel = i - mid
                val angle = rel * if (crowded) 2.2f else 3.5f
                val drop = (rel * rel * if (crowded) 0.55f else 1.3f).dp
                val hidden = card.id in view.hiddenHandIds
                GameCard(
                    card = card,
                    width = cardW,
                    modifier = Modifier
                        .offset(x = startX + step * i, y = 20.dp + drop - lift)
                        .graphicsLayer {
                            rotationZ = angle
                            alpha = if (hidden) 0f else 1f
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        }
                        .trackPosition(registry, "hc_${card.id}")
                        .clickable(enabled = !hidden && !dealing) { onCardClick(card) },
                    faceUp = view.handFaceUp && !hidden,
                    highlighted = selected && view.handFaceUp,
                    hint = view.handFaceUp && card.id in view.hintIds,
                    flipDelayMs = if (revealingHand) i * 45 else 0,
                    elevation = if (selected) 10.dp else 3.dp,
                    startFaceDown = revealingHand,
                )
            }
        }
    }
}

@Composable
private fun HandoffOverlay(
    nextName: String,
    nextIndex: Int,
    canUndo: Boolean,
    onReady: () -> Unit,
    onUndo: () -> Unit,
) {
    val s = LocalStrings.current
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xF5062614))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.height(100.dp).width(140.dp)) {
                for (i in 0 until 3) {
                    GameCard(
                        card = null,
                        width = 64.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer {
                                rotationZ = (i - 1) * 14f
                                translationX = (i - 1) * 22.dp.toPx()
                                transformOrigin = TransformOrigin(0.5f, 1f)
                            },
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            PlayerAvatar(nextName, nextIndex, false, 64.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                s.passPhoneTo(nextName),
                color = TableColors.GoldLight,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                s.handoffHint,
                color = TableColors.Cream.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            TableButton(s.showMyCards(nextName), onReady, primary = true, modifier = Modifier.fillMaxWidth())
            if (canUndo) {
                Spacer(Modifier.height(12.dp))
                TableButton(s.undoLastMove, onUndo, icon = Icons.AutoMirrored.Filled.Undo, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** The dealer shows the card on top of the cut deck; it then goes to the bottom of the draw pile. */
@Composable
private fun CutCardReveal(visible: Boolean, card: Card, dealerName: String, modifier: Modifier) {
    val s = LocalStrings.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.8f),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        val shape = RoundedCornerShape(16.dp)
        Column(
            Modifier
                .clip(shape)
                .background(Color(0xE6062614))
                .border(1.5.dp, TableColors.Gold, shape)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(s.cutTitle(dealerName), color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            GameCard(card = card, width = 74.dp, startFaceDown = true, flipDelayMs = 250, elevation = 8.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                s.cutExplain(card.displayName),
                color = TableColors.Cream,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** The known last card of the draw pile, shown full size; closes after 3 seconds or on tap. */
@Composable
private fun CutCardPreview(card: Card, onClose: () -> Unit) {
    val s = LocalStrings.current
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Text(s.cutPreviewTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            GameCard(card = card, width = 210.dp, elevation = 16.dp)
            Spacer(Modifier.height(14.dp))
            Text(s.cutPreviewHint, color = TableColors.Cream.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}
