# Where Roost stands

Newest test version: **0.3.0-rc31**, [release](https://github.com/robsretroroom/roost_lockscreen/releases/tag/v0.3.0-rc31), commit `9f876cf` (the head of `release-0.3.0-rc31`),
**versionCode 11**, **kit alpha** (`283e6b6`, 44 in the code). From now on a round has the same number in all seven apps, so rc11 to rc30 don't exist.
No full version yet. How we work stands in `CLAUDE.md`. "Paul's" means he decided it; the guide's own decisions are in the guide.

## The list for the next version (build only on "start")
**0.3.0-rc32 with kit beta** (`19a7400`, 45 in the code), versionCode 12. Everything stands in [`rounds/rc32.md`](https://github.com/robsretroroom/firelight_kit/blob/main/rounds/rc32.md): "For every app" and "Roost". Read it again before building. For Roost that is:
- **Closing with B:** `MainActivity` acts when B goes down. The first page of the settings and the first step of the setup (`device.leave()`) leave only when B is let go, if it went down in Roost on that same page. A press that
  Android cancels, or that is still going on when Roost goes to the back, closes nothing. Test both halves. B is the button that means "back", so A with Hearth's or the user's other layout, and Escape.
- **"Learn the confirm button":** `FireSettingWords.LEARN` and `LEARN_SUB`; where Hearth sets the buttons the row stays as it is.
- **`fireCardHeight`** for the rows of the first page and for its scrolling during the tour.
- Nothing to do for the bar behind a window (the dimmed layer already covers it), a menu that moves, and "See-through menus".
- Tried in a copy on 2 January 2027 with the kit and the learn row: all 449 tests passed, only the 15 pictures of "Controls" changed.

## Open faults
- **Dead buttons, once** (rc1): after a restart of the G2 no physical button worked in any app, touch did. Not reproduced, cause unknown, not certain that it was Roost. If it happens again, Paul copies
  the log (Settings, System) *before* he restarts. Since rc2 Roost checks after unlocking whether the buttons reach the open app, and the log names the controllers Android sees.

## What only Paul can try, on the G2
- From rc31: the accent on Light on the real screen, and the preview of each theme. The chime for "Check for updates" and for a finished download; go to another app while it loads: silent there, one chime back in Roost.
  With Match Hearth on, tap a locked row: the message, no sound. Turning Roost on or off and asking for root make the sound of the press and chime when the answer comes: is that good, or too much?
- From rc10: hold the hint with a finger near the bar's upper edge; Select while the combination is asked; the sound volume by finger and with "Cancel"; the next update after allowing "Install apps" (it should go
  on by itself); each permission's window in Settings, System.
- From rc3, no answer yet: "Clear all" in the recent apps (Roost has to come back by itself); the real Home button while locked (does the G2 hand it to `HomeKeyService` at all?); the splash sound.
- From rc4: hold X with the newest Hearth, Cauldron and Skewer: no gap, no jump, no flash. An older Hearth hands over no `card` and no `backgroundBlur`. Since kit 40 Cauldron and Skewer (both on kit 43
  now) say up to 600 ms later that their card is there.
- From rc5: the sound when the power button turns the screen off. Is it heard in full before the G2 sleeps, also over a game? Does it stay silent when the screen goes off by itself? The log (Settings, System)
  says each time what the G2 named as the reason.
- From rc8: the last game. With a game open: "STILL RUNNING", and holding A goes back to it. From Hearth: the card with X, every time. If the card is missing, copy the log: it says why.
- From rc7: a button combination set inside the setup. Its hints stand where the setup's buttons were; those come back when the window closes.
- From rc6: the setup again (Settings, System, "Run the setup again"), by touch and with the controller: the large buttons, and the key in "Back".
- If the G2 keeps Home from the service: Home flashes nothing, Roost comes back to the front, and after unlocking the open app returns. LSPosed would be the next way (it is installed).

## Paul's decisions that stand neither in the guide nor in the code
- How we check (1 January 2027): look at every screen to the end first. If something is cut off, overlaps or newly scrolls, stop once and show Paul everything together, with a proposal for each.
- One lock of Roost's own, no PIN: he uses it without Android's lockscreen. Only a button combination, off at first. Styling Android's own PIN screen with LSPosed was offered and not wanted.
- The rooster won over many other logos, among them a night owl. It sits small at the top left. While a game starts, its card is on the screen, not the logo.
- Home and the recent apps do nothing while locked, **with or without** a combination, and there is no setting for it (until rc2 Home was a way out).
- With a combination a game that didn't open asks for it again: that is "the sheet stays the lockscreen's" from his start message for rc4.
- Match Hearth takes over the blur too. Icon `#1D60BC` (before: night blue `#24466B`).
- "Force stop" twice within five minutes stays a way out: the helper that starts Roost again gives up then and brings Android's lockscreen back.
- "Try it now" blocks nothing and Home leaves it: it is only a trial, so there should be an easy way out.
- The full versions of 0.3.0 come out in this order: Ember, Wildfire and Woodpile, then Cauldron and Skewer, then Hearth, and **Roost last**. Each one only when Paul says so.
- The last game (rc8): a miss is asked again at once, and locking never waits for it. No answer or no way to start: no card and no X. "Try it now" keeps the card with X. The log never names a game or an app.
- "Combination" is the name of the page and its tab; the window, the setup and the tour keep their words.
- From his order for rc10, where it replaced something older: tour card 2 on 4:3 and square stands below its item at 400 wide; the setup's card "Android's lockscreen" is gone, its sentence stands in the step's text;
  a line that is only read has no hint and no message; a message that says what to do stays 5 seconds whatever its length. Without any controller a combination can be removed without entering it.
- "About this setting" is 244 wide: not wider, and no smaller letters. Its texts for `home` and `root` are Paul's word for word; `none` too, without its half about the last game since rc10.
- On 4:3 and square the large clock makes room while the lockscreen asks for the combination, and the header says the exact time (1 January 2027). Before, "That was not it" and "Forgot your combination?" were cut off.
- Large letters: a test that Android's font size changes nothing is enough, no second set of pictures.
- The old branch `check-rc5` was only for repeating `DeviceTest` and has a changed workflow: never merge it. Its last run is read, so Paul can delete it; Claude can't delete branches.
- Google's check of developers from 2027 on concerns all seven apps. The guide chat takes care of it; there is nothing to do here.
- The About text on GitHub is set by Paul himself.
- `main` got the README and its picture on his word on 30 December 2026. Its links to code point to `firelight-kit`; with the full 0.3.0 they go back to relative ones.
- Hearth's, Cauldron's and Skewer's half of "Hold to play" is built in their own chats. No message to them is wanted from here; what the guide needs goes through Paul to the guide chat.

- "AndroidX and Jetpack Compose" keeps its name in "Licences", though the list beside the text cuts it on 16:9 (1 January 2027): it scrolls by with the focus, and stands whole at the right.
- On a row that Hearth sets, A does nothing, makes no sound and has no hint. Only a finger is told (1 January 2027).

## Decided against, and why
- A hold that goes on after Android's gestures took the finger away (Paul, 1 January 2027): the hold stops, as it does now. Roost must never open by itself when nobody may be holding it.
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
- The tests run in Claude's own workspace too (SDK 36, Gradle 8.11.1, about two minutes), but only where Google's servers can be reached. Since 1 January 2027 they can (Paul allowed them). Where
  `repo1.maven.org` is refused, `-Drobolectric.dependency.repo.url=https://repo.maven.apache.org/maven2` in `JAVA_TOOL_OPTIONS` gets Robolectric's Android from the same library. Maven's server refuses many files at first; asking again once a minute with one worker gets them all.
- **Which app was open** (`WhichApp.kt`): one question before the lockscreen comes, and after a miss a second one beside everything that locks, in a third root session. Only a known app is kept while Roost
  stays locked. Roost's lockscreen is never an answer; its settings are one like any other app, but only the first time. No answer: no card and no X, and the log says why.
- **Messages** (`App.say`, `App.chime`): Roost's own window says with `onScreen` whether it is in front. While it isn't, messages wait in `App`, and a version found by itself waits in `Updates.untold` until nothing is
  in the way (`App.free`). A press whose answer comes a moment later as a message calls `Sounds.answered()`, so only the chime is heard. What asks root first keeps the sound of the press, because that can take seconds.
- Roost's texts don't follow Android's font size (guide). `FitTest.largeLettersChangeNothing` compares the pictures point for point, so there is no second set of them.
- There is no Android here to run: only GitHub's emulator (320 × 640, slow, two to four times slower when many jobs run). Full check about 25 minutes, almost all of it the lockout test.
- The real Home button exists there only through `uinput`. `UiAutomation` turns accessibility services off unless it gets `FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES`.
- A force stop takes Roost's service out of Android's accessibility list and stops `BOOT_COMPLETED`: `Guard.settle()` puts everything back. The G2 force-stops an app when its card is closed.
- Android writes down that an app runs again only after about ten seconds: a test that reboots at once finds it stopped. A frozen launcher's window takes every button: `on-android.sh` clears it.
- `input keyevent KEYCODE_APP_SWITCH` can bring the recent apps seconds later on a slow emulator, in the middle of the next press: `DeviceTest.recents()` waits until they have come and gone.
- **The picture at the start of a game** (lockout test): the stand-in game notes when it reports its card (`FakeGame`, on the clock of `/proc/uptime`), and the picture never goes before that note, or the step fails. In the step
  with two seconds it goes at most 1000 ms after it (556 to 638 in sixteen tries on 1 January 2027). Before, only the whole time was measured, and GitHub's machines differ too much for that.
- The lockout test clears a frozen launcher away only before Roost ever starts, and says so. Later a frozen window is a failure.
- The bottom edge belongs to Android's gestures: a finger on a hint can bring the launcher to the front. `Locker.backTo` brings the open app back. It can also take the lockscreen's focus in the
  middle of a hold (seen once on 1 January 2027): the hold is dropped, Roost comes back half a second later, still locked, and the next hold works. Near the bar's upper edge a finger is out of that area:
  `DeviceTest.p_everyWayToUnlock` holds there (eight of eight runs passed), `j_aFingerUnlocks` on the hint itself.
- The tests' own Hearth and game are `androidTest/java/.../other/`: `FakeHearth` shows exactly what Hearth hands over (`call("last")`, the keys are in `LastGame.kt`).
- With Claude's access GitHub's REST API works (`gh api`), GraphQL and the repository's settings don't. Libraries sometimes answer "too many requests": `tools/patient.sh` waits.
