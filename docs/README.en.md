# Hadrobyte 1.5.0 – Achievements Update

<img src="../branding/hadrobyte-icon-512.png" width="144" height="144" alt="Hadrobyte: a green pixel snake with golden food">

**Android 11+ · Offline · Open source · MIT**  
[Česky](../README.md)

Hadrobyte brings classic Snake to Android with a green pixel display, retro sounds and touch controls. Collect food, grow your snake and beat your own high score. Play at your own pace with open edges, or turn on solid walls for an extra challenge.

## Play with one thumb

Tap an arrow or slide between arrows. When heading right, slide from up to left to take two turns in sequence. The center is a neutral thumb rest. You can also swipe on the board.

<img src="screenshots/hadrobyte-portrait.png" width="212" alt="Direction pad in Solid Walls mode"> <img src="screenshots/hadrobyte-pause.png" width="212" alt="Tap the board to resume"> <img src="screenshots/hadrobyte-fullscreen.png" width="212" alt="Maze with the large direction pad">

Open the menu on the left of the toolbar. Pause on the right. Tap the board or the play icon to start or resume. After switching apps, the game waits for you. Only a new round counts down from three.

Try the same pad in [Settings](screenshots/hadrobyte-settings.png) without affecting your score. On narrow screens some shortcuts move into the menu.

[Landscape controls](screenshots/hadrobyte-controls-wide.png) · [Controls with navigation visible](screenshots/hadrobyte-navigation-1.4.png)

## Full screen and results

Enable **Full screen** in Settings to use more space for the board. The board keeps its size as you start and resume. The result card now shows the score, stats and all actions without scrolling. Tap the medal row to cycle through multiple achievements.

[Full-screen Maze](screenshots/hadrobyte-fullscreen.png) · [Portrait results](screenshots/hadrobyte-result.png) · [Landscape results](screenshots/hadrobyte-result-wide.png)

## Choose a map

Tap the **folded map icon** beside the game title or choose **Menu → New game & maps**. Select a layout and starting speed. You can browse the maps without losing your current game.

[Game picker](screenshots/hadrobyte-maps.png) · [Maze](screenshots/hadrobyte-fullscreen.png)

**Sprint** gives you 60 seconds with open edges. Your run ends early if you hit your own body. **Islands**, **Gates** and **Maze** each have different obstacles and solid edges. In these four modes, every three regular bites spawn a diamond worth triple points. Pick it up within eight seconds. Pauses and countdowns freeze both timers.

Open **Menu → Stats & achievements** to browse 32 pixel medals across four tiers. Filter by **All**, **Earned** or **Locked**. Cross an edge 20 times in one game or grab a diamond in its final second. Unlock the other 31 medals to earn **Hadrobyte Master**. [See all goals](ACHIEVEMENTS.md).

<img src="screenshots/hadrobyte-medals.png" width="212" alt="Medals and earned counts"> <img src="screenshots/hadrobyte-locked.png" width="212" alt="Progress towards locked medals"> <img src="screenshots/hadrobyte-result.png" width="212" alt="New medal on the result screen">

Achievements unlock at the end of each run. Upgrading from 1.4.1 keeps your eight original goals and credits additional progress when supported by local totals or the last 20 results. Edge crossings and last-second diamonds start counting in 1.5.0. Select **Statistics → Reset achievements** and confirm to start a new collection while keeping your history, scores, statistics and current game.

Total play time includes the current session and time spent in abandoned runs since version 1.3.0. Average duration uses completed games with known durations only.

**Menu → Backup & restore** lets you transfer settings and high scores. Confirming a restore replaces all settings and records, including any higher scores. Saved games, achievements and history are excluded.

[Game result](screenshots/hadrobyte-result.png) · [History](screenshots/hadrobyte-history.png) · [Statistics](screenshots/hadrobyte-stats.png)

## Pause and exit

Press **Home** to pause the game and keep it in Recents. Choose **Menu → Exit** to save the game, close it and remove its card from Recents. Open Hadrobyte again and tap the board to continue playing.

