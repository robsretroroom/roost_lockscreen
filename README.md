# Roost

A calm lockscreen for rooted handhelds with Android 12 or newer, made for the Retroid Pocket G2. It belongs to the Firelight family beside
[Hearth](https://github.com/robsretroroom/hearth_frontend), and works without it too.

> **Test version.** Try it without a button combination first.

## What it does

- **Unlocking.** Hold A until the ring is full, and you are back exactly where you were. The press never reaches the game behind.
- **The time** in words, "Just past quarter to ten", or in numbers.
- **The last played game.** With Hearth 0.3.0-rc24 or newer, hold X to go back to it. X is hidden while a game is still open, so nothing unsaved gets lost.
- **A button combination,** if you want one: four to eight presses. It keeps casual users out and is **no real security**.

## Nobody gets locked out

- Roost turns itself off after two crashes within five minutes, when its lockscreen isn't drawn within five seconds, or when root is gone. Then it brings Android's own lockscreen back and says so.
- Only while a combination is asked for are Home, the recent apps and the notifications blocked. A small watcher outside Roost's own process frees them when Roost unlocks, stops or hangs. A restart always frees them, and the power menu always works.
- Forgot the combination? After five wrong tries Roost opens by itself after ten minutes, and removes it.
- With an Android PIN, pattern or password Roost stays off and leaves it alone.
- **Turn Roost off before you uninstall it:** uninstalling can't bring Android's lockscreen back.

## What it uses root for

Android's own lockscreen (`locksettings`), blocking and freeing (`cmd statusbar`), seeing which app is open (`dumpsys window`), and coming to the front. All of it is in
[`Root.kt`](app/src/main/kotlin/app/hearth/roost/guard/Root.kt) and [`Watcher.kt`](app/src/main/kotlin/app/hearth/roost/guard/Watcher.kt), as fixed commands.

Roost uploads nothing. It goes online only to look for a new version on GitHub, and you can turn that off.

## Building it

    git submodule update --init firelight_kit
    gradle :app:assembleDebug

GPL 3.0, see [LICENSE](LICENSE). What it is built with: [NOTICE.md](NOTICE.md).
