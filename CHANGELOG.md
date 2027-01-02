# Changelog

## 0.3.0-rc33
**Firelight:** the game you played last, behind the lockscreen.

- New in Settings, Lockscreen: "Artwork of the last game", off at first. It puts that game's background from Hearth behind the lockscreen, softened by "Background blur". It needs Hearth, and works with "Last played game" off too.
- When a game has no artwork, your own image shows, or the background of the theme.
- Roost keeps one blurred copy, so the lockscreen never waits for it. The copy goes when you turn the switch off, or when you hide the game in Hearth.

For developers: this version uses kit gamma, https://github.com/robsretroroom/firelight_kit/tree/a0cf8f7

## 0.3.0-rc32
**Firelight:** one press of B never does something in two apps.

- Fixed: closing Roost with B could take Hearth from "Apps" to its Home. Roost closes when you let go of B, not when you press it.
- "Learn the confirm button" says in its second line what to do.

For developers: this version uses kit beta, https://github.com/robsretroroom/firelight_kit/tree/d27003c

## 0.3.0-rc31
**Firelight:** a preview of each theme, and the same accent on Light as in the other apps. From now on a test version has the same number in all seven apps, so rc11 to rc30 don't exist.

- "Look and sound" shows a small picture of Roost in the theme you are on, in your accent colour.
- On Light the accent is darker, as in the other apps, and small text in it can be read.
- The chime is for news: it also plays for the answer to "Check for updates" and when a download is finished. An answer that only explains a press stays silent.
- A message that comes while Roost isn't on the screen waits until you are back. Roost never chimes over a game or another app.
- Fixed: a new version that was found while a window, the setup or the tour was open was only told a day later. It is told as soon as that is over.
- Settings that several apps have say the same in their second line.
- "Licences" has one row for AndroidX and Jetpack Compose. It names every part.

For developers: this version uses kit alpha, https://github.com/robsretroroom/firelight_kit/tree/283e6b6

## 0.3.0-rc10
**Firelight:** every screen compared with the guide, and the same words and windows as in the other apps.

- A finger can hold "Hold to unlock" in the whole height of the bar, not only on the hint.
- On the lockscreen, Select leaves the button combination and goes back. It never unlocks.
- Sound volume and Background blur: the number, the sound and the picture follow while you change them. "Cancel" and B bring the old value back.
- "Check for updates" says that there is a new version, and the window only opens when you press it. An update goes on by itself after you allowed "Install apps", and can't be started twice.
- Without a controller no combination can be set, because nobody could enter it. One that is on can always be turned off.
- Roost says why before Android's page for a permission opens, and each permission shows whether it is allowed.
- After a crash there is a page of its own instead of a window.
- Fixed: on 4:3 and square screens the lockscreen hid that a combination was wrong, and what to do when it is forgotten.
- Fixed: a tap could go through the tour to the settings behind it.
- The setup has Hearth's choices in one box, and its last step lets you do what is still missing.
- Each part Roost is built with has a row of its own in "Licences".

For developers: this version uses kit 43, https://github.com/robsretroroom/firelight_kit/tree/e81ab4d

## 0.3.0-rc9
**Firelight:** the tour never covers what it speaks of.

- Fixed: on 4:3, square and very small screens a card of the tour could lie over the part of the settings it speaks of. It stands beside it now, or above it.

For developers: this version uses kit 42, https://github.com/robsretroroom/firelight_kit/tree/cbb11ad

## 0.3.0-rc8
**Firelight:** the lockscreen says when a game is still running, and the settings open where you left them.

- When a game was open as the screen went off, its card says "STILL RUNNING". Holding the confirm button goes back to it.
- Fixed: the last game could stay on the lockscreen without a way to start it. Roost now asks Android a second time which app was open, and shows the card only when it knows.
- The log says why the last game can't be started, without naming a game or an app.
- The settings open on the card of the page that was open last. L1 and R1 open that page too.
- Every theme has a second line that says what it looks like. "About this setting" is narrower, so the settings have more room.
- The tour has either the hint or the button for skipping it, never both. Start ends it on every card.
- In the hint "L1/R1", each button can be tapped by itself.
- Buttons beside the main one are quieter in every window.