## Features

- Six game modes, including the original open edges and solid walls.
- Nine starting speeds, with gradual acceleration as you eat.
- 54 local high scores, tracked separately for each mode and starting speed.
- Direction buttons, continuous swipe controls and keyboard support.
- Three swipe sensitivity levels, three pad sizes, left/center/right control placement and a raised-controls option.
- An isolated control preview to try gestures without affecting your saved game.
- Three snake styles and three board patterns with a live preview.
- Four themes: green LCD, amber, dark high-contrast and ice blue.
- Speaker mute/unmute icon, direct settings and high-score shortcuts, and a redesigned score/speed display.
- Optional full screen, LCD grid and swipe-only mode without the direction pad.
- Optional responsive turns for quicker changes of direction.
- Thirteen retro sound effects, a separate turn-sound toggle, adjustable volume and optional haptic feedback.
- A result screen with score, food, snake length, active play time and one-tap replay.
- Your latest 20 results, score chart, mode/speed filters and lifetime statistics.
- Saved games, instant resume and automatic pause when you leave the app.
- Portrait and landscape layouts, with Czech and English text.
- Offline play without ads or accounts.

See the [changelog](../CHANGELOG.md) for recent updates and the [roadmap](ROADMAP.md) for planned improvements.

## Install

Download the signed APK from **Releases** in this repository and open it on a phone running Android 11 or later. If Android asks, allow installation from the browser or file manager used to open the APK.

The game starts in Czech. Switch to English through **Nabídka → Nastavení → Jazyk**. Tap the speaker icon to mute or unmute. The gear opens settings; the trophy opens high scores. Quick links in settings jump to each category, including appearance and sound.

Installation and update details are in [INSTALL.md](INSTALL.md).

## How to play

Tap **START** on the board and wait for the countdown. Eat food to grow and earn points. Avoid your own body; in solid-wall mode, avoid the edges too. Filling the entire board wins the game.

| Action | Touch | Keyboard |
| --- | --- | --- |
| Up | ▲ or swipe up | ↑, W, 2 |
| Left | ◀ or swipe left | ←, A, 4 |
| Right | ▶ or swipe right | →, D, 6 |
| Down | ▼ or swipe down | ↓, S, 8 |
| Start or resume | Tap the board or the play icon in the toolbar | Space, Enter, 5 |
| Pause | Tap the pause icon in the toolbar or use Android Back | Space, Enter, 5 |
| Settings, scores, help | Menu | Select the menu button |

Swipe on the game display. You can make successive turns without lifting your finger. Turning directly backwards is not allowed. Mode and starting-speed changes apply to the next game.

## Results and updates

After each game, **PLAY AGAIN** starts the same mode and speed. Active play time excludes pauses and countdowns. Open **Menu → Game history** to browse the latest 20 results. Install an update over the previous official APK to keep settings, high scores and your saved game.

## Development

Open the project in Android Studio. Use **JDK 17**, **Android SDK Platform 36** and **Build Tools 36.0.0**. The project includes Gradle Wrapper 8.11.1 and uses Android Gradle Plugin 8.9.3. The minimum Android API is 30; compile and target APIs are 36.

Build a debug APK on Linux or macOS:

```bash
chmod +x gradlew
./gradlew --no-daemon assembleDebug
```

On Windows:

```powershell
.\gradlew.bat --no-daemon assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Development documentation: [architecture](ARCHITECTURE.md), [testing](TESTING.md), [continuous integration](CI.md) and [release signing](RELEASING.md). Bug reports and contributions are welcome in Czech or English; see [CONTRIBUTING.md](../CONTRIBUTING.md).

## Author and license

**Martin Bělohoubek** — author and maintainer. Developed with the assistance of AI for programming and graphics.

Hadrobyte is available under the [MIT license](../LICENSE). Dependency licenses and asset credits are listed in [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md).

Data is stored locally. You choose where to save exported settings and scores. Read the [privacy policy](../PRIVACY.md) for details.

Copyright © 2026 Martin Bělohoubek.
