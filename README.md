<p align="center">
  <img src="docs/assets/banner.svg" alt="Fantasy Scorebug: your Sleeper matchup, live over anything you watch" width="100%">
</p>

<p align="center">
  <a href="https://github.com/itsmfz/fantasy-scorebug/actions/workflows/ci.yml"><img alt="Build" src="https://img.shields.io/github/actions/workflow/status/itsmfz/fantasy-scorebug/ci.yml?branch=main&label=build&logo=github"></a>
  <a href="https://github.com/itsmfz/fantasy-scorebug/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/itsmfz/fantasy-scorebug?include_prereleases&sort=semver&color=00b87f"></a>
  <img alt="Platform" src="https://img.shields.io/badge/platform-Fire%20TV%20%7C%20Android%20TV-0f2a3a">
  <img alt="Min SDK" src="https://img.shields.io/badge/Android-6.0%2B-3ddc84?logo=android&logoColor=white">
  <a href="LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/license-MIT-f1d49a"></a>
  <a href="CONTRIBUTING.md"><img alt="PRs welcome" src="https://img.shields.io/badge/PRs-welcome-72e2cc"></a>
</p>

<p align="center">
  <b>A broadcast-style fantasy football scorebug for your TV.</b><br>
  Fantasy Scorebug floats your live <a href="https://sleeper.com">Sleeper</a> matchup in the corner of the screen,
  over Stremio, YouTube TV, Plex or anything else, and slides in an alert when your players score.
</p>

<p align="center">
  <a href="#-quick-start">Quick start</a> ·
  <a href="#-features">Features</a> ·
  <a href="#-make-it-yours">Customize</a> ·
  <a href="#-how-it-works">How it works</a> ·
  <a href="#-contributing">Contribute</a>
</p>

---

<p align="center">
  <img src="docs/assets/scorebug-live.png" alt="A compact score chip in the top-left corner with both team avatars and the score, a starters card underneath with position tags, points and a team logo for the defense, and a points alert card below it" width="90%">
  <br><sub>Demo mode: the score chip, your starters with photos and team logos, and a points alert sliding in underneath.</sub>
</p>

## ✨ Features

| | |
|---|---|
| 🏈 **Live score chip** | Your team, your opponent, both avatars and the score in one compact pill, refreshed every minute and pinned to the corner you choose. |
| 📋 **Your starters at a glance** | Every starter with their photo, position and points so far, and team logos for defenses. Collapse it to just the chip with one button. |
| 🔔 **Points alerts** | A card slides in next to the scorebug whenever a starter on *either* team gains points, with the change and their new total. |
| 💥 **Big play & touchdown alerts** | Optional ESPN play-by-play matching flags big receptions, big runs and touchdowns by your starters. |
| 🎮 **Remote shortcuts** | Assign spare remote buttons to hide the scorebug or collapse the starters list, without leaving your show. |
| 🎨 **Make it yours** | Position, size, alert duration, animation intensity and thresholds on the TV; colours, defaults and text in plain resource files. |
| 🧪 **Demo mode** | Type `demo` as the username to try everything with a fictional league, no account or game day needed. |
| 🔒 **No account linking** | Uses Sleeper's public, read-only API. No passwords, no tokens, no tracking, no ads. |

<details>
<summary><b>More screenshots</b></summary>
<br>
<p align="center">
  <img src="docs/assets/alert-touchdown.png" alt="The collapsed score chip in the corner and a gold-bordered touchdown banner at the bottom of the screen" width="80%"><br>
  <sub>Touchdowns get a larger gold banner (shown here with the preview button and the starters list collapsed).</sub>
</p>
<p align="center">
  <img src="docs/assets/setup-screen.png" alt="The setup screen with Sleeper username, season and league picker" width="80%"><br>
  <sub>Setup is a single screen you can drive with the TV remote.</sub>
</p>
</details>

## 🚀 Quick start

### 1. Install

