# Where Roost stands

## Handover (31 December 2026, 14:55 in Vienna; delete this section when 0.3.0-rc8 is out)
**0.3.0-rc8 (versionCode 8, kit 42 `cbb11ad`) is built and pushed to `firelight-kit`, but not released.** There is no branch `release-0.3.0-rc8`, and nothing was being published. The code to release is commit
**`a1e72a0`**; after it only this file changed.

**Done:** every point of Paul's message for kit 42.
- *Last game:* `WhichApp.kt` (new), `Locker.kt`, `LockModel.kt`, `LastGame.kt`, `RoostApp.kt`, `guard/Root.kt` (`openBefore`, `isLock`), `ui/LockScreen.kt`.
- *Settings:* `ui/App.kt` (`lastPage`, kept only while Roost's process runs), `ui/SettingsScreens.kt` (page "Combination", second lines of the themes, panel 244 wide, three new texts).
- *Setup, tour, windows, kit:* `ui/SetupScreen.kt`, `ui/Tour.kt`, `ui/Windows.kt`, `ui/CrashScreen.kt`, `ui/CombinationWindow.kt`, `ui/Common.kt` (`onFirst`), `ui/Updates.kt` (own code for drawn lines is gone).
- *Were like that already, for the report:* the words of "Confirm button" before and after, without an ember and without a value; ember and coal in the question for the letter; the combination's window in the
  setup; Start ends the tour on every card; the settings close at once; back on the row that was left.

**Half done:** two test runs were still going at the handover, results not known.
- The full check of `a1e72a0` on `firelight-kit`: run 52976184213.
- `DeviceTest` eight times side by side on the old branch `check-rc5`: run 52976217048. It is there because in `n_theLastGame` the second question races against the lockscreen. It checks nothing else, and its
  commit `feb4f94` has a changed workflow: never merge it.

**Passed:** the lockout test, run first (52970967220, read in the log: "all passed", each case free within five seconds); `DeviceTest` 15 of 15 and the restart test (52974692818); 315 unit tests here; the pictures.
Every changed screen was compared with rc7 in seven shapes, with a controller and by touch: nothing cut off, nothing scrolls that didn't, the focus always shows. **Failed:** nothing that is still open.

**Expected pictures** (already copied to `docs/firelight-pictures`, so the comparison has to say 0 changed): 48 changed, 20 new against rc7. Lockscreen: only `lock_gameopen*`. `settings_*` (panel 244, themes, name
"Combination", version), `setup4_missing` ("Almost ready"), `tour*` (hint or button, quiet buttons), `setup_window*`, `setup_combination*`, `window_*` and `camera_window` (quiet buttons, version). New: `lock_gameopen_*`,
`setup1_confirm*`, `window_learn*`, `window_letter*`, `tour1_phone*`, `tour2_phone_pad`, `settings_combination_small`.

**Left:**
1. Read both runs. If `n_theLastGame` failed even once, that is a fault until its cause is known. If the lockout test failed: Paul said to stop at once and tell him.
2. All passed: push exactly `a1e72a0` to `release-0.3.0-rc8`. Not a commit with `[skip ci]`, or nothing runs. The workflow tests again and publishes the pre-release. Check the file, its checksum and its signature.
3. Bring this file up to date: newest version at the top, this section out.
4. Report in ten lines at most: version, tests, changed pictures and why, what was done already, what only Paul can try. Show him `docs/firelight-pictures/settings_combination_small.png`; he asked for it.

**Paul's decisions that stood nowhere yet:**
- 31 December: his "start" for rc8 counts for the release too: as a pre-release, once every test ran and passed (read the log) and only the expected pictures changed. Report to him first if backups, restoring, saves,
  or deleting and moving files change, or if data could get lost.
- The three new texts of "About this setting" (`home`, `none`, `root`) are his word for word; all the others stay as they were. The panel is 244 wide: not wider, and no smaller letters.
- Large letters: a test that Android's font size changes nothing is enough, no second set of pictures.
- The last game: a miss is asked again at once, and locking never waits for it. No answer or no way to start: no card and no X. "Try it now" keeps the card with X. The log never names a game or an app.
- "Combination" is the name of the page and its tab; the window, the setup and the tour keep their words. No new saved setting for any of this.
- Where his message and the guide differ, or something contradicts an earlier decision: stop and ask him. No old check is loosened.
- `check-rc5` can be deleted by Paul once run 52976217048 has been read; Claude can't delete branches.

Newest test version: **0.3.0-rc7**, [release](https://github.com/robsretroroom/roost_lockscreen/releases/tag/v0.3.0-rc7), its commit is the head of the branch `release-0.3.0-rc7`, **kit 41** (`d5612c8`).
No full version yet. How we work stands in `CLAUDE.md`. "Paul's" means he decided it; the guide's own decisions are in the guide.

## The list for the next version (build only on "start")
- **The tour's last card covers what it speaks of** on 4:3, square and very small screens: "System" stands under it (seen while building rc8, older than that). Paul hasn't said anything about it yet.

## Open faults
- **Dead buttons, once** (rc1): after a restart of the G2 no physical button worked in any app, touch did. Not reproduced, cause unknown, not certain that it was Roost. If it happens again, Paul copies
  the log (Settings, System) *before* he restarts. Since rc2 Roost checks after unlocking whether the buttons reach the open app, and the log names the controllers Android sees.

## What only Paul can try, on the G2
- From rc3, no answer yet: "Clear all" in the recent apps (Roost has to come back by itself); the real Home button while locked (does the G2 hand it to `HomeKeyService` at all?); the splash sound.
- From rc4: hold X with the newest Hearth, Cauldron and Skewer: no gap, no jump, no flash. An older Hearth hands over no `card` and no `backgroundBlur`. Cauldron and Skewer with kit 40 say up to 600 ms
  later that their card is there.
- From rc5: the sound when the power button turns the screen off. Is it heard in full before the G2 sleeps, also over a game? Does it stay silent when the screen goes off by itself? The log (Settings, System)
  says each time what the G2 named as the reason.
- From rc8: the last game. With a game open: "STILL RUNNING", and holding A goes back to it. From Hearth: the card with X, every time. If the card is missing, copy the log: it says why.
- From rc7: a button combination set inside the setup. Its hints stand where the setup's buttons were; those come back when the window closes.
- From rc6: the setup again (Settings, System, "Run the setup again"), by touch and with the controller: the large buttons, and the key in "Back".
- If the G2 keeps Home from the service: Home flashes nothing, Roost comes back to the front, and after unlocking the open app returns. LSPosed would be the next way (it is installed).

## Paul's decisions that stand neither in the guide nor in the code
- One lock of Roost's own, no PIN: he uses it without Android's lockscreen. Only a button combination, off at first. Styling Android's own PIN screen with LSPosed was offered and not wanted.
- The rooster won over many other logos, among them a night owl. It sits small at the top left. While a game starts, its card is on the screen, not the logo.
- Home and the recent apps do nothing while locked, **with or without** a combination, and there is no setting for it (until rc2 Home was a way out).
- With a combination a game that didn't open asks for it again: that is "the sheet stays the lockscreen's" from his start message for rc4.
- Match Hearth takes over the blur too. Icon `#1D60BC` (before: night blue `#24466B`).
- "Force stop" twice within five minutes stays a way out: the helper that starts Roost again gives up then and brings Android's lockscreen back.
- "Try it now" blocks nothing and Home leaves it: it is only a trial, so there should be an easy way out.
- The full versions of 0.3.0 come out in this order: Ember, Wildfire and Woodpile, then Cauldron and Skewer, then Hearth, and **Roost last**. Each one only when Paul says so.
- Google's check of developers from 2027 on concerns all seven apps. The guide chat takes care of it; there is nothing to do here.
- The About text on GitHub is set by Paul himself.
- `main` got the README and its picture on his word on 30 December 2026. Its links to code point to `firelight-kit`; with the full 0.3.0 they go back to relative ones.
- Hearth's, Cauldron's and Skewer's half of "Hold to play" is built in their own chats. No message to them is wanted from here; what the guide needs goes through Paul to the guide chat.

## Decided against, and why
- Drawn or moving fire on the lockscreen: the guide wants warmth, not flames, and nothing moves by itself. A sound on waking or for each press of a combination: others could listen.
- A sheet that lets touches through: Android makes it 20 % see-through, so Home shone through in rc2. It is opaque now, takes the touches, and only lives while the watcher runs. It has `fitInsetsTypes = 0`,
  or it would get shorter and jump whenever Android's bars show.
- `input keyevent` for Home in tests, and a helper that always restarts Roost: the first goes past the service, the second would leave no way out.

## Later
- A backup of the settings in the Hearth folder, as in the other apps, without the combination.

## Learned about building and testing
- `Shots.cutout()` gives a picture test a real camera cutout. It sets it on the window too, because the kit asks the window itself where the camera is.
- **The sound of the power button** (`OffSound.kt`) asks `dumpsys power` on a thread and in a root session of its own, so Magisk may report Roost twice after a start. An answer later than 1.5 seconds
  stays silent. `input keyevent KEYCODE_SLEEP` is not the power button, `KEYCODE_POWER` is. The emulator only goes off by itself with `stay_on_while_plugged_in` at 0.
- The tests run in Claude's own workspace too (SDK 36, Gradle 8.11.1): about two minutes. Maven's server refuses many files at first; asking again once a minute with one worker gets them all.
- **Which app was open** (`WhichApp.kt`): one question before the lockscreen comes, and after a miss a second one beside everything that locks, in a third root session. Only a known app is kept while Roost
  stays locked. Roost's lockscreen is never an answer; its settings are one like any other app, but only the first time. No answer: no card and no X, and the log says why.
- Roost's texts don't follow Android's font size (guide). `FitTest.largeLettersChangeNothing` compares the pictures point for point, so there is no second set of them.
- There is no Android here to run: only GitHub's emulator (320 × 640, slow, two to four times slower when many jobs run). Full check about 25 minutes, almost all of it the lockout test.
- The real Home button exists there only through `uinput`. `UiAutomation` turns accessibility services off unless it gets `FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES`.
- A force stop takes Roost's service out of Android's accessibility list and stops `BOOT_COMPLETED`: `Guard.settle()` puts everything back. The G2 force-stops an app when its card is closed.
- Android writes down that an app runs again only after about ten seconds: a test that reboots at once finds it stopped. A frozen launcher's window takes every button: `on-android.sh` clears it.
- `input keyevent KEYCODE_APP_SWITCH` can bring the recent apps seconds later on a slow emulator, in the middle of the next press: `DeviceTest.recents()` waits until they have come and gone.
- The bottom edge belongs to Android's gestures: a finger on a hint can bring the launcher to the front. `Locker.backTo` brings the open app back.
- The tests' own Hearth and game are `androidTest/java/.../other/`: `FakeHearth` shows exactly what Hearth hands over (`call("last")`, the keys are in `LastGame.kt`).
- With Claude's access GitHub's REST API works (`gh api`), GraphQL and the repository's settings don't. Libraries sometimes answer "too many requests": `tools/patient.sh` waits.
