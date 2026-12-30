# Ideas

## For the next rc (build only on Paul's word)

- **Home still shines through for a second with a combination.** Android caps an overlay with `FLAG_NOT_TOUCHABLE` at 80 % opacity. In `Curtain.params()` drop that
  flag, so the picture is opaque, and let it take the touches itself: its hints work on the same `LockModel`, the buttons still go to `LockActivity`.
- The plain sheet while the device wakes (`Locker.cover()`) uses the same flags and gets the same fix.
- `DeviceTest`: press Home, take real screenshots, and check that nothing of the app underneath can be seen.
- Open: once after a reboot the G2's buttons did nothing in any app. Not reproduced. Waiting for the log from the device.

## Later

- A backup of the settings in the Hearth folder, as in the other apps, without the combination.
- Cauldron and Skewer show Hearth’s Starting picture for a moment after the card: one picture all the way.
