# Where Roost stands

Newest test version: **0.3.0-rc7**, [release](https://github.com/robsretroroom/roost_lockscreen/releases/tag/v0.3.0-rc7), its commit is the head of the branch `release-0.3.0-rc7`, **kit 41** (`d5612c8`).
No full version yet. How we work stands in `CLAUDE.md`. "Paul's" means he decided it; the guide's own decisions are in the guide.

## The list for the next version (build only on "start")
**The last game shows, but no X hint and no way to start it** (Paul, 31 December 2026, rc not named). `LastGame.why` hides X while the card stays. Hearth always hands over a way to start, so two reasons are left:
- *A game's app was open* when the screen went off (any emulator Hearth uses, also when only its menu was open). That is on purpose, so nothing unsaved gets lost, but nothing on the screen says so. Paul's
  wish: the card says STILL RUNNING, like STARTING. The card is the kit's, so the guide chat has to add it. Roost only knows that a game's app is open, not whether this very game runs in it.
- *Roost couldn't tell which app was open* (the log says "Can't tell which app is open"). `Locker.lock` asks once, and as long as Roost isn't unlocked every later lock keeps that miss: X stays away. To fix: ask
  again after a miss, and at the next time the screen goes off while the answer is still missing. Not while Roost itself is in front, because then Android would name Roost.
- Either way the log has to say why X is hidden, without a name of a game or an app. Tests: both reasons, a miss that is answered the second time, locked twice after a miss.

## Open faults
- **Dead buttons, once** (rc1): after a restart of the G2 no physical button worked in any app, touch did. Not reproduced, cause unknown, not certain that it was Roost. If it happens again, Paul copies
  the log (Settings, System) *before* he restarts. Since rc2 Roost checks after unlocking whether the buttons reach the open app, and the log names the controllers Android sees.

## What only Paul can try, on the G2
- From rc3, no answer yet: "Clear all" in the recent apps (Roost has to come back by itself); the real Home button while locked (does the G2 hand it to `HomeKeyService` at all?); the splash sound.
- From rc4: hold X with the newest Hearth, Cauldron and Skewer: no gap, no jump, no flash. An older Hearth hands over no `card` and no `backgroundBlur`. Cauldron and Skewer with kit 40 say up to 600 ms
  later that their card is there.
- From rc5: the sound when the power button turns the screen off. Is it heard in full before the G2 sleeps, also over a game? Does it stay silent when the screen goes off by itself? The log (Settings, System)
  says each time what the G2 named as the reason.
- From rc7: a button combination set inside the setup. Its hints stand where the setup's buttons were; those come back when the window closes.
- From rc6: the setup again (Settings, System, "Run the setup again"), by touch and with the controller: the large buttons, and the key in "Back".
- If the G2 keeps Home from the service: Home flashes nothing, Roost comes back to the front, and after unlocking the open app returns. LSPosed would be the next way (it is installed).

## Paul's decisions that stand neither in the guide nor in the code
- One lock of Roost's own, no PIN: he uses it without Android's lockscreen. Only a button combination, off at first. Styling Android's own PIN screen with LSPosed was offered and not wanted.
- The rooster won over many other logos, among them a night owl. It sits small at the top left. While a game starts, its card is on the screen, not the logo.
- Home and the recent apps do nothing while locked, **with or without** a combination, and there is no setting for it (until rc2 Home was a way out).
- With a combination a game that didn't open asks for it again: that is "the sheet stays the lockscreen's" from his start message for rc4.
- The settings card says "Combination", its page "Button combination". Match Hearth takes over the blur too. Icon `#1D60BC` (before: night blue `#24466B`).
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
- There is no Android here to run: only GitHub's emulator (320 × 640, slow, two to four times slower when many jobs run). Full check about 25 minutes, almost all of it the lockout test.
- The real Home button exists there only through `uinput`. `UiAutomation` turns accessibility services off unless it gets `FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES`.
- A force stop takes Roost's service out of Android's accessibility list and stops `BOOT_COMPLETED`: `Guard.settle()` puts everything back. The G2 force-stops an app when its card is closed.
- Android writes down that an app runs again only after about ten seconds: a test that reboots at once finds it stopped. A frozen launcher's window takes every button: `on-android.sh` clears it.
- `input keyevent KEYCODE_APP_SWITCH` can bring the recent apps seconds later on a slow emulator, in the middle of the next press: `DeviceTest.recents()` waits until they have come and gone.
- The bottom edge belongs to Android's gestures: a finger on a hint can bring the launcher to the front. `Locker.backTo` brings the open app back.
- The tests' own Hearth and game are `androidTest/java/.../other/`: `FakeHearth` shows exactly what Hearth hands over (`call("last")`, the keys are in `LastGame.kt`).
- With Claude's access GitHub's REST API works (`gh api`), GraphQL and the repository's settings don't. Libraries sometimes answer "too many requests": `tools/patient.sh` waits.