For developers: this version uses kit 42, https://github.com/robsretroroom/firelight_kit/tree/cbb11ad

## 0.3.0-rc7
**Firelight:** the last small differences between the apps are gone.

- In the setup, only "Next" is in the accent colour, never "Skip".
- Windows inside the setup show no hints, and nothing lies on "Next".
- In the tour, "Next" stands at the right edge of the card, "Back" and "Skip tour" at the left.
- The licences no longer show lines made only of dashes.

For developers: this version uses kit 41, https://github.com/robsretroroom/firelight_kit/tree/d5612c8

## 0.3.0-rc6
**Firelight:** a setup with one large row of buttons, the same in every app.

- The buttons of the setup are larger and stand in one row, "Next" always at the right. With a controller, "Back" shows the button that goes back.
- Held upright, the setup shows the logo in every step, and one card in each row. On a 4:3 screen two cards stand beside each other.
- Held upright, the time and the battery stand further from the edges, and windows keep clear of the camera however large it is.
- The hints at the bottom are easier to tap.
- In the tour, the hint for the confirm button says "Next".
- Licence texts fill the width of the screen.

For developers: this version uses kit 41, https://github.com/robsretroroom/firelight_kit/tree/d5612c8

## 0.3.0-rc5
**Firelight:** the settings in the family's order, and a sound for the power button.

- When the power button turns the screen off, Roost plays the soft sound for "back". It stays silent when the screen goes off by itself. "Interface sounds" turns it off.
- The settings stand in the same order as in the other Firelight apps. The themes are rows of their own instead of a window. Everything you set stays.
- System ends with "About Roost", "Source code" and "Licences".
- What Hearth sets says why it is locked and where to change it. A does nothing there, and the hint for it goes. The accent colours can be looked through too.
- On a 4:3 screen and on a phone each licence has a page of its own.
- The start of your last game is ready for the next versions of Cauldron and Skewer, which say a little later that their card is there.

For developers: this version uses kit 40, https://github.com/robsretroroom/firelight_kit/tree/56e4fca

## 0.3.0-rc4
**Firelight:** starting your last game without a gap.

- The game's card stays over everything until the same card stands on the game's own screen: no status bar, no jump and no dark flash in between, five seconds at most. This needs Hearth 0.3.0-rc25 with Cauldron 0.3.0-rc23 or Skewer 0.3.0-rc11. With every other app the card goes as before, but never before it has arrived in the middle.
- When no game follows after all, the lockscreen comes back and says "The game didn't open". With a button combination it is asked for again.
- The lockscreen's picture no longer moves when Android shows its bars for a moment.
- If the screen goes off while a game starts, the device is locked as always.
- In the setup on a phone held upright, Back and Next stand clear of Android's own bar and above an open keyboard.

For developers: this version uses kit 39, https://github.com/robsretroroom/firelight_kit/tree/243a43c

## 0.3.0-rc3
**Firelight:** Roost stays on, stays shut, and uses the family's newest kit.

- Closing Roost in the recent apps, or "Clear all", no longer ends the lockscreen. While Roost is on it has no card there, and if the device stops it all the same, it starts again by itself. "Force stop" in Android's settings, done twice within five minutes, turns it off and brings Android's own lockscreen back.
- Home and the recent apps do nothing while Roost is locked, with or without a button combination. For the Home button Roost switches on a small accessibility service of its own. It only listens while Roost is locked and sees no other app. Other accessibility services stay on.
- Nothing shines through any more: the lockscreen's picture in front is fully opaque, also while the device wakes.
- After unlocking you are always back in the app that was open, also when Android brought the launcher to the front meanwhile.
- When root goes away while Roost is locked, Roost opens and turns itself off within seconds.
- The ring round a held button stands clear of the word beside it.
- Starting your last game ends in the same picture Cauldron and Skewer go on with. With "Match Hearth", the Background blur comes from Hearth too. Both need newer versions of those apps.
- The splash plays each time the setup is finished, also after "Run the setup again".
- In the setup on a 4:3 screen Back and Next always stand in the last line.
- The icon is a brighter blue.
- The update check passes over a release without an app in it.
- The log says why Roost ended the last time.

For developers: this version uses kit 38, https://github.com/robsretroroom/firelight_kit/tree/86fb70b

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
