package com.lukman.katakati.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.lukman.katakati.data.AppLanguage
import com.lukman.katakati.game.model.AiDifficulty
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * All in-app texts. Two complete translations (Bengali and English) are provided so the language
 * can be switched instantly from Settings without restarting the app.
 */
abstract class AppStrings {
    abstract val locale: Locale
    protected abstract val bengaliDigits: Boolean

    /** Converts ASCII digits to Bengali digits when the Bengali language is active. */
    fun digits(text: String): String {
        if (!bengaliDigits) return text
        val sb = StringBuilder(text.length)
        for (ch in text) sb.append(if (ch in '0'..'9') ('০' + (ch - '0')) else ch)
        return sb.toString()
    }

    fun num(n: Int): String = digits(n.toString())

    fun formatDate(millis: Long): String = digits(SimpleDateFormat("d MMM yyyy", locale).format(Date(millis)))

    fun formatDateTime(millis: Long): String = digits(SimpleDateFormat("d MMM yyyy, h:mm a", locale).format(Date(millis)))

    val copyright: String get() = "Copyright © 2026 LukMan. All Rights Reserved."

    // ----- Common -----
    abstract val back: String
    abstract val cancel: String
    abstract val close: String
    abstract val delete: String
    abstract val menu: String
    abstract val mainMenu: String
    abstract val details: String

    // ----- Splash & main menu -----
    abstract val splashTagline: String
    abstract val menuSubtitle: String
    abstract val continueGame: String
    abstract fun savedGameLine(round: Int, names: String): String
    abstract val newGame: String
    abstract val twoPlayerGame: String
    abstract val threePlayerGame: String
    abstract val fourPlayerGame: String
    abstract fun cardsEachLine(cards: Int): String
    abstract val gameHistory: String
    abstract val scoreboard: String
    abstract val settings: String
    abstract val about: String

    // ----- Player selection & setup -----
    abstract val selectPlayers: String
    abstract val selectPlayersHint: String
    abstract fun nPlayerGame(n: Int): String
    abstract fun centerAndPileLine(center: Int, pile: Int): String
    abstract fun playerSetupTitle(n: Int): String
    abstract val previousPlayers: String
    abstract fun seatLabel(n: Int): String
    abstract val playerName: String
    abstract val nameEmpty: String
    abstract fun nameTooLong(max: Int): String
    abstract val nameDuplicate: String
    abstract val quickRulesTitle: String
    abstract fun quickRules(cards: Int, target: Int): String
    abstract val startGame: String
    abstract val unfinishedGameTitle: String
    abstract val unfinishedGameMessage: String
    abstract val startNew: String
    abstract fun defaultPlayerName(n: Int): String

    // ----- Game table -----
    abstract fun roundLabel(n: Int): String
    abstract val tieBreakRound: String
    abstract fun targetLabel(target: Int): String
    abstract val undo: String
    abstract val sound: String
    abstract val scoreShort: String
    abstract val collectedShort: String
    abstract val thinking: String
    abstract fun seatSummary(cards: Int, points: Int, quota: Int): String
    abstract fun roundPointsShort(points: Int, quota: Int): String
    abstract val drawPile: String
    abstract val dealing: String
    abstract fun dealingBy(dealer: String): String
    abstract fun cutBanner(dealer: String): String
    abstract fun cutTitle(dealer: String): String
    abstract fun cutExplain(card: String): String
    abstract fun lastCardIs(card: String): String
    abstract val cutPreviewTitle: String
    abstract val cutPreviewHint: String
    abstract fun computerThinking(name: String): String
    abstract fun turnOf(name: String): String
    abstract fun yourTurn(name: String): String
    abstract val tableEmpty: String
    abstract fun captureMessage(name: String, cards: Int, points: Int): String
    abstract fun drawCaptureMessage(name: String, cards: Int, points: Int): String
    abstract val notYourTurn: String
    abstract val pleaseWait: String
    abstract val selectCardFirst: String
    abstract val play: String
    abstract fun passPhoneTo(name: String): String
    abstract val handoffHint: String
    abstract fun showMyCards(name: String): String
    abstract val undoLastMove: String
    abstract val paused: String
    abstract val resume: String
    abstract val rules: String
    abstract val saveAndExit: String
    abstract val restartGame: String
    abstract val restartConfirm: String
    abstract val restart: String
    abstract val noSavedGame: String
    abstract val scoreSheet: String
    abstract val roundShort: String
    abstract val noRoundsYet: String
    abstract val nowShort: String
    abstract val total: String

    // ----- Rules -----
    abstract val rulesList: List<String>
    abstract val scoringTitle: String
    abstract fun points(points: Int): String
    abstract fun pointsEach(points: Int): String
    abstract val blackFacesNote: String
    abstract val numberCardsNote: String
    abstract val leftoverNote: String

    // ----- Round result & winner -----
    abstract fun roundOverTitle(n: Int): String
    abstract fun roundOverSubtitle(quota: Int, target: Int): String
    abstract fun collectedVsQuota(points: Int, quota: Int): String
    abstract val redNumberPoints: String
    abstract val quotaTitle: String
    abstract val quotaNote: String
    abstract fun leftoverCards(n: Int): String
    abstract val tieBreakExplain: String
    abstract val nextRound: String
    abstract val progressSaved: String
    abstract fun collectedCount(n: Int): String
    abstract fun totalOf(total: Int): String
    abstract val noPointCards: String
    abstract val congratulations: String
    abstract fun winnerIs(name: String): String
    abstract fun winnerDetail(score: Int, rounds: Int): String
    abstract val finalStandings: String
    abstract fun pointsShort(points: Int): String
    abstract val rematch: String
    abstract val savedToHistory: String

    // ----- History -----
    abstract val noHistory: String
    abstract fun historyCount(n: Int): String
    abstract fun wonBy(name: String): String
    abstract fun historyMeta(players: Int, rounds: Int): String
    abstract val deleteGameTitle: String
    abstract val deleteGameMessage: String

    // ----- Scoreboard & profile -----
    abstract val noStats: String
    abstract val leaderboard: String
    abstract val overallStats: String
    abstract val gamesPlayed: String
    abstract val roundsPlayed: String
    abstract val bestRound: String
    abstract fun bestRoundBy(name: String, score: Int): String
    abstract fun winsShort(n: Int): String
    abstract fun lossesShort(n: Int): String
    abstract fun gamesShort(n: Int): String
    fun percent(n: Int): String = "${num(n)}%"
    abstract val winRate: String
    abstract val playerProfile: String
    abstract fun playingSince(date: String): String
    abstract val noGamesForPlayer: String
    abstract val statistics: String
    abstract val wins: String
    abstract val losses: String
    abstract val totalPoints: String
    abstract val avgPerRound: String
    abstract val bestFinal: String
    abstract val bestStreak: String
    abstract fun currentStreak(n: Int): String
    abstract val recentGames: String
    abstract fun versus(names: String): String
    abstract val win: String
    abstract val loss: String

    // ----- Settings -----
    abstract val soundAndFeel: String
    abstract val soundEffects: String
    abstract val soundEffectsDesc: String
    abstract val vibration: String
    abstract val vibrationDesc: String
    abstract val gameplay: String
    abstract val matchHints: String
    abstract val matchHintsDesc: String
    abstract val fastAnimations: String
    abstract val fastAnimationsDesc: String
    abstract val language: String
    abstract val data: String
    abstract val dataDesc: String
    abstract val deleteSavedGame: String
    abstract val deleteSavedGameConfirm: String
    abstract val clearHistory: String
    abstract val clearHistoryConfirm: String

    // ----- Game modes, computer players -----
    abstract val chooseMode: String
    abstract val chooseModeHint: String
    abstract val modeComputer: String
    abstract val modeComputerDesc: String
    abstract fun modeComputerDescCount(computers: Int): String
    abstract val modeFriends: String
    abstract val modeFriendsDesc: String
    abstract val modeOnline: String
    abstract val modeOnlineDesc: String
    abstract fun sameRulesAllModes(target: Int): String
    abstract val selectComputersHint: String
    abstract fun youVsComputers(computers: Int): String
    abstract val computerSetupHint: String
    abstract val friendsSetupHint: String
    abstract val yourName: String
    abstract val computerSeatNote: String
    abstract val difficulty: String
    abstract fun difficultyName(level: AiDifficulty): String
    abstract fun difficultyDesc(level: AiDifficulty): String

    // ----- Hotspot / Wi-Fi multiplayer -----
    abstract val onlineHowTitle: String
    abstract val onlineSteps: List<String>
    abstract val onlineNoInternet: String
    abstract val hostGame: String
    abstract val hostGameDesc: String
    abstract val joinGame: String
    abstract val joinGameDesc: String
    abstract val hostIntro: String
    abstract val openGame: String
    abstract val hostNetworkError: String
    abstract val shareAddressTitle: String
    abstract val noNetworkYet: String
    abstract val autoFindHint: String
    abstract fun playersJoined(n: Int, max: Int): String
    abstract fun youSuffix(name: String): String
    abstract val waitingForPlayers: String
    abstract val needTwoPlayers: String
    abstract val cancelHosting: String
    abstract val gamesNearby: String
    abstract val searchingGames: String
    abstract fun gameOf(host: String): String
    abstract val join: String
    abstract val joinByAddress: String
    abstract val joinByAddressHint: String
    abstract val hostAddress: String
    abstract val connecting: String
    abstract fun connectedTo(host: String): String
    abstract val waitingForHostStart: String
    abstract val joinFailed: String
    abstract val joinGameFull: String
    abstract val joinGameStarted: String
    abstract val joinWrongVersion: String
    abstract val waitingForHost: String
    abstract val waitingForHostRematch: String
    abstract fun remoteTurn(name: String): String
    abstract val sendingMove: String
    abstract fun playerLeft(name: String): String
    abstract val moveRejected: String
    abstract val leaveGame: String
    abstract val leaveGameTitle: String
    abstract val leaveHostMessage: String
    abstract val leaveClientMessage: String
    abstract val connectionEndedTitle: String
    abstract val connectionEndedMessage: String