Download `fantasy-scorebug-<version>.apk` from the [latest release](https://github.com/itsmfz/fantasy-scorebug/releases/latest), then sideload it with **one** of these:

<details open>
<summary><b>From a computer with adb</b> (recommended)</summary>

On the TV, enable **Settings → My Fire TV → Developer options → ADB debugging** and note its IP address under **About → Network**. Then:

```bash
adb connect <TV-IP>:5555
adb install -r fantasy-scorebug-<version>.apk
```
</details>

<details>
<summary><b>On the TV with the Downloader app</b></summary>

Install **Downloader** from the Amazon Appstore, allow it to install unknown apps
(**Settings → My Fire TV → Developer options → Install unknown apps**), and enter the APK's
download link from the releases page.
</details>

### 2. Allow the overlay

Android needs your permission to draw over other apps. Fire TV hides this setting, so grant it once from your computer:

```bash
adb shell appops set com.fantasyoverlay.tv SYSTEM_ALERT_WINDOW allow
```

On Android TV / Google TV you can instead use **Settings → Apps → Special app access → Display over other apps**.

### 3. Pick your league

Open **Fantasy Scorebug**, enter your Sleeper username, press **FIND MY LEAGUES**, pick a league and press **START / APPLY SCOREBOARD**. Then press Home and open whatever you're watching.

> [!TIP]
> Typing on a TV remote is slow. You can configure everything from your computer in one line instead:
> ```bash
> adb shell am start -n com.fantasyoverlay.tv/.MainActivity \
>   --es sleeper_username YOUR_NAME --es league_id YOUR_LEAGUE_ID --ez start true
> ```
> Your league ID is the long number in the league's URL on sleeper.com. Try `--es sleeper_username demo --es league_id 1` for the demo league.

Full walkthrough, including Android TV and troubleshooting: **[docs/INSTALL.md](docs/INSTALL.md)**.

## 🎨 Make it yours

Everything you can change on the TV is listed in the app's setup screen. Everything else lives in three small, commented resource files:

| File | What it controls |
|---|---|
| [`config.xml`](app/src/main/res/values/config.xml) | Default username, league, season, corner, refresh interval, panel width; ship a build that "just works" on a family TV. |
| [`colors.xml`](app/src/main/res/values/colors.xml) | The complete palette for the setup screen, scorebug and alert cards. |
| [`strings.xml`](app/src/main/res/values/strings.xml) | Every word on screen, ready for translation (add `values-es/strings.xml` and you're done). |

See **[docs/CONFIGURATION.md](docs/CONFIGURATION.md)** for every option, the adb launch extras and the remote shortcut setup.

## 🧠 How it works

```mermaid
flowchart LR
    subgraph TV["Fire TV / Android TV"]
        Setup["MainActivity<br/>setup screen"] -->|start / apply| Service["OverlayService<br/>refresh loop"]
        Remote["RemoteShortcutService<br/>optional"] -->|toggle| Service
        Service --> Panel["ScoreboardPanel"]
        Service --> Alerts["AlertPresenter"]
    end
    Service -->|every 60 s| Provider["LeagueProvider<br/>(Sleeper or Demo)"]
    Provider --> Tracker["ScoreTracker<br/>points alerts"]
    Service --> Plays["EspnPlayFeed + PlayMonitor<br/>big plays & touchdowns"]
    Provider -.->|public API| Sleeper[("api.sleeper.app")]
    Plays -.->|public API| ESPN[("site.api.espn.com")]
```

- **No dependencies.** Plain Java and the Android framework, so the APK is under 100 KB and runs on Fire OS 6+.
- **Pluggable leagues.** Sleeper is one implementation of a small [`LeagueProvider`](app/src/main/java/com/fantasyoverlay/tv/league/LeagueProvider.java) interface. Yahoo, ESPN Fantasy or your own league server can slot in beside it.
- **Conservative play matching.** A play alert only fires when exactly one starter on the right NFL team matches the play text, and plays that happened before you pressed start are never replayed.

The full tour is in **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)**.

## 🛠 Build from source

Requirements: **JDK 17 or 21** and the **Android SDK** (Android Studio installs both).

```bash
git clone https://github.com/itsmfz/fantasy-scorebug.git
cd fantasy-scorebug
./gradlew testDebugUnitTest assembleDebug   # run the tests and build the APK
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or open the folder in Android Studio and press **Run**. No API keys or accounts are needed.

## 🗺 Roadmap

- [ ] More fantasy platforms (Yahoo, ESPN Fantasy) via `LeagueProvider`
- [ ] Multiple leagues on one scorebug
- [ ] Win probability and projections (once a trustworthy league-scored feed exists)
- [ ] Translations

Have an idea? [Open a feature request](https://github.com/itsmfz/fantasy-scorebug/issues/new/choose).

## 🤝 Contributing

Contributions of every size are welcome, from typo fixes to new league providers. Start with **[CONTRIBUTING.md](CONTRIBUTING.md)**, which walks through the codebase, the tests and adding a provider. Please follow the [Code of Conduct](CODE_OF_CONDUCT.md), and report security issues privately as described in [SECURITY.md](SECURITY.md).

## ❓ FAQ

<details>
<summary><b>The scorebug never appears.</b></summary>

The overlay permission is almost always the cause; the setup screen tells you whether it's enabled. Grant it with the `adb shell appops` command above, then press **START / APPLY** again.
</details>

<details>
<summary><b>It says "OFFLINE".</b></summary>

The last refresh failed (network, or Sleeper was unreachable). It retries every minute and keeps showing the last good score meanwhile. Check the username and league in the setup screen if it persists.
</details>

<details>
<summary><b>Why no big-play alerts?</b></summary>

They need an in-progress NFL game featuring one of the matchup's starters, and they're deliberately strict: ambiguous plays are skipped. ESPN's feed is unofficial and can change or lag. Points alerts from Sleeper keep working regardless.
</details>

<details>
<summary><b>The scorebug looks slightly transparent on Google TV.</b></summary>

Android 12 and later force overlays that let touches pass through to 80% opacity. Fire TV devices on Fire OS 6/7 are not affected.
</details>

## ⚖️ Disclaimer

Fantasy Scorebug is an independent, community project. It is not affiliated with, endorsed by or sponsored by Sleeper, ESPN, Amazon, Google or the NFL. It reads publicly available data; ESPN's endpoints are undocumented and may change or stop working at any time. Team and player names in the screenshots are fictional.

## 📄 License

[MIT](LICENSE). Use it, fork it, ship it.
