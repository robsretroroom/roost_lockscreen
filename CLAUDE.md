# Roost

Before you change anything on screen, read `firelight_kit/FIRELIGHT.md`. Use the kit's parts and values. Never change the kit or the guide here. If a rule is missing or unclear, stop and tell Paul, so he can ask the guide chat.

`firelight_kit` is a submodule: `git submodule update --init firelight_kit` fetches it.

- `guard/` (in `app/src/main/kotlin/app/hearth/roost/`) makes sure nobody gets locked out: the watcher outside Roost's process, turning on and off, crashes, Android's own
  lockscreen, the combination. A change there needs a test in `WatcherTest`, `GuardTest` or `CombinationTest`, and one in `DeviceTest` where Android itself has a say.
- `tools/restart-test.sh` restarts a real Android with Roost on: run it (it is part of the full check) after any change to `Locker.kt`, `LockActivity.kt` or `LockService.kt`.
- `tools/lockout-test.sh` kills, stops and force-stops a locked Roost on a real Android, with and without a combination: run it (it is part of the full check)
  after any change in `guard/`, to `Curtain.kt` or to `HomeKeyService.kt`. If it can't run or fails, nothing is released.
- Every root command is a fixed template in `Root.kt`, `Watcher.kt` or `Helper.kt`. No text from outside ever reaches the shell.
- `LockModel.kt` is what the lockscreen does, `Locker.kt` brings it up and takes it away, `ui/LockScreen.kt` draws it.
- Roost's logo, clock, card and hints come from the kit (`FireRoost.kt`). No file here has a text size or a colour of its own.
- Work happens on the branch `firelight-kit`. A push there never releases anything.
- A test version ("rc"): raise `versionName` and, by one, `versionCode` in `app/build.gradle.kts`, write its part of `CHANGELOG.md`, and
  push to `firelight-kit`. When every test ran and passed and only the expected pictures changed, push the same commit to `release-<version>`
  (such as `release-0.3.0-rc1`): the workflow publishes it as a pre-release.
- A full release and any push to `main` need Paul's word.