    // ----- Internet play: account, friends, invites -----
    abstract val onlineFriendsMenu: String
    abstract fun onlineMenuStatus(invites: Int, requests: Int, onlineFriends: Int): String
    abstract val internetPlayTitle: String
    abstract val internetPlayDesc: String
    abstract val hotspotSectionTitle: String
    abstract val onlineNotReadyTitle: String
    abstract val onlineNotReadyText: String
    abstract val playOnHotspotInstead: String
    abstract val accountIntro: String
    abstract val login: String
    abstract val createAccount: String
    abstract val username: String
    abstract fun usernameRules(min: Int, max: Int): String
    abstract val displayName: String
    abstract val displayNameHint: String
    abstract val password: String
    abstract fun passwordRules(min: Int): String
    abstract val rememberPasswordNote: String
    abstract fun usernameTooShort(min: Int): String
    abstract fun usernameTooLong(max: Int): String
    abstract val usernameMustStartWithLetter: String
    abstract val usernameAllowedChars: String
    abstract val usernameTaken: String
    abstract fun passwordTooShort(min: Int): String
    abstract val wrongLogin: String
    abstract val noInternet: String
    abstract val tooManyTries: String
    abstract val serverRulesProblem: String
    abstract val somethingWentWrong: String
    abstract val signOut: String
    abstract val signOutConfirm: String
    abstract fun gamesPlayedShort(n: Int): String
    abstract fun gamesWonShort(n: Int): String
    abstract fun friendCount(n: Int): String
    abstract fun shareUsernameHint(username: String): String
    abstract val invitesTitle: String
    abstract fun invitedYouAt(time: String): String
    abstract val createOnlineGame: String
    abstract val createOnlineGameDesc: String
    abstract val friendsTitle: String
    abstract fun friendsSummary(online: Int, total: Int): String
    abstract fun newRequests(n: Int): String
    abstract val onlineFriendsTitle: String
    abstract val noFriendsYet: String
    abstract val noFriendsOnline: String
    abstract val howInternetWorks: String
    abstract val onlineNow: String
    abstract val onlinePlaying: String
    abstract val offlineNow: String
    abstract fun lastSeenAt(time: String): String
    abstract fun friendsTab(n: Int): String
    abstract fun requestsTab(n: Int): String
    abstract val searchTab: String
    abstract val findFriends: String
    abstract val incomingRequestsTitle: String
    abstract val noIncomingRequests: String
    abstract val sentRequestsTitle: String
    abstract val noSentRequests: String
    abstract val wantsToBeFriends: String
    abstract val waitingForAnswer: String
    abstract val accept: String
    abstract val decline: String
    abstract val searchByUsername: String
    abstract val searchHint: String
    abstract val searching: String
    abstract val searchFailed: String
    abstract val tryAgain: String
    abstract fun noUserFound(query: String): String
    abstract val thisIsYou: String
    abstract val alreadyFriends: String
    abstract val requestSent: String
    abstract val addFriend: String
    abstract val acceptRequest: String
    abstract val cancelRequest: String
    abstract val removeFriend: String
    abstract fun removeFriendConfirm(name: String): String
    abstract val profileTitle: String
    abstract val profileNotFound: String
    abstract fun memberSince(date: String): String
    abstract val statPlayed: String
    abstract val statWon: String
    abstract val statWinRate: String
    abstract val save: String
    abstract val savedLabel: String
    abstract val usernameCannotChange: String
    abstract val creatingRoom: String
    abstract val createRoomFailed: String
    abstract val inviteFriendsTitle: String
    abstract val inviteFriendsHint: String
    abstract val inviteFailed: String
    abstract val invite: String
    abstract val inviteAgain: String
    abstract val inviteSent: String
    abstract val joinedRoom: String
    abstract val waitingForFriends: String
    abstract val joinOnlineGame: String
    abstract val roomGone: String
    abstract val notInvited: String
    abstract val signInFirst: String
    abstract val inviteDialogTitle: String
    abstract fun inviteDialogText(name: String, username: String): String
    abstract val notNow: String

    // ----- About -----
    abstract fun versionLabel(version: String): String
    abstract val appNameLabel: String
    abstract val developedBy: String
    abstract val contact: String
    abstract val builtWith: String
    abstract val copyrightLabel: String
    abstract val aboutGameTitle: String
    abstract val aboutGameText: String
}

val LocalStrings = staticCompositionLocalOf<AppStrings> { BanglaStrings }

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.BENGALI -> BanglaStrings
    AppLanguage.ENGLISH -> EnglishStrings
}

// =================================================================================================
// বাংলা
// =================================================================================================

object BanglaStrings : AppStrings() {
    override val locale: Locale = Locale.forLanguageTag("bn-BD")
    override val bengaliDigits = true

    override val back = "ফিরে যান"
    override val cancel = "বাতিল"
    override val close = "বন্ধ করুন"
    override val delete = "মুছে ফেলুন"
    override val menu = "মেনু"
    override val mainMenu = "মূল মেনু"
    override val details = "বিস্তারিত"

    override val splashTagline = "বাংলার ঐতিহ্যবাহী তাসের খেলা"
    override val menuSubtitle = "ঐতিহ্যবাহী বাংলা তাসের খেলা"
    override val continueGame = "খেলা চালিয়ে যান"
    override fun savedGameLine(round: Int, names: String) = "রাউন্ড ${num(round)} · $names"
    override val newGame = "নতুন খেলা"
    override val twoPlayerGame = "২ জনের খেলা"
    override val threePlayerGame = "৩ জনের খেলা"
    override val fourPlayerGame = "৪ জনের খেলা"
    override fun cardsEachLine(cards: Int) = "প্রত্যেকে ${num(cards)}টি করে কার্ড পাবে"
    override val gameHistory = "খেলার ইতিহাস"
    override val scoreboard = "স্কোরবোর্ড"
    override val settings = "সেটিংস"
    override val about = "অ্যাপ সম্পর্কে"

    override val selectPlayers = "খেলোয়াড় সংখ্যা বাছুন"
    override val selectPlayersHint = "কতজন বন্ধু মিলে খেলবেন? সবাই একই ফোনে পালা করে খেলবেন।"
    override fun nPlayerGame(n: Int) = "${num(n)} জনের খেলা"
    override fun centerAndPileLine(center: Int, pile: Int) = "মাঝে ${num(center)}টি খোলা কার্ড, ড্র পাইলে ${num(pile)}টি"
    override fun playerSetupTitle(n: Int) = "খেলোয়াড়দের নাম (${num(n)} জন)"
    override val previousPlayers = "আগের খেলোয়াড়"
    override fun seatLabel(n: Int) = "খেলোয়াড় ${num(n)}"
    override val playerName = "নাম"
    override val nameEmpty = "নাম লিখুন"
    override fun nameTooLong(max: Int) = "নাম সর্বোচ্চ ${num(max)} অক্ষরের হতে পারে"
    override val nameDuplicate = "এই নামটি আগেই দেওয়া হয়েছে"
    override val quickRulesTitle = "সংক্ষেপে নিয়ম"
    override fun quickRules(cards: Int, target: Int) =
        "প্রত্যেকে ${num(cards)}টি কার্ড পাবে, মাঝে ৪টি কার্ড খোলা থাকবে। একটি কার্ড খেলুন — মাঝের একই মানের একই রঙের কার্ড আপনার (লাল দিয়ে লাল, কালো দিয়ে কালো; চারটি একসাথে হলে চারটিই)। " +
            "তারপর ড্র পাইলের একটি কার্ড উল্টাতে হবে — মিললে সেটাও আপনার, না মিললে মাঝখানে থাকবে। রাউন্ডে ভাগের বেশি পয়েন্টই শুধু যোগ হয়; প্রথমে মোট ${num(target)} পয়েন্ট পেলে জয়।"
    override val startGame = "খেলা শুরু করুন"
    override val unfinishedGameTitle = "অসমাপ্ত খেলা আছে"
    override val unfinishedGameMessage = "একটি অসমাপ্ত খেলা সেভ করা আছে। নতুন খেলা শুরু করলে সেটি মুছে যাবে।"
    override val startNew = "নতুন শুরু করুন"
    override fun defaultPlayerName(n: Int) = "খেলোয়াড় ${num(n)}"

