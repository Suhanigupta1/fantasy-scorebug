# Installing Fantasy Scorebug

This guide covers Amazon Fire TV (Fire OS 6 and later) and Android TV / Google TV. It takes about five minutes.

- [1. Prepare the TV](#1-prepare-the-tv)
- [2. Install the APK](#2-install-the-apk)
- [3. Allow the overlay](#3-allow-the-overlay)
- [4. Set up your league](#4-set-up-your-league)
- [5. Optional: remote shortcuts](#5-optional-remote-shortcuts)
- [Updating](#updating)
- [Troubleshooting](#troubleshooting)

## 1. Prepare the TV

### Fire TV

1. Open **Settings → My Fire TV → About** and press **OK** on the device name seven times to reveal **Developer options** (newer Fire OS versions hide it).
2. Open **Settings → My Fire TV → Developer options** and turn on **ADB debugging**.
3. Note the TV's IP address under **Settings → My Fire TV → About → Network**.

### Android TV / Google TV

1. Open **Settings → System → About** and press **OK** on **Android TV OS build** seven times.
2. Open **Settings → System → Developer options** and turn on **USB debugging** (and **Network debugging** if offered).

You need [Android platform-tools](https://developer.android.com/tools/releases/platform-tools) (`adb`) on your computer. On Windows, `winget install Google.PlatformTools` installs it.

## 2. Install the APK

Download `fantasy-scorebug-<version>.apk` from the [releases page](https://github.com/itsmfz/fantasy-scorebug/releases/latest), then:

```bash
adb connect <TV-IP>:5555      # accept the prompt on the TV the first time
adb install -r fantasy-scorebug-<version>.apk
```

Prefer not to use a computer? Install **Downloader** from your TV's app store, allow it to install unknown apps, and enter the APK's download URL.

## 3. Allow the overlay

Fantasy Scorebug draws on top of other apps, which Android only allows with your permission.

```bash
adb shell appops set com.fantasyoverlay.tv SYSTEM_ALERT_WINDOW allow
```

On Android TV you can do this on the TV instead: **Settings → Apps → Special app access → Display over other apps → Fantasy Scorebug**.

Open the app: the line under the title should read **Overlay permission enabled.**

## 4. Set up your league

### On the TV

1. Enter your **Sleeper username** (the one you log in with, not your display name).
2. Leave **Season** blank unless you want a past or upcoming season.
3. Press **FIND MY LEAGUES** and pick your league. If you're in exactly one, it's selected for you.
4. Press **START / APPLY SCOREBOARD**, then Home, then open what you're watching.

### From your computer (faster)

```bash
adb shell am start -n com.fantasyoverlay.tv/.MainActivity \
  --es sleeper_username YOUR_NAME \
  --es league_id 123456789012345678 \
  --ez start true
```

Your league ID is the number in your league's URL on sleeper.com (`https://sleeper.com/leagues/<league_id>/...`). All launch options are listed in [CONFIGURATION.md](CONFIGURATION.md#adb-launch-options).

### Just looking?

Use the username `demo` (league `1`) to see a fictional league whose scores tick up every minute.

## 5. Optional: remote shortcuts

1. In the app, press **OPEN ACCESSIBILITY SETTINGS** and turn on **Fantasy Scorebug remote shortcuts**.
2. Back in the app, press **ASSIGN A BUTTON: HIDE / SHOW**, then press the remote button you want to use within 30 seconds.
3. Repeat with **ASSIGN A BUTTON: COLLAPSE / EXPAND** for a second button.

App shortcut keys you never use (for example a streaming-service button) work well. Back, Home and the D-pad can never be assigned, so you can't lock yourself out. **CLEAR REMOTE SHORTCUTS** removes both.

The accessibility service only reacts to the buttons you assign; every other key passes straight through and nothing is recorded.

## Updating

Install the new APK over the old one with `adb install -r`. Your settings are kept. Android only allows this when both builds are signed with the same key, so stick to one source (official releases, or your own builds) per TV.

> **Upgrading from "Fantasy Tracker" 0.4.x?** Fantasy Scorebug keeps the same app ID, so it installs over it if it was built with the same signing key. Your size, duration, animation, threshold and remote-button choices carry over. Enter your Sleeper username once, and re-enable the remote shortcuts accessibility service, which was renamed.

## Troubleshooting

| Symptom | Fix |
|---|---|
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The installed copy was signed with a different key. Uninstall it first (`adb uninstall com.fantasyoverlay.tv`) or install a build signed with the same key. |
| The scorebug never appears | Grant the overlay permission (step 3) and press **START / APPLY** again. |
| "OPEN FANTASY SCOREBUG TO SET UP" | No username or league is saved yet. |
| "OFFLINE \| LAST AVAILABLE SCORE" | The last refresh failed. It retries every minute. Check the TV's internet connection and the username. |
| "Sleeper user … not found" | Use your Sleeper *username*, not your display name. |
| "You don't own a team in this league" | That league belongs to the username's account, but no roster lists it as owner or co-owner. |
| Remote button does nothing | Re-enable the accessibility service; Fire OS can turn it off after an app update. |

Still stuck? [Open an issue](https://github.com/itsmfz/fantasy-scorebug/issues/new/choose) and include the output of:

```bash
adb logcat -d | grep -E "OverlayService|SleeperProvider|EspnPlayFeed|AlertPresenter"
```
