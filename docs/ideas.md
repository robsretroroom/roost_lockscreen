# Ideas

## For the next rc (build only on Paul's word)

- **Home still shines through for a second with a combination.** Android caps an overlay with `FLAG_NOT_TOUCHABLE` at 80 % opacity. In `Curtain.params()` drop that
  flag, so the picture is opaque, and let it take the touches itself: its hints work on the same `LockModel`, the buttons still go to `LockActivity`.
- The plain sheet while the device wakes (`Locker.cover()`) uses the same flags and gets the same fix.
- `DeviceTest`: press Home, take real screenshots, and check that nothing of the app underneath can be seen.
- **Home and the recent apps do nothing while Roost is locked, with or without a combination** (Paul's decision; until rc2 Home was a way out without one). No setting for it.
  - The watcher's block (Home and recent apps gesture, notifications) also without a combination.
  - The real Home button isn't stopped by that block: a small accessibility service swallows it, only while Roost is locked, switched on with root. Other
    accessibility services that are on must stay on. Not sure that the G2 sends its Home button there; if not, look at LSPosed.
  - Nobody gets locked out: the hint on the screen always unlocks by touch (without a combination), the watcher frees everything, a restart and the power menu work.
    Test that a service that hangs or crashes lets the buttons through again. A trial still blocks nothing.
  - `DeviceTest.c_homeIsAWayOutWithoutACombination` turns round; the texts in `README.md` and in the app that call Home a way out change too.
- **Closing Roost in the recent apps ends the lockscreen** (found on the G2 with rc2). Plain Android keeps an app with a foreground service running, but the G2
  force-stops it, with its own card and with "Clear all" ("Force stop" is greyed out afterwards, seen by Paul). After a force stop `START_STICKY` and `BOOT_COMPLETED` don't come until Roost is opened: it may also be why it was off after a restart once.
  - `MainActivity` out of the recent apps while Roost is on, so there is no card to close. `onTaskRemoved` starts the service again, for a close without a force stop.
  - "Clear all" may reach Roost without a card too, so a small helper outside Roost's process (root, a fixed template, only while Roost is on) starts the service
    again after a force stop. Stopped twice within five minutes, it stays off: "Force stop" in Android's settings, done twice, stays a way out. Turning Roost off ends
    the helper. When it was stopped while locked, the watcher frees first and the lockscreen waits for the next time the screen goes off.
  - When the helper gives up, Android's own lockscreen comes back as it was.
  - At the start, log the last reason Android gives for Roost's end (`ApplicationExitInfo`), not only crashes.
  - `DeviceTest`: `am force-stop` and a closed task, turn the screen off, and the lockscreen is up. Twice, and it stays off with Android's lockscreen back.
- The splash plays after every finished setup, also after "Run the setup again" (new in the guide, `a5b8284`). Not when the setup is skipped, not without animations.
- "Match Hearth" takes over Hearth's Background blur too; the slider then says "Set in Hearth". Needs a new column from Hearth's theme provider, name still to be
  settled in the guide chat (proposed: `backgroundBlur`). Without it Roost's own value counts.
- `README.md` and the repository's About text (description, topics): look at the other Firelight apps on GitHub first and match their structure, tone and pictures.
- Open: once after a reboot the G2's buttons did nothing in any app. Not reproduced. Waiting for the log from the device.

## Later

- A backup of the settings in the Hearth folder, as in the other apps, without the combination.
- Cauldron and Skewer show Hearth’s Starting picture for a moment after the card: one picture all the way.