    override fun roundLabel(n: Int) = "রাউন্ড ${num(n)}"
    override val tieBreakRound = "টাইব্রেক"
    override fun targetLabel(target: Int) = "লক্ষ্য: ${num(target)} পয়েন্ট"
    override val undo = "চাল ফেরত"
    override val sound = "শব্দ"
    override val scoreShort = "স্কোর"
    override val collectedShort = "সংগ্রহ"
    override val thinking = "ভাবছে…"
    override fun seatSummary(cards: Int, points: Int, quota: Int) = "সংগ্রহ ${num(cards)} · ${num(points)}/${num(quota)}"
    override fun roundPointsShort(points: Int, quota: Int) = "এই রাউন্ডে ${num(points)}/${num(quota)}"
    override val drawPile = "ড্র পাইল"
    override val dealing = "কার্ড বাটা হচ্ছে…"
    override fun dealingBy(dealer: String) = "$dealer কার্ড বাটছেন…"
    override fun cutBanner(dealer: String) = "$dealer তাস কাটলেন"
    override fun cutTitle(dealer: String) = "$dealer তাস কাটলেন — উপরের কার্ড"
    override fun cutExplain(card: String) = "$card সবাইকে দেখানো হলো। এটি ড্র পাইলের একদম শেষে রাখা হচ্ছে, তাই রাউন্ডের শেষে এটিই শেষ কার্ড হিসেবে উল্টানো হবে।"
    override fun lastCardIs(card: String) = "শেষ কার্ড: $card (দেখতে ট্যাপ করুন)"
    override val cutPreviewTitle = "ড্র পাইলের শেষ কার্ড"
    override val cutPreviewHint = "তাস কাটার সময় সবাইকে দেখানো এই কার্ডটি রাউন্ডের শেষে উল্টানো হবে। ৩ সেকেন্ড পর বন্ধ হবে, অথবা ট্যাপ করুন।"
    override fun computerThinking(name: String) = "$name ভাবছে…"
    override fun turnOf(name: String) = "$name-এর পালা"
    override fun yourTurn(name: String) = "$name, আপনার পালা — একটি কার্ড বেছে খেলুন"
    override val tableEmpty = "মাঝখান খালি"
    override fun captureMessage(name: String, cards: Int, points: Int) =
        "$name ${num(cards)}টি কার্ড নিল" + if (points > 0) " · +${num(points)} পয়েন্ট" else ""
    override fun drawCaptureMessage(name: String, cards: Int, points: Int) =
        "উল্টানো কার্ডে মিল! $name আরও ${num(cards)}টি কার্ড নিল" + if (points > 0) " · +${num(points)} পয়েন্ট" else ""
    override val notYourTurn = "এখন আপনার পালা নয়"
    override val pleaseWait = "একটু অপেক্ষা করুন…"
    override val selectCardFirst = "আগে একটি কার্ড বাছুন"
    override val play = "খেলুন"
    override fun passPhoneTo(name: String) = "ফোনটি $name-কে দিন"
    override val handoffHint = "অন্য কেউ যেন কার্ড না দেখে। প্রস্তুত হলে নিচের বোতাম চাপুন।"
    override fun showMyCards(name: String) = "আমি $name — কার্ড দেখাও"
    override val undoLastMove = "আগের চাল ফেরত নিন"
    override val paused = "খেলা থামানো হয়েছে"
    override val resume = "খেলা চালিয়ে যান"
    override val rules = "খেলার নিয়ম"
    override val saveAndExit = "সেভ করে মূল মেনুতে যান"
    override val restartGame = "খেলা আবার শুরু"
    override val restartConfirm = "সব স্কোর শূন্য হয়ে নতুন করে কার্ড বাটা হবে। আপনি কি নিশ্চিত?"
    override val restart = "আবার শুরু"
    override val noSavedGame = "কোনো সেভ করা খেলা পাওয়া যায়নি।"
    override val scoreSheet = "স্কোর শিট"
    override val roundShort = "রাউ."
    override val noRoundsYet = "এখনও কোনো রাউন্ড শেষ হয়নি"
    override val nowShort = "চলতি"
    override val total = "মোট"

    override val rulesList = listOf(
        "৫২ কার্ডের সাধারণ তাস দিয়ে ২, ৩ বা ৪ জন খেলতে পারে।",
        "২ জন হলে প্রত্যেকে ১২টি, ৩ জন হলে ৮টি এবং ৪ জন হলে ৬টি কার্ড পায়।",
        "যিনি কার্ড বাটবেন তিনি প্রথমে তাস কাটবেন। কাটার পর উপরের কার্ডটি সবাইকে দেখিয়ে ড্র পাইলের একদম শেষে রাখা হয় — তাই ড্র পাইলের শেষ কার্ডটি সবার জানা।",
        "কার্ড বাটার পর মাঝখানে ৪টি কার্ড খোলা রাখা হয়; বাকি কার্ড ড্র পাইলে থাকে।",
        "পালা অনুযায়ী প্রত্যেকে ঠিক একটি কার্ড খেলে।",
        "খেলা কার্ডটি মাঝের একই মানের ও একই রঙের কার্ড নিয়ে নেয় — লাল দিয়ে লাল, কালো দিয়ে কালো। যেমন লাল ৭ দিয়ে লাল ৭ নেওয়া যায়, কিন্তু কালো ৭ নেওয়া যায় না।",
        "তবে একটি কার্ডের চালে একই মানের চারটি কার্ড একসাথে হয়ে গেলে (মাঝে তিনটি ছিল) রঙ যা-ই হোক, চারটিই নেওয়া যায়।",
        "না মিললে খেলা কার্ডটি মাঝখানে খোলা অবস্থায় থেকে যায়।",
        "প্রতিটি চালের পর ড্র পাইলের ওপরের কার্ডটি উল্টানো বাধ্যতামূলক — কার্ড নিলেও। উল্টানো কার্ড হাতে যায় না: একই নিয়মে মাঝের কার্ডের সাথে মিললে সেগুলো ও উল্টানো কার্ডটি খেলোয়াড়ের সংগ্রহে যোগ হয়; না মিললে কার্ডটি মাঝখানে খোলা থাকে।",
        "ড্র পাইল শেষ হয়ে গেলে এবং কারো হাতে কার্ড না থাকলে রাউন্ড শেষ।",
        "রাউন্ড শেষে সংগ্রহের পয়েন্ট গোনা হয়। শুধু ভাগের বেশি অংশ মোট স্কোরে যোগ হয়: ২ জনে ৯০-এর বেশি, ৩ জনে ৬০-এর বেশি, ৪ জনে ৪৫-এর বেশি। কম হলে কিছু যোগ হয় না।",
        "যে প্রথমে ৬০ পয়েন্টে পৌঁছায় সে জেতে। একই রাউন্ডে একাধিক জন ৬০ পার করলে যার পয়েন্ট বেশি সে জেতে; সমান হলে আরেকটি রাউন্ড হয়।",
        "পরের খেলোয়াড় চাল দেওয়ার আগে শেষ চালটি ফেরত নেওয়া যায় (হটস্পট খেলায় নয়)।",
    )
    override val scoringTitle = "পয়েন্ট তালিকা"
    override fun points(points: Int) = "${num(points)} পয়েন্ট"
    override fun pointsEach(points: Int) = "প্রতিটি ${num(points)} পয়েন্ট"
    override val blackFacesNote = "কালো J, Q, K = ০ পয়েন্ট"
    override val numberCardsNote = "কালো ২ থেকে ১০ = ০ পয়েন্ট। পুরো প্যাকে মোট ১৮০ পয়েন্ট।"
    override val leftoverNote = "রাউন্ড শেষে মাঝখানে থেকে যাওয়া কার্ডে কেউ পয়েন্ট পায় না।"

    override fun roundOverTitle(n: Int) = "রাউন্ড ${num(n)} শেষ"
    override fun roundOverSubtitle(quota: Int, target: Int) = "এই রাউন্ডে ${num(quota)}-এর বেশি পয়েন্টই শুধু মোট স্কোরে যোগ হয়েছে। জিততে মোট ${num(target)} পয়েন্ট লাগবে।"
    override fun collectedVsQuota(points: Int, quota: Int) = "সংগ্রহের পয়েন্ট ${num(points)} (ভাগ ${num(quota)})"
    override val redNumberPoints = "লাল ২–১০: কার্ডের সংখ্যা যত, তত পয়েন্ট"
    override val quotaTitle = "রাউন্ডের স্কোর"
    override val quotaNote = "রাউন্ড শেষে শুধু ভাগের বেশি পয়েন্ট যোগ হয়: ২ জনে ৯০, ৩ জনে ৬০, ৪ জনে ৪৫-এর বেশি যত পয়েন্ট, ততটুকু। যেমন ২ জনে ১১০ পেলে +২০, ৮০ পেলে ০।"
    override fun leftoverCards(n: Int) = "মাঝখানে ${num(n)}টি কার্ড থেকে গেছে (কোনো পয়েন্ট নেই)"
    override val tieBreakExplain = "একাধিক খেলোয়াড় ৬০ বা তার বেশি পয়েন্টে সমান সর্বোচ্চ স্কোরে আছেন, তাই বিজয়ী ঠিক করতে আরেকটি রাউন্ড হবে।"
    override val nextRound = "পরের রাউন্ড"
    override val progressSaved = "খেলা স্বয়ংক্রিয়ভাবে সেভ হয়েছে"
    override fun collectedCount(n: Int) = "${num(n)}টি কার্ড সংগ্রহ"
    override fun totalOf(total: Int) = "মোট ${num(total)}"
    override val noPointCards = "এই রাউন্ডে কোনো পয়েন্টের কার্ড নেই"
    override val congratulations = "অভিনন্দন!"
    override fun winnerIs(name: String) = "$name জিতেছেন!"
    override fun winnerDetail(score: Int, rounds: Int) = "${num(score)} পয়েন্ট · ${num(rounds)} রাউন্ড"
    override val finalStandings = "চূড়ান্ত ফলাফল"
    override fun pointsShort(points: Int) = "${num(points)} পয়েন্ট"
    override val rematch = "আবার খেলুন (রিম্যাচ)"
    override val savedToHistory = "ফলাফল খেলার ইতিহাসে সেভ হয়েছে"

    override val noHistory = "এখনও কোনো খেলা শেষ হয়নি। খেলা শেষ হলে এখানে দেখাবে।"
    override fun historyCount(n: Int) = "মোট ${num(n)}টি খেলা"
    override fun wonBy(name: String) = "বিজয়ী: $name"
    override fun historyMeta(players: Int, rounds: Int) = "${num(players)} জন খেলোয়াড় · ${num(rounds)} রাউন্ড"
    override val deleteGameTitle = "খেলাটি মুছবেন?"
    override val deleteGameMessage = "এই খেলাটি ইতিহাস ও পরিসংখ্যান থেকে মুছে যাবে।"

