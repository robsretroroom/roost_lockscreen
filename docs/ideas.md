# Ideas

## For the next rc (build only on Paul's word)

- **Home still shines through for a second with a combination.** Android caps an overlay with `FLAG_NOT_TOUCHABLE` at 80 % opacity. In `Curtain.params()` drop that
  flag, so the picture is opaque, and let it take the touches itself: its hints work on the same `LockModel`, the buttons still go to `LockActivity`.
- The plain sheet while the device wakes (`Locker.cover()`) uses the same flags and gets the same fix.
- `DeviceTest`: press Home, take real screenshots, and check that nothing of the app underneath can be seen.
- The splash plays after every finished setup, also after "Run the setup again" (new in the guide, `a5b8284`). Not when the setup is skipped, not without animations.
- "Match Hearth" takes over Hearth's Background blur too; the slider then says "Set in Hearth". Needs a new column from Hearth's theme provider, name still to be
  settled in the guide chat (proposed: `backgroundBlur`). Without it Roost's own value counts.
- `README.md` and the repository's About text (description, topics): look at the other Firelight apps on GitHub first and match their structure, tone and pictures.
- Open: once after a reboot the G2's buttons did nothing in any app. Not reproduced. Waiting for the log from the device.

## Later

- A backup of the settings in the Hearth folder, as in the other apps, without the combination.
- Cauldron and Skewer show Hearth’s Starting picture for a moment after the card: one picture all the way.
