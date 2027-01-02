# Roost

[![Latest release](https://img.shields.io/github/v/release/robsretroroom/roost_lockscreen?include_prereleases&label=release)](../../releases)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue.svg)](LICENSE)
![Android 12+](https://img.shields.io/badge/Android-12%2B-3DDC84)

A calm lockscreen for rooted Android handhelds, made for the Retroid Pocket G2.
It belongs to the Firelight family beside [Hearth](https://github.com/robsretroroom/hearth_frontend), and works without it too.

> **Test version.** 0.3.0 "Firelight" is out as test versions, and this page describes them. Try Roost without a button combination first.

![Roost's lockscreen: the time in words, the last played game, and the buttons to hold](docs/firelight-pictures/lock_words.png)

## What it does

- **Unlocking.** Hold A until the ring is full, and you are back exactly where you were. The press never reaches the game behind.
- **The time** in words, "Just past quarter to ten", or in numbers.
- **The last played game.** With Hearth 0.3.0-rc24 or newer, hold X to go back to it; from Hearth rc25 on, with Cauldron rc23 or Skewer rc11, without a gap. X is hidden while a game is still open, so nothing unsaved gets lost.
- **A button combination,** if you want one: four to eight presses. It keeps casual users out and is **no real security**.
- **Your own picture** behind it, as soft as you like, or the artwork of the game you played last.
- **Firelight.** The family's look and sounds, in Dark, Light and AMOLED. Theme, accent, volume and buttons can follow Hearth.

## Install

1. Open the [Releases page](../../releases) and download `Roost-<version>.apk`.
2. Check the download against the `.sha256` file next to it.
3. Allow installs from your browser or file manager when Android asks, then install.
4. Follow the setup. Android's own lockscreen only goes once you have unlocked Roost in the last step.

Roost needs **Android 12 or newer and root** (tested with Magisk on Android 15). It is distributed only through GitHub.

**Turn Roost off before you uninstall it,** so that Android's own lockscreen comes back.

## Nobody gets locked out

- While Roost is locked, Home, the recent apps and the notifications do nothing. A small watcher outside Roost's own process frees them within five seconds when Roost stops, hangs or loses root. A restart always frees them, and the power menu always works.
- Roost turns itself off after two crashes within five minutes, when its lockscreen isn't drawn within five seconds, or when root is gone. Then it brings Android's own lockscreen back and says so.
- Some devices stop an app when its card is closed. Roost then starts again by itself. "Force stop" in Android's settings, done twice within five minutes, turns it off for good.
- Forgot the combination? After five wrong tries Roost opens by itself after ten minutes, and removes it.
- With an Android PIN, pattern or password Roost stays off and leaves it alone.

When something is wrong: Settings, System, **Copy the log**, and attach it to your report.

## Privacy and safety

- No account, no analytics, no tracking. Roost goes online only to look for a new version on GitHub, and you can turn that off.
- **Root** is used for Android's own lockscreen (`locksettings`), blocking and freeing (`cmd statusbar`), seeing which app is open (`dumpsys window`) and why the screen went off (`dumpsys power`), coming to the front, starting Roost again, and letting it switch its own accessibility service. All of it stands in
  [`Root.kt`](https://github.com/robsretroroom/roost_lockscreen/blob/firelight-kit/app/src/main/kotlin/app/hearth/roost/guard/Root.kt), [`Watcher.kt`](https://github.com/robsretroroom/roost_lockscreen/blob/firelight-kit/app/src/main/kotlin/app/hearth/roost/guard/Watcher.kt) and [`Helper.kt`](https://github.com/robsretroroom/roost_lockscreen/blob/firelight-kit/app/src/main/kotlin/app/hearth/roost/guard/Helper.kt), as fixed commands.
- **The accessibility service** only keeps the Home button still while Roost is locked. It can't read the screen or what you type into other apps, and other accessibility services stay as they are.
- Your combination is only kept as a salted hash, and is never in the log.

## The Firelight family

Roost is one of seven Android apps that share one design, Firelight, and all work with a controller. Each one also works without the others.

| App | What it is |
| --- | --- |
| [Hearth](https://github.com/robsretroroom/hearth_frontend) | Launcher and library for retro games |
| [Cauldron](https://github.com/robsretroroom/cauldron_emulator) | Emulator for classic systems |
| [Skewer](https://github.com/robsretroroom/skewer_native) | Runs Switch games you dumped yourself, a fork of Peanuts Native |
| [Ember](https://github.com/robsretroroom/ember_keyboard) | On-screen keyboard |
| [Wildfire](https://github.com/robsretroroom/wildfire_browser) | Web browser |
| [Woodpile](https://github.com/robsretroroom/woodpile_files) | File app |
| **Roost** | Lockscreen for rooted handhelds |

The design guide and the shared building blocks have their own repository, [firelight_kit](https://github.com/robsretroroom/firelight_kit).

## Build

Until the full 0.3.0 the code is on the branch [`firelight-kit`](https://github.com/robsretroroom/roost_lockscreen/tree/firelight-kit). After cloning that branch:

    git submodule update --init firelight_kit
    gradle :app:assembleDebug

GitHub's ZIP files don't contain the kit.

## Licence

GPL 3.0, see [LICENSE](LICENSE). What it is built with: [NOTICE.md](https://github.com/robsretroroom/roost_lockscreen/blob/firelight-kit/NOTICE.md).