    override val noStats = "এখনও কোনো পরিসংখ্যান নেই। খেলা শেষ করলে স্কোরবোর্ড তৈরি হবে।"
    override val leaderboard = "সেরা খেলোয়াড়দের তালিকা"
    override val overallStats = "সার্বিক পরিসংখ্যান"
    override val gamesPlayed = "খেলা"
    override val roundsPlayed = "রাউন্ড"
    override val bestRound = "সেরা রাউন্ড"
    override fun bestRoundBy(name: String, score: Int) = "এক রাউন্ডে সর্বোচ্চ ${num(score)} পয়েন্ট — $name"
    override fun winsShort(n: Int) = "জয় ${num(n)}"
    override fun lossesShort(n: Int) = "হার ${num(n)}"
    override fun gamesShort(n: Int) = "খেলা ${num(n)}"
    override val winRate = "জয়ের হার"
    override val playerProfile = "খেলোয়াড় প্রোফাইল"
    override fun playingSince(date: String) = "$date থেকে খেলছেন"
    override val noGamesForPlayer = "এই খেলোয়াড়ের এখনও কোনো শেষ হওয়া খেলা নেই।"
    override val statistics = "পরিসংখ্যান"
    override val wins = "জয়"
    override val losses = "হার"
    override val totalPoints = "মোট পয়েন্ট"
    override val avgPerRound = "গড়/রাউন্ড"
    override val bestFinal = "সেরা মোট"
    override val bestStreak = "টানা জয়"
    override fun currentStreak(n: Int) = "বর্তমানে টানা ${num(n)}টি জয়"
    override val recentGames = "সাম্প্রতিক খেলা"
    override fun versus(names: String) = "প্রতিপক্ষ: $names"
    override val win = "জয়"
    override val loss = "হার"

    override val soundAndFeel = "শব্দ ও কম্পন"
    override val soundEffects = "শব্দ"
    override val soundEffectsDesc = "কার্ড খেলা, তোলা ও জয়ের শব্দ"
    override val vibration = "কম্পন"
    override val vibrationDesc = "কার্ড নিলে বা ভুল চাপ দিলে কম্পন"
    override val gameplay = "খেলা"
    override val matchHints = "মিলের ইঙ্গিত"
    override val matchHintsDesc = "যে কার্ড দিয়ে মাঝের কার্ড নেওয়া যায় তা সোনালি দাগে দেখাবে"
    override val fastAnimations = "দ্রুত অ্যানিমেশন"
    override val fastAnimationsDesc = "কার্ড চলাচল দ্রুত হবে"
    override val language = "ভাষা / Language"
    override val data = "তথ্য"
    override val dataDesc = "সব তথ্য শুধু এই ফোনেই থাকে। খেলতে ইন্টারনেট লাগে না।"
    override val deleteSavedGame = "সেভ করা খেলা মুছুন"
    override val deleteSavedGameConfirm = "অসমাপ্ত খেলাটি মুছে যাবে। আপনি কি নিশ্চিত?"
    override val clearHistory = "ইতিহাস ও পরিসংখ্যান মুছুন"
    override val clearHistoryConfirm = "সব খেলার ইতিহাস, স্কোরবোর্ড ও খেলোয়াড় প্রোফাইল মুছে যাবে। এটি আর ফেরানো যাবে না।"

    override val chooseMode = "খেলার ধরন বাছুন"
    override val chooseModeHint = "কীভাবে খেলবেন? সব ধরনে একই কার্ড, একই পয়েন্ট আর ৬০ পয়েন্টে জয়ের নিয়ম।"
    override val modeComputer = "কম্পিউটারের সঙ্গে খেলুন"
    override val modeComputerDesc = "একা খেলুন: আপনি + ১, ২ বা ৩ জন AI কম্পিউটার। সহজ, মাঝারি বা কঠিন।"
    override fun modeComputerDescCount(computers: Int) = "আপনি + ${num(computers)} জন AI কম্পিউটার। সহজ, মাঝারি বা কঠিন।"
    override val modeFriends = "বন্ধুদের সঙ্গে খেলুন"
    override val modeFriendsDesc = "একই ফোনে পালা করে খেলুন। প্রতি পালায় ফোন হাতবদল হবে, কেউ অন্যের কার্ড দেখবে না।"
    override val modeOnline = "অনলাইন / হটস্পট মাল্টিপ্লেয়ার"
    override val modeOnlineDesc = "প্রত্যেকে নিজের ফোনে খেলুন — ইন্টারনেটে দূরের বন্ধুদের সাথে, অথবা একই হটস্পট/Wi‑Fi-তে।"
    override fun sameRulesAllModes(target: Int) = "সব ধরনে একই নিয়ম: একই কার্ড বণ্টন, একই পয়েন্ট তালিকা, প্রথমে ${num(target)} পয়েন্টে জয়।"
    override val selectComputersHint = "কতজন কম্পিউটারের বিপক্ষে খেলবেন?"
    override fun youVsComputers(computers: Int) = "আপনি বনাম ${num(computers)} জন কম্পিউটার"
    override val computerSetupHint = "আপনার নাম লিখুন এবং কম্পিউটারের দক্ষতা বাছুন। কম্পিউটার নিজের কার্ড গোপন রাখে এবং মূল নিয়মেই খেলে।"
    override val friendsSetupHint = "প্রত্যেক খেলোয়াড়ের নাম লিখুন। বাংলা নামও লেখা যাবে। প্রতি পালায় ফোনটি পরের জনকে দিতে হবে।"
    override val yourName = "আপনার নাম"
    override val computerSeatNote = "AI খেলোয়াড় · ইন্টারনেট লাগে না"
    override val difficulty = "কম্পিউটারের দক্ষতা"
    override fun difficultyName(level: AiDifficulty) = when (level) {
        AiDifficulty.EASY -> "সহজ"
        AiDifficulty.MEDIUM -> "মাঝারি"
        AiDifficulty.HARD -> "কঠিন"
    }
    override fun difficultyDesc(level: AiDifficulty) = when (level) {
        AiDifficulty.EASY -> "সহজ: সাধারণ চাল দেয়। মিল পেলে কার্ড নেয়, তবে সবসময় সেরা চালটা খোঁজে না।"
        AiDifficulty.MEDIUM -> "মাঝারি: সবচেয়ে বেশি পয়েন্টের কার্ড নেয় এবং ভালো কার্ড অকারণে ফেলে না।"
        AiDifficulty.HARD -> "কঠিন: কোন কার্ড খেলা হয়ে গেছে মনে রাখে, প্রতিপক্ষের পয়েন্ট ও ঝুঁকি হিসাব করে, প্রতিপক্ষ ৬০-এর কাছে এলে আরও সাবধানে খেলে।"
    }

    override val onlineHowTitle = "কীভাবে খেলবেন"
    override val onlineSteps = listOf(
        "একটি ফোনে মোবাইল হটস্পট চালু করুন (অথবা সব ফোন একই Wi‑Fi রাউটারে যুক্ত করুন)।",
        "বাকি ফোনগুলো সেই হটস্পট/Wi‑Fi-তে যুক্ত করুন।",
        "একজন “খেলা তৈরি করুন” চাপুন, বাকিরা “খেলায় যোগ দিন” চাপুন।",
        "সবাই যোগ দিলে খেলা তৈরিকারী “খেলা শুরু করুন” চাপবেন।",
    )
    override val onlineNoInternet = "ইন্টারনেট ডাটা লাগে না — খেলা চলে ফোনগুলোর নিজেদের লোকাল নেটওয়ার্কে। প্রত্যেকে শুধু নিজের কার্ড দেখবে।"
    override val hostGame = "খেলা তৈরি করুন"
    override val hostGameDesc = "এই ফোনটি খেলা চালাবে, অন্যরা এতে যোগ দেবে"
    override val joinGame = "খেলায় যোগ দিন"
    override val joinGameDesc = "কাছের কোনো ফোনের তৈরি খেলায় যোগ দিন"
    override val hostIntro = "আপনার নাম লিখে “খেলা খুলুন” চাপুন। তারপর অন্যরা নিজেদের ফোন থেকে যোগ দিতে পারবে (২–৪ জন)।"
    override val openGame = "খেলা খুলুন"
    override val hostNetworkError = "খেলা খোলা যায়নি। হটস্পট বা Wi‑Fi চালু আছে কিনা দেখে আবার চেষ্টা করুন।"
    override val shareAddressTitle = "এই ফোনের ঠিকানা"
    override val noNetworkYet = "কোনো নেটওয়ার্ক পাওয়া যায়নি। হটস্পট চালু করুন বা Wi‑Fi-তে যুক্ত হোন।"
    override val autoFindHint = "সাধারণত অন্য ফোনে খেলাটি নিজে থেকেই দেখা যাবে। না দেখালে এই ঠিকানাটি লিখে যোগ দিতে বলুন।"
    override fun playersJoined(n: Int, max: Int) = "খেলোয়াড়: ${num(n)}/${num(max)}"
    override fun youSuffix(name: String) = "$name (আপনি)"
    override val waitingForPlayers = "অন্য খেলোয়াড়দের অপেক্ষায়…"
    override val needTwoPlayers = "অন্তত ২ জন খেলোয়াড় লাগবে"
    override val cancelHosting = "খেলা বন্ধ করুন"
    override val gamesNearby = "কাছাকাছি খেলা"
    override val searchingGames = "একই হটস্পট/Wi‑Fi-তে খেলা খোঁজা হচ্ছে…"
    override fun gameOf(host: String) = "$host-এর খেলা"
    override val join = "যোগ দিন"
    override val joinByAddress = "ঠিকানা দিয়ে যোগ দিন"
    override val joinByAddressHint = "খেলা তৈরিকারীর ফোনে দেখানো ঠিকানাটি লিখুন, যেমন 192.168.43.1"
    override val hostAddress = "ঠিকানা (IP)"
    override val connecting = "যুক্ত হচ্ছে…"
    override fun connectedTo(host: String) = "$host-এর খেলায় যুক্ত হয়েছেন"
    override val waitingForHostStart = "খেলা তৈরিকারী শুরু করার অপেক্ষায়…"
    override val joinFailed = "যুক্ত হওয়া যায়নি। দুই ফোন একই হটস্পট/Wi‑Fi-তে আছে কিনা এবং ঠিকানা ঠিক আছে কিনা দেখুন।"
    override val joinGameFull = "খেলাটি পূর্ণ (সর্বোচ্চ ৪ জন)।"
    override val joinGameStarted = "এই খেলাটি আগেই শুরু হয়ে গেছে।"
    override val joinWrongVersion = "দুই ফোনে অ্যাপের সংস্করণ আলাদা। দুটোতেই একই সংস্করণ ইনস্টল করুন।"
    override val waitingForHost = "খেলা তৈরিকারী পরের রাউন্ড শুরু করার অপেক্ষায়…"
    override val waitingForHostRematch = "খেলা তৈরিকারী আবার খেলা শুরু করলে আপনিও যুক্ত থাকবেন।"
    override fun remoteTurn(name: String) = "$name নিজের ফোনে খেলছেন…"
    override val sendingMove = "চাল পাঠানো হচ্ছে…"
    override fun playerLeft(name: String) = "$name খেলা ছেড়ে গেছেন — এখন তার জায়গায় কম্পিউটার খেলবে"
    override val moveRejected = "চালটি গ্রহণ করা যায়নি, আবার চেষ্টা করুন"
    override val leaveGame = "খেলা ছেড়ে দিন"
    override val leaveGameTitle = "খেলা ছেড়ে দেবেন?"
    override val leaveHostMessage = "আপনি খেলা তৈরিকারী। আপনি বেরিয়ে গেলে সবার জন্য খেলাটি শেষ হয়ে যাবে।"
    override val leaveClientMessage = "আপনি বেরিয়ে গেলে আপনার জায়গায় কম্পিউটার খেলবে। পরে আর এই খেলায় ফেরা যাবে না।"
    override val connectionEndedTitle = "সংযোগ বিচ্ছিন্ন"
    override val connectionEndedMessage = "খেলা তৈরিকারীর ফোনের সাথে সংযোগ নেই, অথবা তিনি খেলাটি বন্ধ করেছেন।"

