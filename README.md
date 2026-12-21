# Oh! Well

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Platform: Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![AI-Assisted](https://img.shields.io/badge/Development-AI--assisted-6E56CF.svg)](#license)

A 100% offline Android card game inspired by the 1930s English trick-taking game described by B. C. Westall (ancestor of modern *Oh Hell*), built with **Kotlin**, **Jetpack Compose**, and **Material 3**.

## Screenshots

| Main Menu | Game Table *(Oh! Well 1930)* |
| :---: | :---: |
| ![Main Menu](docs/screenshots/menu.png) | ![Game Table](docs/screenshots/table.png) |

## Game Modes

1. **Oh! Well (1930)** *(Default)*
   - Full 52-card deck dealt evenly (13 cards each every hand).
   - The dealer's final card is turned face-up and stays in the dealer's hand to set trump (marked with a `TRUMP` badge until played).
   - No bidding restriction (no hook rule).
   - Scoring: **1 point per trick won + 10 bonus points** for making your exact bid.
   - First player to reach **100 points** wins (ties at the top trigger a tie-breaker hand).
   - Classic ivory paper cards with serif typography and burgundy/club-green geometric backs.

2. **Modern (Up & Down)**
   - 19-hand schedule descending and ascending: `10 → 9 → … → 1 → … → 9 → 10`.
   - Top card of the remaining talon is turned face-up to set trump.
   - Dealer **hook rule**: the option making total bids equal cards in hand is disabled and highlighted.
   - Same scoring (`1 / trick + 10 exact`). Highest total score after 19 hands wins.
   - Crisp pure-white high-contrast cards with large sans-serif indices.

## Key Features

- **100% Offline, Zero Permissions**: Play against 3 offline bots (`West`, `North`, `East`). You sit `South`.
- **Landscape-First Responsive Layout**: Locked to `sensorLandscape` in `AndroidManifest.xml` with `configChanges` support and flexible Compose layouts for tablets and foldables.
- **Cryptographic Randomness (Anti-Rigging)**: Unbiased Fisher-Yates shuffle powered exclusively by `java.security.SecureRandom`.
- **Traditional Deck-Cutting & Dealing Ritual**: The player to the dealer's right cuts the deck before each hand — interactive slider & tap-to-cut when it is South's turn, brisk split-and-swap animation when a bot cuts — followed by live card-by-card clockwise dealing across the table with a compact `"Dealing X / N"` indicator and **Skip** button.
- **Table Pace Control**: Choose between *Relaxed*, *Club* (default), and *Brisk* pacing, persisted offline between sessions.
- **TV/Mouse-Friendly Controls**: Includes a dedicated **Exit** button on the main menu and a confirmation prompt before leaving an active match.
- **Bot Difficulty Levels**:
  - *Easy*: Basic high-card and trump heuristic.
  - *Medium*: Tracks played trumps, observes voids, chases extra points once busted, and ducks safely on exact bids.
  - *Hard*: Monte Carlo determinization (**240 iterations** per decision) with randomized void-aware sampling and realistic opponent bidding rollouts.
  - *Mixed*: One *Easy*, one *Medium*, and one *Hard* bot randomly reassigned across `West`, `North`, and `East` at the start of every match.
- **Procedural Synthesized Audio** (`AudioTrack` PCM, zero external audio files):
  - Soft low-pass-filtered baize felt card thump (pitch-varied per card, fuller body for trumps).
  - Soft synthesized trick-sweep rustle.
  - Sober low club chord for missed bids in *Oh! Well (1930)* paired with a temporary *"Oh! Well…"* badge (fades out after 3 seconds while keeping a red border).
  - Ironic descending motif in *Modern (Up & Down)* — and a sad trombone (*"wah-wah-wah"*) when a player bids `0` and takes exactly `1` trick.
- **Scribe's Notebook Scorepad**: Compact cream-linen ledger with columns `N`, `E`, `S`, `W`, `Won/Bid` totals per hand, and differences from the leader at game end in *Oh! Well (1930)*.
- **Local Statistics**: Games played/won by mode & difficulty, high scores, bid accuracy (%), `0 → 1` sad trombone count, historical trump suit distribution, and confirmed reset.
- **Audit Easter Egg**: Tap the **Trump Indicator** 5 times rapidly to enable Audit Mode and open the opaque, scrollable **RNG & Bot Audit** dialog showing bot hands, assigned difficulty levels, cut index, SHA-256 deck shuffle fingerprint, and live AI estimates (while active, tap the `AUDIT` indicator once to reopen or turn it off from the dialog).

## Building Versioned APKs with GitHub Actions

1. Push this repository to GitHub (branch `main`).
2. To build a versioned release (e.g., `v1.0`, `v1.1`, `v2.0.1`), create a **GitHub Release / tag** starting with `v` (or run **Build Android APK** manually via *workflow_dispatch* with an optional version input).
3. The workflow automatically embeds that version into Android's `versionName` and `versionCode`, names the APK `oh-well-<tag>.apk`, uploads it to **Actions → Artifacts**, and attaches it directly to the **GitHub Release** for `v*` tags.
4. **Release vs Debug signing:** Without keystore secrets, CI builds an installable debug-signed APK so it works immediately. To produce an officially signed release APK instead, add these three repository secrets in **Settings → Secrets and variables → Actions**:
   - `RELEASE_KEYSTORE_BASE64` (base64-encoded `.jks` keystore with alias `upload`)
   - `STORE_PASSWORD`
   - `KEY_PASSWORD`

## Optional Local Build

```bash
./gradlew assembleDebug -PappVersionName=1.0 -PappVersionCode=10000
```

The generated APK is saved at:
```
app/build/outputs/apk/debug/app-debug.apk
```

## License

This project is licensed under the **GNU General Public License v3.0** — see the [LICENSE](LICENSE) file for details.
