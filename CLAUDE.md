# Roost

**To take over this app: read this file, then `docs/STATUS.md`, then wait for Paul.**

Roost is a lockscreen for rooted handhelds with Android 12 or newer, made for Paul's Retroid Pocket G2 (Android 15, Magisk, no fingerprint). It is one of the seven Firelight apps.
Package `app.hearth.roost`, Kotlin and Compose. Work happens on **`firelight-kit`**; `main` holds only the README, its picture and the licence until the full 0.3.0.

**The guide wins:** before you change anything on screen, read `firelight_kit/FIRELIGHT.md` ("Roost, the lockscreen" and "Handover from Roost"). Use the kit's parts and values. Never change the
kit or the guide here. If a rule is missing or unclear, stop and tell Paul, so he can ask the guide chat. The kit is a submodule: `git submodule update --init firelight_kit`.

## Where what is (`app/src/main/kotlin/app/hearth/roost/`)
- `guard/`: nobody gets locked out. The watcher and the helper outside Roost's process, turning on and off, crashes, Android's own lockscreen, the combination, root.
- `LockModel.kt` what the lockscreen does, `Locker.kt` brings it up, keeps it and takes it away, `Curtain.kt` the sheet over everything, `ui/LockScreen.kt` draws it, `HomeKeyService.kt` keeps
  the real Home button still, `LastGame.kt` what Hearth says about the last game.
- `ui/`: setup, tour, settings, updates. Logo, clock, card and hints come from the kit (`FireRoost.kt`). No file here has a text size or a colour of its own.
- Every root command is a fixed template in `Root.kt`, `Watcher.kt` or `Helper.kt`. No text from outside ever reaches the shell.

## Tests
- Here: `gradle :app:testDebugUnitTest` (Gradle 8.11.1, JDK 17 or newer, Android SDK 36). It draws every screen into `app/build/screens`; `tools/firelight-pictures.py compare app/build/screens
  docs/firelight-pictures` names each change. Look at every changed picture, then copy it over. A new version always changes `settings_system*` and `window_changes`.
- **Android's SDK:** Paul accepts Google's licence for it. Every chat for this app may download the SDK into its own workspace, outside the repository, without asking again. If Google's servers can't be
  reached from there, don't look for a way around it: GitHub builds.
- On GitHub every push to `firelight-kit` runs the full check: the app, the pictures, and a real Android 15 with root: `DeviceTest`, `tools/restart-test.sh`, `tools/lockout-test.sh`.
  In a commit message `[only DeviceTest]` or `[only lockout]` runs just that, `[skip ci]` nothing. The lockout test runs on two machines, `without` and `with` a combination;
  a new situation is added to `SITUATIONS` in its script too.
- A change in `guard/` needs a test in `WatcherTest`, `GuardTest` or `CombinationTest`, and one on the real Android where Android itself has a say.
- **The guide's "Testing without waiting" counts:** no test and no picture is dropped. After a failed run find everything that is wrong, put it right in one go and run only the classes that failed; the full run comes once, at the end.
  `tools/firelight-pictures.py`, `tools/already-tested.sh`, `QuickClock.kt` and `FreshFrames.kt` are copies from the kit's repo: change nothing in them.
- **If the lockout test can't run or fails, nothing is released.** A test that fails now and then is a fault until its cause is known: run it several times side by side with a `matrix`.

## A test version ("rc")
1. What Paul reports or wishes goes on the list in `docs/STATUS.md`. **Build nothing until he says "start".**
2. "start": raise `versionName` and, by one, `versionCode` in `app/build.gradle.kts`; write its part of `CHANGELOG.md` and name the kit's commit there. Do the lockout protection first.
3. Push to `firelight-kit`: that never releases anything. Every test has to run and pass, and only the expected pictures may change.
4. Push the same commit to `release-<version>` (such as `release-0.3.0-rc4`): the workflow publishes the pre-release, signed. It tests again unless the full check has passed for this very code (`tools/already-tested.sh`). Check the file, its checksum and its signature.
5. Bring `docs/STATUS.md` up to date, then report in **ten lines at most**: version, tests, changed pictures and why, what only Paul can try.

You release it yourself. **Stop before the release and report first** when backups, restoring, saves, or deleting and moving files change, when data could get lost, when somebody could get
locked out, or when something contradicts a decision of Paul's; then ask before you change anything there. New ideas go on the list, not into the app.
**A full release and any push to `main` only on Paul's word.** Few questions, short answers.

**Going back by going forward:** never offer or build an older version, because Android refuses it without root and older versions may not read the newer data. When a version is bad, the last good one is
released again under a higher number, after checking that it reads what the bad one wrote. Everyone then gets it through "Update".

`docs/STATUS.md` changes with every version and every decision; what is done goes out, git keeps it. Never copy the guide, point to it. The repository is public: no keys, no passwords,
nothing private. The signing key is Paul's and lies in the repository's secrets: never ask for it.