    override val onlineFriendsMenu = "অনলাইনে বন্ধুদের সাথে"
    override fun onlineMenuStatus(invites: Int, requests: Int, onlineFriends: Int) = when {
        invites > 0 -> "${num(invites)}টি খেলার আমন্ত্রণ এসেছে!"
        requests > 0 -> "${num(requests)}টি নতুন ফ্রেন্ড রিকোয়েস্ট"
        onlineFriends > 0 -> "${num(onlineFriends)} জন বন্ধু এখন অনলাইনে"
        else -> "ইন্টারনেটে দূরের বন্ধুদের সাথে খেলুন"
    }
    override val internetPlayTitle = "ইন্টারনেটে বন্ধুদের সাথে"
    override val internetPlayDesc = "যে যেখানেই থাকুক — অ্যাকাউন্ট খুলে বন্ধু যোগ করুন, ইনভাইট দিয়ে একসাথে খেলুন"
    override val hotspotSectionTitle = "একই জায়গায়: হটস্পট / Wi‑Fi (ইন্টারনেট ছাড়া)"
    override val onlineNotReadyTitle = "অনলাইন সার্ভার এখনো যুক্ত হয়নি"
    override val onlineNotReadyText =
        "এই APK-তে ইন্টারনেট খেলার সার্ভার (Firebase) এখনো সেট করা হয়নি। সার্ভার যুক্ত করে নতুন APK বানালে এখানে অ্যাকাউন্ট, বন্ধু ও ইনভাইট চালু হবে। ততক্ষণ হটস্পটে খেলতে পারেন।"
    override val playOnHotspotInstead = "হটস্পট / Wi‑Fi-তে খেলুন"
    override val accountIntro = "নিজের ইউজারনেম দিয়ে অ্যাকাউন্ট খুলুন। বন্ধুরা এই ইউজারনেম দিয়ে আপনাকে খুঁজে ফ্রেন্ড রিকোয়েস্ট পাঠাতে পারবে।"
    override val login = "লগইন"
    override val createAccount = "নতুন অ্যাকাউন্ট"
    override val username = "ইউজারনেম"
    override fun usernameRules(min: Int, max: Int) = "ইংরেজি ছোট হাতের অক্ষর, সংখ্যা ও _ — ${num(min)}–${num(max)} অক্ষর, প্রথমে অক্ষর। পরে বদলানো যাবে না।"
    override val displayName = "আপনার নাম (সবাই যা দেখবে)"
    override val displayNameHint = "বাংলাতেও লেখা যাবে, পরে বদলানো যাবে"
    override val password = "পাসওয়ার্ড"
    override fun passwordRules(min: Int) = "অন্তত ${num(min)} অক্ষর"
    override val rememberPasswordNote = "পাসওয়ার্ডটি মনে রাখুন বা লিখে রাখুন — ভুলে গেলে ফেরত আনার ব্যবস্থা নেই।"
    override fun usernameTooShort(min: Int) = "ইউজারনেম অন্তত ${num(min)} অক্ষরের হতে হবে।"
    override fun usernameTooLong(max: Int) = "ইউজারনেম সর্বোচ্চ ${num(max)} অক্ষরের হতে পারে।"
    override val usernameMustStartWithLetter = "ইউজারনেম ইংরেজি অক্ষর (a–z) দিয়ে শুরু করতে হবে।"
    override val usernameAllowedChars = "ইউজারনেমে শুধু ইংরেজি ছোট হাতের অক্ষর, সংখ্যা আর _ ব্যবহার করা যাবে।"
    override val usernameTaken = "এই ইউজারনেমটি আগেই অন্য কেউ নিয়েছে। অন্য একটি চেষ্টা করুন।"
    override fun passwordTooShort(min: Int) = "পাসওয়ার্ড অন্তত ${num(min)} অক্ষরের হতে হবে।"
    override val wrongLogin = "ইউজারনেম বা পাসওয়ার্ড ভুল।"
    override val noInternet = "ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। ডাটা বা Wi‑Fi চালু করে আবার চেষ্টা করুন।"
    override val tooManyTries = "অনেকবার চেষ্টা হয়েছে। কিছুক্ষণ পরে আবার চেষ্টা করুন।"
    override val serverRulesProblem = "অনলাইন সার্ভার অনুমতি দিচ্ছে না — Firebase-এ Database Rules ঠিকমতো বসানো হয়নি।"
    override val somethingWentWrong = "কিছু একটা সমস্যা হয়েছে। আবার চেষ্টা করুন।"
    override val signOut = "লগ আউট"
    override val signOutConfirm = "লগ আউট করবেন? আবার খেলতে ইউজারনেম ও পাসওয়ার্ড দিয়ে লগইন করতে হবে।"
    override fun gamesPlayedShort(n: Int) = "খেলা ${num(n)}"
    override fun gamesWonShort(n: Int) = "জয় ${num(n)}"
    override fun friendCount(n: Int) = "বন্ধু ${num(n)}"
    override fun shareUsernameHint(username: String) = "বন্ধুদের আপনার ইউজারনেম @$username জানিয়ে দিন — তারা খুঁজে রিকোয়েস্ট পাঠাতে পারবে।"
    override val invitesTitle = "খেলার আমন্ত্রণ"
    override fun invitedYouAt(time: String) = "আপনাকে খেলতে ডেকেছেন · $time"
    override val createOnlineGame = "নতুন খেলা তৈরি করুন"
    override val createOnlineGameDesc = "খেলা খুলে বন্ধুদের ইনভাইট পাঠান (২–৪ জন)"
    override val friendsTitle = "বন্ধুরা"
    override fun friendsSummary(online: Int, total: Int) =
        if (total == 0) "ইউজারনেম দিয়ে খুঁজে বন্ধু যোগ করুন" else "${num(total)} জন বন্ধু · ${num(online)} জন অনলাইনে"
    override fun newRequests(n: Int) = "${num(n)}টি নতুন ফ্রেন্ড রিকোয়েস্ট"
    override val onlineFriendsTitle = "এখন অনলাইনে"
    override val noFriendsYet = "এখনো কোনো বন্ধু নেই। “খুঁজুন” থেকে বন্ধুর ইউজারনেম লিখে রিকোয়েস্ট পাঠান।"
    override val noFriendsOnline = "এই মুহূর্তে কোনো বন্ধু অনলাইনে নেই।"
    override val howInternetWorks = "ইন্টারনেট খেলায় খেলা তৈরিকারীর ফোন নিয়ম মেনে খেলা চালায়, আর প্রত্যেকে শুধু নিজের কার্ড দেখে — হটস্পট খেলার মতোই। সামান্য ইন্টারনেট ডাটা খরচ হয়।"
    override val onlineNow = "অনলাইনে"
    override val onlinePlaying = "অনলাইনে · খেলায় আছেন"
    override val offlineNow = "অফলাইন"
    override fun lastSeenAt(time: String) = "শেষ দেখা: $time"
    override fun friendsTab(n: Int) = "বন্ধু (${num(n)})"
    override fun requestsTab(n: Int) = if (n > 0) "রিকোয়েস্ট (${num(n)})" else "রিকোয়েস্ট"
    override val searchTab = "খুঁজুন"
    override val findFriends = "বন্ধু খুঁজুন"
    override val incomingRequestsTitle = "আপনার কাছে আসা রিকোয়েস্ট"
    override val noIncomingRequests = "নতুন কোনো রিকোয়েস্ট নেই।"
    override val sentRequestsTitle = "আপনার পাঠানো রিকোয়েস্ট"
    override val noSentRequests = "অপেক্ষমাণ কোনো রিকোয়েস্ট নেই।"
    override val wantsToBeFriends = "বন্ধু হতে চান"
    override val waitingForAnswer = "উত্তরের অপেক্ষায়"
    override val accept = "গ্রহণ করুন"
    override val decline = "বাতিল"
    override val searchByUsername = "ইউজারনেম লিখে খুঁজুন"
    override val searchHint = "যেমন: rahim_01 — প্রথম কয়েকটা অক্ষর লিখলেও হবে"
    override val searching = "খোঁজা হচ্ছে…"
    override val searchFailed = "খোঁজা যায়নি। ইন্টারনেট সংযোগ দেখুন।"
    override val tryAgain = "আবার চেষ্টা করুন"
    override fun noUserFound(query: String) = "“$query” নামে কাউকে পাওয়া যায়নি।"
    override val thisIsYou = "এটা আপনি"
    override val alreadyFriends = "আপনার বন্ধু"
    override val requestSent = "রিকোয়েস্ট পাঠানো হয়েছে"
    override val addFriend = "রিকোয়েস্ট পাঠান"
    override val acceptRequest = "ফ্রেন্ড রিকোয়েস্ট গ্রহণ করুন"
    override val cancelRequest = "রিকোয়েস্ট ফিরিয়ে নিন"
    override val removeFriend = "বন্ধু তালিকা থেকে সরান"
    override fun removeFriendConfirm(name: String) = "$name-কে বন্ধু তালিকা থেকে সরাবেন? পরে আবার রিকোয়েস্ট পাঠাতে পারবেন।"
    override val profileTitle = "প্রোফাইল"
    override val profileNotFound = "এই প্রোফাইলটি পাওয়া যায়নি।"
    override fun memberSince(date: String) = "যোগ দিয়েছেন: $date"
    override val statPlayed = "খেলা"
    override val statWon = "জয়"
    override val statWinRate = "জয়ের হার"
    override val save = "সংরক্ষণ করুন"
    override val savedLabel = "সংরক্ষণ হয়েছে ✓"
    override val usernameCannotChange = "ইউজারনেম বদলানো যায় না, তবে নাম যেকোনো সময় বদলাতে পারবেন।"
    override val creatingRoom = "খেলা তৈরি হচ্ছে…"
    override val createRoomFailed = "খেলা তৈরি করা যায়নি। ইন্টারনেট সংযোগ দেখে আবার চেষ্টা করুন।"
    override val inviteFriendsTitle = "বন্ধুদের ইনভাইট করুন"
    override val inviteFriendsHint = "সবুজ বিন্দু মানে বন্ধুটি এখন অ্যাপে আছেন। ইনভাইট পেলে তার ফোনে বার্তা আসবে, “যোগ দিন” চাপলেই এই খেলায় চলে আসবেন।"
    override val inviteFailed = "ইনভাইট পাঠানো যায়নি। আবার চেষ্টা করুন।"
    override val invite = "ইনভাইট"
    override val inviteAgain = "পাঠানো হয়েছে"
    override val inviteSent = "ইনভাইট পাঠানো হয়েছে — অপেক্ষা করুন"
    override val joinedRoom = "খেলায় যোগ দিয়েছেন ✓"
    override val waitingForFriends = "বন্ধুদের যোগ দেওয়ার অপেক্ষায়…"
    override val joinOnlineGame = "অনলাইন খেলায় যোগ"
    override val roomGone = "এই খেলাটি আর নেই — খেলা তৈরিকারী হয়তো বন্ধ করে দিয়েছেন।"
    override val notInvited = "এই খেলায় যোগ দেওয়ার ইনভাইট নেই বা সেটি বাতিল হয়েছে।"
    override val signInFirst = "আগে অনলাইন অ্যাকাউন্টে লগইন করুন।"
    override val inviteDialogTitle = "খেলার আমন্ত্রণ!"
    override fun inviteDialogText(name: String, username: String) =
        "$name" + (if (username.isNotEmpty()) " (@$username)" else "") + " আপনাকে ফুটাফুটি তাশ খেলতে ডাকছেন। এখনই যোগ দেবেন?"
    override val notNow = "এখন না"

