# Hadrobyte 1.2.0

<img src="../branding/hadrobyte-icon-512.png" width="144" height="144" alt="Hadrobyte: a green pixel snake with golden food">

**Android 11+ · Offline · Open source · MIT**  
[Česky](../README.md)

Hadrobyte brings classic Snake to Android with a green pixel display, retro sounds and touch controls. Collect food, grow your snake and beat your own high score. Play at your own pace with open edges, or turn on solid walls for an extra challenge.

<img src="screenshots/hadrobyte-portrait.png" width="210" alt="Hadrobyte: green LCD theme"> <img src="screenshots/hadrobyte-amber.png" width="210" alt="Hadrobyte: amber theme"> <img src="screenshots/hadrobyte-dark.png" width="210" alt="Hadrobyte: dark contrast theme">

Previews: [game result](screenshots/hadrobyte-result.png) · [game history](screenshots/hadrobyte-history.png).

## Features

- Two game modes: open edges and solid walls.
- Nine starting speeds, with gradual acceleration as you eat.
- Eighteen local high scores, tracked separately for each mode and starting speed.
- Direction buttons, continuous swipe controls and keyboard support.
- Three swipe sensitivity levels, three button sizes, left/center/right control placement and a raised-controls option.
- An isolated control preview to try gestures without affecting your saved game.
- Green LCD, amber and dark high-contrast themes.
- Optional responsive turns for quicker changes of direction.
- Eight retro sound effects, a separate turn-sound toggle, adjustable volume and optional haptic feedback.
- A result screen with score, food, snake length, active play time and one-tap replay.
- Your latest 20 results, mode/speed filters and lifetime statistics recorded from this version.
- Saved games, a resume countdown and automatic pause when you leave the app.
- Portrait and landscape layouts, with Czech and English text.
- Offline play without ads or accounts.

See the [changelog](../CHANGELOG.md) for recent updates and the [roadmap](ROADMAP.md) for planned improvements.

## Install

Download the signed APK from **Releases** in this repository and open it on a phone running Android 11 or later. If Android asks, allow installation from the browser or file manager used to open the APK.

The game starts in Czech. Switch to English through **Nabídka → Nastavení → Jazyk**. Sound, volume, haptic feedback and responsive turns are available in the same settings menu.

Installation and update details are in [INSTALL.md](INSTALL.md).

## How to play

Press **START** and wait for the countdown. Eat food to grow and earn points. Avoid your own body; in solid-wall mode, avoid the edges too. Filling the entire board wins the game.

| Action | Touch | Keyboard |
| --- | --- | --- |
| Up | ▲ or swipe up | ↑, W, 2 |
| Left | ◀ or swipe left | ←, A, 4 |
| Right | ▶ or swipe right | →, D, 6 |
| Down | ▼ or swipe down | ↓, S, 8 |
| Start, pause, resume | START/PAUSE button or control-pad centre | Space, Enter, 5 |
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

Game progress, result history and settings stay on the device. Read the [privacy policy](../PRIVACY.md) for details.

Copyright © 2026 Martin Bělohoubek.
