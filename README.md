# ফুটাফুটি তাশ (Futafuti Tash) — by LukMan

A complete Bengali card game (ফুটাফুটি তাশ) for Android 8.0+, written in Kotlin with Jetpack Compose.

- **Developed by:** LukMan LuMan · **Contact:** 01771848594
- Copyright © 2026 LukMan. All Rights Reserved.

---

## 1. How to get the APK

### Option A: You have a computer (Windows / Mac / Linux)
1. Install **Android Studio** (free): https://developer.android.com/studio
2. Unzip `LukManKatakati.zip`.
3. Android Studio → **Open** → choose the `LukManKatakati` folder.
4. Wait until "Gradle sync" finishes (the first time it downloads libraries, so it needs internet).
5. Plug in your phone (USB debugging on) and press ▶ **Run**, **or** use
   **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
   The APK is saved at `app/build/outputs/apk/debug/app-debug.apk`.

### Option B: You only have a phone (free, uses GitHub's cloud computers)
1. Create a free account at https://github.com and tap **New repository** (any name, e.g. `katakati`).
2. In the new repository tap **Add file → Create new file**.
   - File name: `.github/workflows/build-from-zip.yml`
   - Content: copy everything from `phone-build/build-from-zip.yml` (inside the zip).
   - Tap **Commit changes**.
3. Tap **Add file → Upload files** and upload `LukManKatakati.zip` itself (no need to unzip). Commit.
4. Open the **Actions** tab. Wait about 5–8 minutes for the green tick ✅.
5. Open the finished run → **Artifacts** → download **LukMan-Katakati-APK**.
   It downloads as a small zip. Open it and tap `app-debug.apk` to install
   (allow "Install unknown apps" for your browser/file manager when asked).

If the run shows a red ❌, open it and copy the error lines; they explain what failed.

---

## 2. Game rules (implemented exactly)

| Players | Cards each | Center (face-up) | Draw pile |
|---|---|---|---|
| 2 | 12 | 4 | 24 |
| 3 | 8 | 4 | 24 |
| 4 | 6 | 4 | 24 |

0. Before dealing, the dealer cuts the deck. The card on top after the cut is **shown to everyone and placed at the
   very bottom of the draw pile** (it is drawn last). The table shows it next to the draw pile all round.