    override fun versionLabel(version: String) = "সংস্করণ ${digits(version)}"
    override val appNameLabel = "অ্যাপের নাম"
    override val developedBy = "ডেভেলপার"
    override val contact = "যোগাযোগ"
    override val builtWith = "প্রযুক্তি"
    override val copyrightLabel = "কপিরাইট"
    override val aboutGameTitle = "ফুটাফুটি তাশ সম্পর্কে"
    override val aboutGameText =
        "ফুটাফুটি তাশ বাংলার একটি ঐতিহ্যবাহী তাসের খেলা। মাঝের খোলা কার্ডের সাথে একই মান ও রঙ মিলিয়ে কার্ড সংগ্রহ করুন, " +
            "লাল কার্ড জমিয়ে ভাগের বেশি পয়েন্ট তুলুন আর সবার আগে ৬০ পয়েন্টে পৌঁছান। একই ফোনে, হটস্পটে, ইন্টারনেটে বন্ধুদের সাথে " +
            "অথবা কম্পিউটারের বিপক্ষে খেলা যায়।"
}

// =================================================================================================
// English
// =================================================================================================

object EnglishStrings : AppStrings() {
    override val locale: Locale = Locale.ENGLISH
    override val bengaliDigits = false

    override val back = "Back"
    override val cancel = "Cancel"
    override val close = "Close"
    override val delete = "Delete"
    override val menu = "Menu"
    override val mainMenu = "Main menu"
    override val details = "Details"

    override val splashTagline = "The traditional Bengali card game"
    override val menuSubtitle = "Traditional Bengali card game"
    override val continueGame = "Continue game"
    override fun savedGameLine(round: Int, names: String) = "Round $round · $names"
    override val newGame = "New game"
    override val twoPlayerGame = "2-player game"
    override val threePlayerGame = "3-player game"
    override val fourPlayerGame = "4-player game"
    override fun cardsEachLine(cards: Int) = "$cards cards each"
    override val gameHistory = "Game history"
    override val scoreboard = "Scoreboard"
    override val settings = "Settings"
    override val about = "About app"

    override val selectPlayers = "Choose players"
    override val selectPlayersHint = "How many friends will play? Everyone takes turns on the same phone."
    override fun nPlayerGame(n: Int) = "$n-player game"
    override fun centerAndPileLine(center: Int, pile: Int) = "$center face-up in the center, $pile in the draw pile"
    override fun playerSetupTitle(n: Int) = "Player names ($n players)"
    override val previousPlayers = "Previous players"
    override fun seatLabel(n: Int) = "Player $n"
    override val playerName = "Name"
    override val nameEmpty = "Enter a name"
    override fun nameTooLong(max: Int) = "A name can have at most $max characters"
    override val nameDuplicate = "This name is already used"
    override val quickRulesTitle = "Rules in short"
    override fun quickRules(cards: Int, target: Int) =
        "Everyone gets $cards cards and 4 cards lie face-up in the center. Play one card — you collect center cards of the same rank AND colour (red takes red, black takes black; all four if your card completes them). " +
            "Then turn over the top card of the pile — if it matches you collect that too, otherwise it stays in the center. Only points above your share count each round; first to $target in total wins."
    override val startGame = "Start game"
    override val unfinishedGameTitle = "Unfinished game"
    override val unfinishedGameMessage = "You have a saved unfinished game. Starting a new game will replace it."
    override val startNew = "Start new"
    override fun defaultPlayerName(n: Int) = "Player $n"

    override fun roundLabel(n: Int) = "Round $n"
    override val tieBreakRound = "Tie-break"
    override fun targetLabel(target: Int) = "Target: $target points"
    override val undo = "Undo"
    override val sound = "Sound"
    override val scoreShort = "Score"
    override val collectedShort = "Taken"
    override val thinking = "Thinking…"
    override fun seatSummary(cards: Int, points: Int, quota: Int) = "Taken $cards · $points/$quota"
    override fun roundPointsShort(points: Int, quota: Int) = "This round $points/$quota"
    override val drawPile = "Draw pile"
    override val dealing = "Dealing cards…"
    override fun dealingBy(dealer: String) = "$dealer is dealing…"
    override fun cutBanner(dealer: String) = "$dealer cut the deck"
    override fun cutTitle(dealer: String) = "$dealer cut the deck — top card"
    override fun cutExplain(card: String) = "$card is shown to everyone and placed at the very bottom of the draw pile, so it will be the last card turned over this round."
    override fun lastCardIs(card: String) = "Last card: $card (tap to view)"
    override val cutPreviewTitle = "Last card of the draw pile"
    override val cutPreviewHint = "This card was shown to everyone at the cut and will be turned over last. Closes in 3 seconds, or tap."
    override fun computerThinking(name: String) = "$name is thinking…"
    override fun turnOf(name: String) = "$name's turn"
    override fun yourTurn(name: String) = "$name, your turn — pick a card to play"
    override val tableEmpty = "The center is empty"
    override fun captureMessage(name: String, cards: Int, points: Int) =
        "$name took $cards cards" + if (points > 0) " · +$points pts" else ""
    override fun drawCaptureMessage(name: String, cards: Int, points: Int) =
        "The drawn card matched! $name took $cards more cards" + if (points > 0) " · +$points pts" else ""
    override val notYourTurn = "It's not your turn"
    override val pleaseWait = "Please wait…"
    override val selectCardFirst = "Select a card first"
    override val play = "Play"
    override fun passPhoneTo(name: String) = "Pass the phone to $name"
    override val handoffHint = "Make sure nobody else can see the screen, then tap the button below."
    override fun showMyCards(name: String) = "I'm $name — show my cards"
    override val undoLastMove = "Undo last move"
    override val paused = "Game paused"
    override val resume = "Resume"
    override val rules = "How to play"
    override val saveAndExit = "Save and go to main menu"
    override val restartGame = "Restart game"
    override val restartConfirm = "All scores will reset to zero and new cards will be dealt. Are you sure?"
    override val restart = "Restart"
    override val noSavedGame = "No saved game was found."
    override val scoreSheet = "Score sheet"
    override val roundShort = "Rd"
    override val noRoundsYet = "No rounds finished yet"
    override val nowShort = "Now"
    override val total = "Total"

