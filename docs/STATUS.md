# Where Roost stands

Newest test version: **0.3.0-rc4**, [release](https://github.com/robsretroroom/roost_lockscreen/releases/tag/v0.3.0-rc4), its commit is the head of the branch `release-0.3.0-rc4`, **kit 39** (`243a43c`).
No full version yet. How we work stands in `CLAUDE.md`. "Paul's" means he decided it; the guide's own decisions are in the guide.

## The list for the next version (build only on "start")
**It waits for kit 40** (Paul, 30 December 2026): not before kit 40 is out, and then still only on his "start".

Three things about rows that Hearth sets don't follow the guide yet. Each gets a test or a picture.
- **A locked row:** A does nothing there and "A Select" leaves the bar; it comes back on the next row that can be changed. A tap with the finger may still say that Hearth sets this.
- **The locked accent colours** can be selected too, like every row of a list. The one with the focus is at full strength, the others stay at 60 %, and A does nothing. The heading stays
  "Accent colour · Set in Hearth" with the lock.
- **"About this setting"** says why the row is locked and where to change it, for example: "Set in Hearth: Match Hearth is on, so the theme comes from Hearth. Turn Match Hearth off on the
  Hearth page to choose here."

**A sound when the screen goes off** (Paul, 30 December 2026):
- `Back`, once, when the power button turns the screen off while Roost is on. Also over a running game or video, and also when the lockscreen was already there.
- "Interface sounds" turns it off, it has no switch of its own. "Sound volume" counts as for every other sound.
- Silent when the screen goes off by itself. Roost asks Android for the reason through root (a fixed template, like every root command). If the reason isn't clear, it stays silent.
- Locking comes first: it never waits for the sound or for that question, and a failure of either changes nothing about the lock.
- Tests: the power button, the screen going off by itself, the reason not known, "Interface sounds" off, Roost off.
- Then for Paul on the G2: whether the sound is heard in full before the device sleeps, and whether the G2 names the reason.

## Open faults
- **Dead buttons, once** (rc1): after a restart of the G2 no physical button worked in any app, touch did. Not reproduced, cause unknown, not certain that it was Roost. If it happens again, Paul copies
  the log (Settings, System) *before* he restarts. Since rc2 Roost checks after unlocking whether the buttons reach the open app, and the log names the controllers Android sees.

## What only Paul can try, on the G2
- From rc3, no answer yet: "Clear all" in the recent apps (Roost has to come back by itself); the real Home button while locked (does the G2 hand it to `HomeKeyService` at all?); the splash sound.
- From rc4: hold X with Hearth rc25 and Cauldron rc23 or Skewer rc11: no gap, no jump, no flash. An older Hearth hands over no `card` and no `backgroundBlur`.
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
- There is no Android here to run: only GitHub's emulator (320 × 640, slow, two to four times slower when many jobs run). Full check about 25 minutes, almost all of it the lockout test.
- The real Home button exists there only through `uinput`. `UiAutomation` turns accessibility services off unless it gets `FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES`.
- A force stop takes Roost's service out of Android's accessibility list and stops `BOOT_COMPLETED`: `Guard.settle()` puts everything back. The G2 force-stops an app when its card is closed.
- Android writes down that an app runs again only after about ten seconds: a test that reboots at once finds it stopped. A frozen launcher's window takes every button: `on-android.sh` clears it.
- The bottom edge belongs to Android's gestures: a finger on a hint can bring the launcher to the front. `Locker.backTo` brings the open app back.
- The tests' own Hearth and game are `androidTest/java/.../other/`: `FakeHearth` shows exactly what Hearth hands over (`call("last")`, the keys are in `LastGame.kt`).
- With Claude's access GitHub's REST API works (`gh api`), GraphQL and the repository's settings don't. Libraries sometimes answer "too many requests": `tools/patient.sh` waits.