1. Players take turns and play exactly one card.
2. If the card matches the rank of one or more center cards, the player collects **all** center cards of that rank **plus the played card**.
3. Otherwise the played card stays face-up in the center.
4. After every play the player **must** turn over the top card of the draw pile (as long as it has cards), even after collecting.
   The drawn card **never goes into the hand**: if it matches the rank of one or more center cards, the player collects
   all of them **plus the drawn card** (they count for that player's points); otherwise it stays face-up in the center.
5. So every turn uses one card from the hand and one from the pile; with 2/3/4 players both run out together, which ends the round.
6. Round points are added to each player's total. First to **60** wins.

**Collecting:** a card takes center cards of the same rank **and the same colour** (red takes red, black takes black).
If one card brings all four cards of a rank together (three were in the center), it takes all four whatever the colour.
The turned-over draw card follows the same rule.

**Scoring:** red 2–10 = the number on the card · red J/Q/K = 10 each · A♥ = 1 · A♦ = 1 · A♠ = 10 · every other black card = 0.
One deck is worth 180 points. At the end of a round only the points **above your share** are added to your total:
above 90 with 2 players, above 60 with 3, above 45 with 4 (fewer adds 0). First to **60** in total wins.

**Decisions where the specification was silent:**
- The collected pile includes the card you played (otherwise that card would vanish).
- Cards still in the center at the end of a round score for nobody.
- If two or more players tie for the highest total at or above 60 in the same round, another round is played.
- The starting player moves one seat to the left each round.
- In pass-and-play games, undo is possible until the next player takes the phone (from the "pass the phone" screen); against the computer, until the computer moves; not in hotspot games.

---

## 3. Game modes

When you tap **নতুন খেলা** (or ২/৩/৪ জনের খেলা) the app asks how you want to play. All modes use the same deal, scoring table and 60-point goal.

1. **Play with Computer:** you + 1, 2 or 3 AI players named **Computer 1, Computer 2, Computer 3**.
   - **Easy:** takes a match when it sees one (not always the best), otherwise drops a worthless card.
   - **Medium:** always takes the most valuable capture and keeps good cards back.
   - **Hard:** thinks ahead. It imagines many possible ways the unseen cards could be spread (never looking at the real ones), plays the rest of the round out in each, and picks the card that scores best against its opponents — weighting them more when one is close to 60. It never throws away a point card when it could capture or play a worthless card instead.
   - In simulated games Hard beat Easy about 65% and Medium about 57% of the time; in 4-player games Hard wins about 31% (a fair share is 25%). The turned-over draw card makes the game partly luck, so even Hard cannot win every game.
   - The AI only receives public information (its own hand, the center, collected cards, scores, card counts). It never sees other hands or the draw pile, and its cards are never shown. Its turns have a short "thinking" pause and the same card animations.
2. **Play with Friends:** 2–4 people take turns on one phone; a "pass the phone" screen hides each hand.
3. **Online / Hotspot Multiplayer:** each person plays on their own phone — over the internet or over a hotspot.

   **Internet (friends in different places)** — menu → **অনলাইনে বন্ধুদের সাথে**
   - Each player creates an account with their own **username** and password, and has a **profile** (name, games played, wins, win rate).
   - **Search by username**, send a **friend request**; the other player accepts it in **রিকোয়েস্ট** and you become friends.
   - Friends show a green dot while they have the app open (and "in a game" while playing).
   - **Create a game** and tap **Invite** next to friends. They get an invite pop-up anywhere in the app and tap **Join**.
   - Same rules and the same privacy as hotspot games: the host phone runs the game, each phone receives only its own cards.
   - A short internet drop is fine (messages wait); a player gone for ~25 s is replaced by the computer.
   - Needs a free Firebase project once — see **[FIREBASE_SETUP.md](FIREBASE_SETUP.md)**. Without it the rest of the app works as before.

   **Hotspot / Wi‑Fi (same place, no internet)**
   - One phone turns on its **mobile hotspot** (or all phones join the same Wi‑Fi). That phone taps **খেলা তৈরি করুন** (Host); the others tap **খেলায় যোগ দিন** (Join). Nearby games appear automatically; you can also type the host's address (shown on the host screen, e.g. `192.168.43.1`).
   - **No internet data is used.** The host phone runs the rules and sends each phone only its own cards.
   - If a player leaves, the computer takes over their seat. If the host leaves, the game ends for everyone.
   - Undo is not available in hotspot or internet games, and they are not saved for "continue later".

## 4. Features

- 2, 3 or 4 players: against the computer, pass-and-play on one phone, one phone each over hotspot / Wi‑Fi, or over the internet with friends (accounts, friend requests, online status, invites).
- Every screen requested: Splash, Main Menu, Game Mode Selection, Player Selection, Player Name Setup, Game Table (dealing animation, turn indicator, center cards, draw pile, player hand), Round Result, Scoreboard, Game History, Winner Celebration, Settings, About (+ Player Profile and How to Play).
- Original card artwork drawn in code (no image files), 3D flip, dealing, play, collect and draw animations.
- Sound effects (bundled WAV files) with mute; vibration with on/off.
- Bengali (default) and English, switchable instantly; Bengali digits in Bengali mode; Bengali names supported.
- Undo, restart, rematch, auto-save after every move, resume unfinished game.
- Room database: saved game, finished-game history, player profiles; statistics, win/loss records, streaks.
- Match hints (optional), fast animation option.

---

## 5. Project structure (complete file checklist)

```
LukManKatakati/
├── settings.gradle.kts, build.gradle.kts, gradle.properties
├── gradle/libs.versions.toml               (all library versions)
├── gradle/wrapper/ (gradle-wrapper.jar, gradle-wrapper.properties), gradlew, gradlew.bat
├── .github/workflows/build-apk.yml         (cloud build when the project is pushed unzipped)
├── phone-build/build-from-zip.yml          (cloud build from the uploaded zip — Option B)
└── app/
    ├── build.gradle.kts, proguard-rules.pro
    └── src/
        ├── main/AndroidManifest.xml
        ├── main/res/  values/{strings,colors,themes}.xml, drawable/ic_launcher_foreground.xml,
        │              mipmap-anydpi-v26/{ic_launcher,ic_launcher_round}.xml,
        │              raw/{card_deal,card_shuffle,card_play,card_draw,capture,invalid,round_end,win,tap}.wav
        ├── main/java/com/lukman/katakati/
        │   ├── KatakatiApp.kt, MainActivity.kt
        │   ├── game/model/   Card.kt, GameState.kt
        │   ├── game/engine/  GameEngine.kt, Scoring.kt, ComputerPlayer.kt (AI), Redaction.kt
        │   ├── game/stats/   Stats.kt
        │   ├── data/         GameRepository.kt, SettingsRepository.kt
        │   ├── data/db/      AppDatabase.kt, Daos.kt, Entities.kt
        │   ├── net/          NetProtocol.kt, Connection.kt, LanServer.kt, LanClient.kt, LanDiscovery.kt,
        │   │                 NetworkInfo.kt, OnlineSession.kt, Transport.kt   (multiplayer protocol, hotspot transport)
        │   ├── online/       OnlineRepository.kt (account, friends, presence, invites), FirebaseTransports.kt
        │   │                 (internet rooms), FirebaseBackend.kt, OnlineModels.kt
        │   ├── audio/        SoundManager.kt
        │   ├── i18n/         AppStrings.kt (Bengali + English)
        │   └── ui/           AppViewModelFactory.kt, theme/, components/, navigation/, splash/, menu/,
        │                     mode/, setup/, online/, internet/, game/, result/, history/, stats/, settings/, about/
        └── test/java/com/lukman/katakati/  GameEngineTest.kt, TableViewTest.kt, ComputerPlayerTest.kt, RedactionTest.kt,
                                            UsernamesTest.kt
firebase/database.rules.json                (security rules to paste into the Firebase console)
```

Architecture: MVVM. `GameEngine` is a pure rules engine (no Android code). `GameViewModel` runs local games and the
host side of hotspot / internet games; `OnlineClientViewModel` runs a joined phone; both share `TableViewModel` (animations).
Hotspot and internet games use the same messages (`NetMessage`); only the transport differs (`LanServer`/`LanClient`
or `FirebaseHostTransport`/`FirebaseClientTransport`, which pass the messages through a Realtime Database "room").
Compose screens draw the state. Room stores everything locally.

## 6. Versions
Kotlin 2.0.21 · AGP 8.7.3 · Gradle 8.11.1 · Compose BOM 2024.12.01 · Room 2.6.1 (KSP) · Navigation 2.8.5 ·
minSdk 26 (Android 8.0) · targetSdk 35. Android Studio may offer to upgrade these; that is optional.