    override val rulesList = listOf(
        "2, 3 or 4 players use a standard 52-card deck.",
        "With 2 players everyone gets 12 cards, with 3 players 8 cards, with 4 players 6 cards.",
        "The dealer first cuts the deck. The card on top after the cut is shown to everyone and placed at the very bottom of the draw pile — so everyone knows the last card of the pile.",
        "After dealing, 4 cards are placed face-up in the center; the rest form the draw pile.",
        "Players take turns and play exactly one card each turn.",
        "The played card collects center cards of the same rank AND the same colour — red takes red, black takes black. A red 7 takes a red 7 but not a black 7.",
        "But if one card brings all four cards of a rank together (three were in the center), it takes all four whatever their colour.",
        "If nothing matches, the played card stays face-up in the center.",
        "After every play the player must turn over the top card of the draw pile — even after collecting. The drawn card never goes into the hand: by the same rule it collects matching center cards for the player, or stays face-up in the center.",
        "The round ends when the draw pile is empty and nobody has cards left.",
        "At the end of a round only the points above your share are added to your total: above 90 with 2 players, above 60 with 3, above 45 with 4. Below that, nothing is added.",
        "The first player to reach 60 points wins. If several pass 60 in the same round, the highest total wins; if they are tied, another round is played.",
        "The last move can be undone until the next player acts (not in hotspot games).",
    )
    override val scoringTitle = "Scoring"
    override fun points(points: Int) = if (points == 1) "1 point" else "$points points"
    override fun pointsEach(points: Int) = "$points points each"
    override val blackFacesNote = "Black J, Q, K = 0 points"
    override val numberCardsNote = "Black 2 to 10 = 0 points. The whole deck is worth 180 points."
    override val leftoverNote = "Cards left in the center when a round ends score nothing."

    override fun roundOverTitle(n: Int) = "Round $n finished"
    override fun roundOverSubtitle(quota: Int, target: Int) = "Only points above $quota were added to the totals this round. $target in total wins."
    override fun collectedVsQuota(points: Int, quota: Int) = "Collected $points points (share $quota)"
    override val redNumberPoints = "Red 2–10: points = the number on the card"
    override val quotaTitle = "Round score"
    override val quotaNote = "At the end of a round only the points above your share count: above 90 with 2 players, 60 with 3, 45 with 4. E.g. with 2 players 110 gives +20, 80 gives 0."
    override fun leftoverCards(n: Int) = "$n cards were left in the center (no points)"
    override val tieBreakExplain = "Two or more players are tied for the lead with 60 or more, so another round will decide the winner."
    override val nextRound = "Next round"
    override val progressSaved = "Progress saved automatically"
    override fun collectedCount(n: Int) = "$n cards collected"
    override fun totalOf(total: Int) = "Total $total"
    override val noPointCards = "No point cards this round"
    override val congratulations = "Congratulations!"
    override fun winnerIs(name: String) = "$name wins!"
    override fun winnerDetail(score: Int, rounds: Int) = "$score points · $rounds rounds"
    override val finalStandings = "Final standings"
    override fun pointsShort(points: Int) = "$points pts"
    override val rematch = "Rematch"
    override val savedToHistory = "Result saved to game history"

    override val noHistory = "No finished games yet. Finished games will appear here."
    override fun historyCount(n: Int) = if (n == 1) "1 game" else "$n games"
    override fun wonBy(name: String) = "Winner: $name"
    override fun historyMeta(players: Int, rounds: Int) = "$players players · $rounds rounds"
    override val deleteGameTitle = "Delete this game?"
    override val deleteGameMessage = "This game will be removed from history and statistics."

    override val noStats = "No statistics yet. Finish a game to build the scoreboard."
    override val leaderboard = "Leaderboard"
    override val overallStats = "Overall statistics"
    override val gamesPlayed = "Games"
    override val roundsPlayed = "Rounds"
    override val bestRound = "Best round"
    override fun bestRoundBy(name: String, score: Int) = "Highest round score: $score by $name"
    override fun winsShort(n: Int) = "W $n"
    override fun lossesShort(n: Int) = "L $n"
    override fun gamesShort(n: Int) = "G $n"
    override val winRate = "Win rate"
    override val playerProfile = "Player profile"
    override fun playingSince(date: String) = "Playing since $date"
    override val noGamesForPlayer = "This player has no finished games yet."
    override val statistics = "Statistics"
    override val wins = "Wins"
    override val losses = "Losses"
    override val totalPoints = "Total points"
    override val avgPerRound = "Avg/round"
    override val bestFinal = "Best total"
    override val bestStreak = "Best streak"
    override fun currentStreak(n: Int) = "Current winning streak: $n"
    override val recentGames = "Recent games"
    override fun versus(names: String) = "vs $names"
    override val win = "Win"
    override val loss = "Loss"

    override val soundAndFeel = "Sound & vibration"
    override val soundEffects = "Sound effects"
    override val soundEffectsDesc = "Card play, draw and win sounds"
    override val vibration = "Vibration"
    override val vibrationDesc = "Vibrate on captures and invalid taps"
    override val gameplay = "Gameplay"
    override val matchHints = "Match hints"
    override val matchHintsDesc = "Outline the cards in your hand that can collect from the center"
    override val fastAnimations = "Fast animations"
    override val fastAnimationsDesc = "Cards move faster"
    override val language = "Language / ভাষা"
    override val data = "Data"
    override val dataDesc = "Everything is stored only on this phone. No internet is needed to play."
    override val deleteSavedGame = "Delete saved game"
    override val deleteSavedGameConfirm = "The unfinished game will be deleted. Are you sure?"
    override val clearHistory = "Clear history & statistics"
    override val clearHistoryConfirm = "All game history, the scoreboard and player profiles will be deleted. This cannot be undone."

    override val chooseMode = "Choose how to play"
    override val chooseModeHint = "How do you want to play? Every mode uses the same cards, the same points and the 60-point goal."
    override val modeComputer = "Play with Computer"
    override val modeComputerDesc = "Play alone: you + 1, 2 or 3 AI players. Easy, Medium or Hard."
    override fun modeComputerDescCount(computers: Int) = "You + $computers AI player${if (computers == 1) "" else "s"}. Easy, Medium or Hard."
    override val modeFriends = "Play with Friends"
    override val modeFriendsDesc = "Take turns on the same phone. The phone is passed on each turn, so nobody sees another hand."
    override val modeOnline = "Online / Hotspot Multiplayer"
    override val modeOnlineDesc = "Everyone plays on their own phone — with friends anywhere over the internet, or on the same hotspot / Wi‑Fi."
    override fun sameRulesAllModes(target: Int) = "Same rules in every mode: same deal, same scoring table, first to $target points wins."
    override val selectComputersHint = "How many computer opponents?"
    override fun youVsComputers(computers: Int) = "You vs $computers computer${if (computers == 1) "" else "s"}"
    override val computerSetupHint = "Enter your name and pick how strong the computer plays. Computers keep their cards secret and follow the same rules."
    override val friendsSetupHint = "Enter each player's name. Bengali names are welcome. Pass the phone to the next player on each turn."
    override val yourName = "Your name"
    override val computerSeatNote = "AI player · works offline"
    override val difficulty = "Computer difficulty"
    override fun difficultyName(level: AiDifficulty) = when (level) {
        AiDifficulty.EASY -> "Easy"
        AiDifficulty.MEDIUM -> "Medium"
        AiDifficulty.HARD -> "Hard"
    }
    override fun difficultyDesc(level: AiDifficulty) = when (level) {
        AiDifficulty.EASY -> "Easy: simple moves. Takes a match when it sees one, but not always the best one."
        AiDifficulty.MEDIUM -> "Medium: takes the most valuable capture and never throws away good cards for no reason."
        AiDifficulty.HARD -> "Hard: remembers played cards, weighs opponents' points and risks, and plays extra carefully when someone nears 60."
    }

