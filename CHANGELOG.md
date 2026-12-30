# Changelog

## 0.3.0-rc2
**Firelight:** what the first test on a real device found.

- Your own picture behind the lockscreen, with Hearth's Background blur. See Settings, Lockscreen.
- With a button combination, Home no longer shows the launcher for a moment: the lockscreen's picture stays in front.
- Setting a combination now says what comes next: Start confirms, and holding B starts over or leaves, as on the lockscreen.
- After a restart Roost waits for Magisk. Before, it could turn itself off when root answered late.
- A hold no longer ends when Android only pauses the lockscreen for a moment.
- Holding counts by the clock, also right after waking when the device is still busy.
- After unlocking, Roost checks that the buttons reach the open app again. If not, it closes its lockscreen once more and writes it into the log.
- The log also says which controllers Android sees.

For developers: this version uses the kit at https://github.com/robsretroroom/firelight_kit/tree/dc9c613

## 0.3.0-rc1
**Firelight:** the first version of Roost, a lockscreen for rooted handhelds. This is a test version: try it without a button combination first.

- The rooster is there each time your device wakes. Hold A until the ring is full, and you are back exactly where you were.
- The time in words, "Just past quarter to ten", or in numbers.
- Your last played game from Hearth stands beside it: hold X to go back to it. This needs Hearth 0.3.0-rc24 or newer.
- A button combination, if you want one. It keeps casual users out and is no real security.
- Roost turns itself off when something goes wrong, and brings Android's own lockscreen back.
- A setup in four steps, a short tour, and settings that can follow Hearth's look, buttons and volume.

For developers: this version uses the kit at https://github.com/robsretroroom/firelight_kit/tree/dc9c613