    override val onlineHowTitle = "How it works"
    override val onlineSteps = listOf(
        "Turn on the mobile hotspot on one phone (or connect all phones to the same Wi‑Fi router).",
        "Connect the other phones to that hotspot / Wi‑Fi.",
        "One player taps “Host a game”, the others tap “Join a game”.",
        "When everyone has joined, the host taps “Start game”.",
    )
    override val onlineNoInternet = "No internet data is used — the game runs over the phones' own local network. Everyone sees only their own cards."
    override val hostGame = "Host a game"
    override val hostGameDesc = "This phone runs the game; the others join it"
    override val joinGame = "Join a game"
    override val joinGameDesc = "Join a game hosted by a phone nearby"
    override val hostIntro = "Enter your name and tap “Open game”. Then the others can join from their phones (2–4 players)."
    override val openGame = "Open game"
    override val hostNetworkError = "Could not open the game. Check that the hotspot or Wi‑Fi is on, then try again."
    override val shareAddressTitle = "This phone's address"
    override val noNetworkYet = "No network found. Turn on the hotspot or connect to Wi‑Fi."
    override val autoFindHint = "Usually the game appears on the other phones by itself. If not, ask them to type this address."
    override fun playersJoined(n: Int, max: Int) = "Players: $n/$max"
    override fun youSuffix(name: String) = "$name (you)"
    override val waitingForPlayers = "Waiting for other players…"
    override val needTwoPlayers = "At least 2 players are needed"
    override val cancelHosting = "Close game"
    override val gamesNearby = "Games nearby"
    override val searchingGames = "Looking for games on this hotspot / Wi‑Fi…"
    override fun gameOf(host: String) = "$host's game"
    override val join = "Join"
    override val joinByAddress = "Join by address"
    override val joinByAddressHint = "Type the address shown on the host's phone, e.g. 192.168.43.1"
    override val hostAddress = "Address (IP)"
    override val connecting = "Connecting…"
    override fun connectedTo(host: String) = "Joined $host's game"
    override val waitingForHostStart = "Waiting for the host to start…"
    override val joinFailed = "Could not connect. Check that both phones are on the same hotspot / Wi‑Fi and the address is right."
    override val joinGameFull = "That game is full (4 players maximum)."
    override val joinGameStarted = "That game has already started."
    override val joinWrongVersion = "The two phones have different app versions. Install the same version on both."
    override val waitingForHost = "Waiting for the host to start the next round…"
    override val waitingForHostRematch = "If the host starts a rematch, you will be dealt in automatically."
    override fun remoteTurn(name: String) = "$name is playing on their phone…"
    override val sendingMove = "Sending your move…"
    override fun playerLeft(name: String) = "$name left the game — the computer plays for them now"
    override val moveRejected = "That move was not accepted, please try again"
    override val leaveGame = "Leave game"
    override val leaveGameTitle = "Leave the game?"
    override val leaveHostMessage = "You are the host. If you leave, the game ends for everyone."
    override val leaveClientMessage = "If you leave, the computer takes your seat. You cannot rejoin this game."
    override val connectionEndedTitle = "Connection lost"
    override val connectionEndedMessage = "The connection to the host's phone was lost, or the host closed the game."

    override val onlineFriendsMenu = "Play online with friends"
    override fun onlineMenuStatus(invites: Int, requests: Int, onlineFriends: Int) = when {
        invites > 0 -> if (invites == 1) "You have a game invite!" else "You have $invites game invites!"
        requests > 0 -> if (requests == 1) "1 new friend request" else "$requests new friend requests"
        onlineFriends > 0 -> if (onlineFriends == 1) "1 friend online now" else "$onlineFriends friends online now"
        else -> "Play over the internet, wherever your friends are"
    }
    override val internetPlayTitle = "Play with friends over the internet"
    override val internetPlayDesc = "Wherever everyone is — make an account, add friends and invite them to a game"
    override val hotspotSectionTitle = "Same place: hotspot / Wi‑Fi (no internet)"
    override val onlineNotReadyTitle = "Online server not connected yet"
    override val onlineNotReadyText =
        "This APK was built without the internet game server (Firebase). Once the server is added and a new APK is built, accounts, friends and invites appear here. Meanwhile you can play over a hotspot."
    override val playOnHotspotInstead = "Play over hotspot / Wi‑Fi"
    override val accountIntro = "Create an account with your own username. Friends find you by this username and send you a friend request."
    override val login = "Log in"
    override val createAccount = "New account"
    override val username = "Username"
    override fun usernameRules(min: Int, max: Int) = "Lower-case English letters, digits and _ — $min–$max characters, starting with a letter. It can't be changed later."
    override val displayName = "Your name (what everyone sees)"
    override val displayNameHint = "Bengali is fine too; you can change it later"
    override val password = "Password"
    override fun passwordRules(min: Int) = "At least $min characters"
    override val rememberPasswordNote = "Remember or write down your password — there is no way to recover it."
    override fun usernameTooShort(min: Int) = "The username needs at least $min characters."
    override fun usernameTooLong(max: Int) = "The username can have at most $max characters."
    override val usernameMustStartWithLetter = "The username must start with an English letter (a–z)."
    override val usernameAllowedChars = "Only lower-case English letters, digits and _ are allowed in a username."
    override val usernameTaken = "Someone already has this username. Please try another one."
    override fun passwordTooShort(min: Int) = "The password needs at least $min characters."
    override val wrongLogin = "Wrong username or password."
    override val noInternet = "No internet connection. Turn on mobile data or Wi‑Fi and try again."
    override val tooManyTries = "Too many attempts. Please wait a little and try again."
    override val serverRulesProblem = "The online server refused access — the Database Rules were not set up in Firebase."
    override val somethingWentWrong = "Something went wrong. Please try again."
    override val signOut = "Log out"
    override val signOutConfirm = "Log out? You'll need your username and password to log in again."
    override fun gamesPlayedShort(n: Int) = "Games $n"
    override fun gamesWonShort(n: Int) = "Wins $n"
    override fun friendCount(n: Int) = "Friends $n"
    override fun shareUsernameHint(username: String) = "Tell your friends your username @$username so they can find you and send a request."
    override val invitesTitle = "Game invites"
    override fun invitedYouAt(time: String) = "Invited you to play · $time"
    override val createOnlineGame = "Create a game"
    override val createOnlineGameDesc = "Open a game and invite friends (2–4 players)"
    override val friendsTitle = "Friends"
    override fun friendsSummary(online: Int, total: Int) =
        if (total == 0) "Find friends by their username" else "$total friends · $online online"
    override fun newRequests(n: Int) = if (n == 1) "1 new friend request" else "$n new friend requests"
    override val onlineFriendsTitle = "Online now"
    override val noFriendsYet = "No friends yet. Use “Search” to look up a friend's username and send a request."
    override val noFriendsOnline = "None of your friends are online right now."
    override val howInternetWorks = "In internet games the host's phone runs the rules and everyone sees only their own cards — just like hotspot games. It uses a little mobile data."
    override val onlineNow = "Online"
    override val onlinePlaying = "Online · in a game"
    override val offlineNow = "Offline"
    override fun lastSeenAt(time: String) = "Last seen: $time"
    override fun friendsTab(n: Int) = "Friends ($n)"
    override fun requestsTab(n: Int) = if (n > 0) "Requests ($n)" else "Requests"
    override val searchTab = "Search"
    override val findFriends = "Find friends"
    override val incomingRequestsTitle = "Requests to you"
    override val noIncomingRequests = "No new requests."
    override val sentRequestsTitle = "Requests you sent"
    override val noSentRequests = "No pending requests."
    override val wantsToBeFriends = "Wants to be friends"
    override val waitingForAnswer = "Waiting for an answer"
    override val accept = "Accept"
    override val decline = "Decline"
    override val searchByUsername = "Search by username"
    override val searchHint = "For example rahim_01 — the first few letters are enough"
    override val searching = "Searching…"
    override val searchFailed = "Search failed. Check the internet connection."
    override val tryAgain = "Try again"
    override fun noUserFound(query: String) = "Nobody found with “$query”."
    override val thisIsYou = "That's you"
    override val alreadyFriends = "Your friend"
    override val requestSent = "Request sent"
    override val addFriend = "Add friend"
    override val acceptRequest = "Accept friend request"
    override val cancelRequest = "Take back the request"
    override val removeFriend = "Remove friend"
    override fun removeFriendConfirm(name: String) = "Remove $name from your friends? You can send a request again later."
    override val profileTitle = "Profile"
    override val profileNotFound = "This profile could not be found."
    override fun memberSince(date: String) = "Joined: $date"
    override val statPlayed = "Games"
    override val statWon = "Wins"
    override val statWinRate = "Win rate"
    override val save = "Save"
    override val savedLabel = "Saved ✓"
    override val usernameCannotChange = "The username can't be changed, but you can change your name any time."
    override val creatingRoom = "Creating the game…"
    override val createRoomFailed = "Could not create the game. Check the internet connection and try again."
    override val inviteFriendsTitle = "Invite friends"
    override val inviteFriendsHint = "A green dot means the friend has the app open. They get a message and join this game by tapping “Join”."
    override val inviteFailed = "Could not send the invite. Please try again."
    override val invite = "Invite"
    override val inviteAgain = "Sent"
    override val inviteSent = "Invite sent — waiting"
    override val joinedRoom = "Joined the game ✓"
    override val waitingForFriends = "Waiting for friends to join…"
    override val joinOnlineGame = "Join online game"
    override val roomGone = "This game is no longer available — the host may have closed it."
    override val notInvited = "You don't have an invite for this game, or it was withdrawn."
    override val signInFirst = "Please log in to your online account first."
    override val inviteDialogTitle = "Game invite!"
    override fun inviteDialogText(name: String, username: String) =
        name + (if (username.isNotEmpty()) " (@$username)" else "") + " invites you to play Futafuti Tash. Join now?"
    override val notNow = "Not now"

    override fun versionLabel(version: String) = "Version $version"
    override val appNameLabel = "App name"
    override val developedBy = "Developed by"
    override val contact = "Contact"
    override val builtWith = "Built with"
    override val copyrightLabel = "Copyright"
    override val aboutGameTitle = "About ফুটাফুটি তাশ"
    override val aboutGameText =
        "ফুটাফুটি তাশ (Futafuti Tash) is a traditional Bengali card game. Match the rank and colour of the face-up center cards to collect them, " +
            "gather red cards to score above your share, and be the first to reach 60 points. Play on one phone, over a hotspot, " +
            "with friends over the internet, or against the computer."
}
