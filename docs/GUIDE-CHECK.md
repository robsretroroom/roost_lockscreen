# Roost beside the guide

Checked on 31 December 2026: Roost 0.3.0-rc9 (`b8ad997`) beside `FIRELIGHT.md` on the kit's `main` (its last change: `c98c209`). A report only: nothing in the app was changed for it.

Looked at: all the code that draws, all 159 pictures in `docs/firelight-pictures`, and the tests. Roost has no quick menu, Start menu, search, tips, game lists or empty pages, so there is nothing about them here.

- **"Paul decided it"** stands only where it is in the chat of 31 December, `CLAUDE.md` or `docs/STATUS.md`. **"My own decision (made before this chat)"**: the code or its comments give the reason, and an earlier chat of Roost made it. **"Don't know"**: no reason was found.
- **"Seen in the code only"**: it follows from the code, but nobody has seen it happen yet.
- Shapes: 16:9 is the G2. "Very small 16:9" is 640 × 360. Numbers are the kit's units. Code without a folder is in `app/src/main/kotlin/app/hearth/roost/`, tests are in `app/src/test/kotlin/app/hearth/roost/`.

**8 points in A, 40 in B, 19 in C, 20 in D.**

## A. Different on purpose

### A1. A tour's card stands above its item and covers the header
- **Where:** Tour, cards 2 to 5. 4:3, square, very small 16:9. Controller and touch
- **Guide:** "Tours" (Screens): a solid card beside the item. It doesn't say what to do where there is no room beside it.
- **Now:** Beside the item first, then above, then below, at the full width of 400. Above it, the card covers the clock and, on square, part of the dimmed title. It may come as near as 6 to the top edge instead of 12.
- **Why:** Last card: Paul decided it, 31 December (mockup, then "start"). The others: my own decision, by the same rule, because they covered their item too. Paul got the sheet of pictures before he said yes to rc9.
- **Picture:** `tour5_43`, `tour5_square`, `tour4_43`, `tour4_43_touch`, `tour4_small`
- **Code:** `ui/Tour.kt`, `Tour.Draw`
- **Suggestion:** Keep it, and write the order beside, above, below into the guide.

### A2. Some tour cards are narrower than 400
- **Where:** Tour: cards 2 and 3 on 4:3 and square with a controller, card 5 on very small 16:9
- **Guide:** "Tours" (Screens): "The card is 400 wide."
- **Now:** Where 400 fits nowhere, the card stands beside its item and is as wide as the room: about 383 on very small 16:9, about 300 on 4:3, about 220 on square.
- **Why:** Card 5 at 383: Paul decided it, 31 December (mockup). Cards 2 and 3: my own decision, because at 400 they covered their item. By touch they stay 400.
- **Picture:** `tour5_small`, `tour2_43`, `tour3_43`, `tour2_square`, `tour3_square`
- **Code:** `ui/Tour.kt`, `Tour.Draw` (`slim`)
- **Suggestion:** Keep it, and allow it in the guide. The one of about 220 is the least beautiful: Paul should look at `tour2_square`.

### A3. A tour's card may reach into the air round its item
- **Where:** Tour, card 3. 16:9 with the G2's measures, 4:3
- **Guide:** "Tours" (Screens): the hole is 12 larger than the item.
- **Now:** A card below its item may lie up to 8 inside these 12. The item itself stays free by at least 4.
- **Why:** My own decision, so that card 3 stays exactly where it was on the G2.
- **Picture:** `tour3`
- **Code:** `ui/Tour.kt`, `Tour.Draw` (`below`)
- **Suggestion:** Keep it.

### A4. The settings scroll differently during the tour
- **Where:** Settings cards behind the tour. 4:3, square, very small 16:9
- **Guide:** "The same everywhere", 5: a list only scrolls when the row with the focus would not stand clear.
- **Now:** During the tour a card scrolls only just into view. Without the tour the middle row goes to half of the way.
- **Why:** My own decision: it makes the most room above the item.
- **Picture:** `tour4_43`, `tour4_square`
- **Code:** `ui/SettingsScreens.kt`, `SettingsHome.Draw`
- **Suggestion:** Keep it.

### A5. On tiny square screens the last card still covers its item
- **Where:** Tour, card 5. Square and only about 320 x 320 units
- **Guide:** "Tours" (Screens): a solid card beside the item.
- **Now:** There is no room beside, above or below, so the card lies over the item. No test measures this shape.
- **Why:** Paul decided it, 31 December: it stood in the message with the mockup, before his "start".
- **Picture:** no picture
- **Code:** `ui/Tour.kt`, `Tour.Draw`
- **Suggestion:** Keep it.

### A6. Hints on the lockscreen also without a controller
- **Where:** Lockscreen. Phone upright, 4:3, square, by touch
- **Guide:** "Screen layout", 3: on a narrow screen without a controller there are no hints. "Roost, the lockscreen": "A finger on the hint does the same."
- **Now:** "Hold to unlock" and "Hold to play" always show, with their letters.
- **Why:** My own decision (made before this chat): the hint is the only thing a finger can hold to unlock.
- **Picture:** `lock_phone`, `lock_43`
- **Code:** `ui/LockScreen.kt`, `Bar`
- **Suggestion:** Keep it, and name it as the exception in "Screen layout".

### A7. "Button combination" beside "Combination"
- **Where:** Setup step 3, tour card 3. All shapes
- **Guide:** "Same setting, same name" (Further decisions). "Roost, the lockscreen": the card and its page are called "Combination".
- **Now:** The card, page and tab say "Combination"; the setup and the tour say "Button combination"; the window says "Set a combination".
- **Why:** Paul decided it (docs/STATUS.md, written down on 31 December).
- **Picture:** `setup3`, `tour3`, `settings_combination`, `window_combination`
- **Code:** `ui/SetupScreen.kt`, `Opt("combination")`; `ui/Tour.kt`, `names`
- **Suggestion:** Keep it.

### A8. No pictures with large letters
- **Where:** All screens
- **Guide:** "A new or changed screen": a picture for every screen.
- **Now:** A test compares the pictures at font size 1 and 2 point for point. There is no second set.
- **Why:** Paul decided it (docs/STATUS.md, written down on 31 December).
- **Picture:** no picture
- **Code:** `FitTest.kt`, `letters`
- **Suggestion:** Keep it.

## B. Still to correct

### B1. "Hearth" may stand partly under the hints
- **Where:** Settings cards, focus on "Hearth". 640 to 800 units wide and lower than about 370
- **Guide:** "Settings" (Screens): three cards in a row from 800 wide, else two. "The same everywhere", 5.
- **Now:** The page counts three in a row from 640 on, the kit draws two. So the page scrolls to the wrong place. Seen in the code only; corrected only for the tour.
- **Why:** Don't know; an old mistake. It is on the list in docs/STATUS.md.
- **Picture:** no picture
- **Code:** `ui/SettingsScreens.kt`, `SettingsHome.Draw`
- **Suggestion:** Change it: count as the kit does.

### B2. Rows of setup cards stand 16 apart
- **Where:** Setup, steps 2 and 3. 16:9, 4:3, square, phone sideways
- **Guide:** "Setup" (Screens): "Rows of cards stand 12 apart, in every app and every shape."
- **Now:** 16. Only held upright they stand 12 apart.
- **Why:** Don't know.
- **Picture:** `setup2`, `setup2_43`, `setup2_square`, `setup2_phone_side`
- **Code:** `ui/SetupScreen.kt`, `Cards` (`under`)
- **Suggestion:** Change it to 12.

### B3. "Done" is a glass button
- **Where:** Window of a slider (Background blur, Sound volume). All shapes
- **Guide:** "Dialogs" (Shared parts): no button in a window has the glass look; "Done" in a window that sets something is the main action, in the accent.
- **Now:** "Done" is glass.
- **Why:** Don't know: the rule came on 31 December, after rc9 was built. The kit's status page names it too.
- **Picture:** `window_blur`
- **Code:** `ui/SettingsScreens.kt`, `SliderWindow.Draw`
- **Suggestion:** Change it to the accent.

### B4. The slider has no Cancel
- **Where:** Window of a slider. All shapes
- **Guide:** "Sound volume" (Sounds): "Cancel brings the old one back." "Dialogs": B always cancels.
- **Now:** There is only "Done". B, Back and a tap beside the window keep the new value.
- **Why:** Don't know.
- **Picture:** `window_blur`
- **Code:** `ui/SettingsScreens.kt`, `SliderWindow`
- **Suggestion:** Change it: add "Cancel", and let B bring the old value back.

### B5. The slider's hints leave B out
- **Where:** Window of a slider. With hints
- **Guide:** "Screen layout", 3: a window shows "A Select" and "B Back"; only a window with nothing but Close shows one hint.
- **Now:** Only "A Done".
- **Why:** Don't know.
- **Picture:** `window_blur`
- **Code:** `ui/SettingsScreens.kt`, `SliderWindow.hints`
- **Suggestion:** Change it together with B4.

### B6. A slider pulled by a finger shows and plays nothing on the way
- **Where:** Window of a slider. By touch
- **Guide:** "Sound volume" (Sounds): the new volume is heard while it moves. "Sliders" (Shared parts): Hearth's slider dialog.
- **Now:** The knob follows the finger, but the number and the setting change only when it lets go, and no sound plays. A tap and the controller are right. Seen in the code only.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/Common.kt`, `Position`
- **Suggestion:** Change it.

### B7. No test against glass buttons in windows
- **Where:** Tests
- **Guide:** "Dialogs" (Shared parts): "Each app has a test for this."
- **Now:** There is none, so B3 wasn't noticed.
- **Why:** Don't know: the rule came on 31 December.
- **Picture:** no picture
- **Code:** `FitTest.kt`
- **Suggestion:** Change it: add the test.

### B8. Buttons that cancel sound like A
- **Where:** "Not now", "Later", "Cancel" and "Close" in every window. All shapes, controller and touch
- **Guide:** "Sounds", "A goes up, B goes down": `Back` for buttons that cancel or lead back (Cancel, Close, Back, Not now, Later).
- **Now:** They play `Select`. Only B itself, the header's back button, "Back" in the setup and in the tour, and a tap beside a window play `Back`.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/Windows.kt`, `Question.press`, `UpdateQuestion.press`, `ChangesWindow.press`; `ui/SettingsScreens.kt`, `AboutWindow.press`, `LearnWindow.press`; `ui/CombinationWindow.kt`, "Cancel"
- **Suggestion:** Change it.

### B9. Skipping the tour sounds like A
- **Where:** Tour. Start, and the button "Skip tour"
- **Guide:** "Sounds", "A goes up, B goes down": `Back` for skipping the tour.
- **Now:** Both play `Select`. Only B on the first card plays `Back`.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/Tour.kt`, `press` and `button`; `ui/App.kt`, `App.press`
- **Suggestion:** Change it.

### B10. A tap may go through the tour to the cards behind it
- **Where:** Tour. By touch, all shapes
- **Guide:** "Tours" (Screens): the real focus sits on the card's button; the page behind never gets a press (said there of Start).
- **Now:** Nothing in the tour takes a tap outside its card. A tap on a settings card behind it seems to open that page under the tour. Seen in the code only, not tried.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/Root.kt`, `Over`; `ui/Tour.kt`, `Tour.Draw`; `ui/Focus.kt`, `Modifier.item`
- **Suggestion:** Change it: the tour takes every tap. Test it first.

### B11. Update can be started twice
- **Where:** Settings, System, "Check for updates" while a download runs. All shapes
- **Guide:** "Update" (Shared parts): the download runs in the row.
- **Now:** Pressing the row while it downloads opens the question again, and "Update" there starts a second download into the same file. The checksum still protects the installation. Seen in the code only.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/SettingsScreens.kt`, row `update`; `ui/Updates.kt`, `download`
- **Suggestion:** Change it: no question while a download runs.

### B12. The update's question opens by itself
- **Where:** Settings, System, after "Check for updates" found a version. All shapes
- **Guide:** "Update" (Shared parts): the row says that there is a new version, with a lit ember; A opens the dialog.
- **Now:** After a check that was asked for, the dialog opens at once.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/Updates.kt`, `check`
- **Suggestion:** Change it, or change the guide if Paul likes it: it saves one press.

### B13. "Later" is read aloud as "Not now"
- **Where:** Window of a new version. TalkBack
- **Guide:** "TalkBack" (Further decisions): labels say what is there. "Update": the button is "Later".
- **Now:** The button shows "Later", its label is "Not now".
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/Windows.kt`, `UpdateQuestion.Draw`
- **Suggestion:** Change it to "Later".

### B14. "About this setting" doesn't follow the update
- **Where:** Settings, System, first row. Where the panel shows
- **Guide:** The kit has a text for each state (`FireUpdate.about`): looking, found, downloading.
- **Now:** Always the same own text: "Roost looks on GitHub for a newer version. Nothing is installed without asking you."
- **Why:** Don't know.
- **Picture:** `settings_system`
- **Code:** `ui/SettingsScreens.kt`, row `update`
- **Suggestion:** Change it: take the kit's text.

### B15. Permissions without a reason first, and without a coal
- **Where:** Setup, step 2; Settings, System, Access. All shapes
- **Guide:** "Permissions" (Shared parts): first our own dialog says why (Not now, Continue), then Android asks. After a no: a coal and "Allow in Android settings".
- **Now:** "Display over other apps", "Notifications" and "Install apps" open Android at once. After a no the row says "Not allowed", without a coal. Only the download asks first with our own dialog. The setup's cards do have coals.
- **Why:** Don't know. The setup's cards say in their second line what Android does.
- **Picture:** `setup2_open`; the rows: no picture
- **Code:** `ui/SetupScreen.kt`, `press`; `ui/SettingsScreens.kt`, rows `over`, `notes`, `install`
- **Suggestion:** Change the rows (coal and words). For the setup: change the guide, the step itself is the reason.

### B16. "Root access" can say "Ask"
- **Where:** Settings, System, Access. All shapes
- **Guide:** "Embers" and "Permissions": a row says how it is.
- **Now:** While nobody has asked yet the value is "Ask", which is no state.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/SettingsScreens.kt`, row `root`
- **Suggestion:** Change it, for example to "Not asked yet".

### B17. The rooster's page after a crash is a window
- **Where:** After a crash, at the next start. All shapes
- **Guide:** "Crash" and "Errors" (Shared parts): the error layout, with an icon or the logo; the first button is named by what it does, then "Copy details".
- **Now:** A window over the settings, without a logo: "Copy details" at the left, "Continue" at the right with the focus.
- **Why:** Don't know.
- **Picture:** `window_crash`
- **Code:** `ui/CrashScreen.kt`
- **Suggestion:** Change it to the kit's page (`FireStateScreen`, `FireDimMark`), "Continue" first.

### B18. The line about the controller
- **Where:** Settings, Controls, "Controller". All shapes
- **Guide:** "Screen layout", 3: the line is "Shows button hints or touch buttons"; the panel says "Shows button hints or touch buttons on a narrow screen. On a wide screen the hints always stay."
- **Now:** There is no line, or "Noticed: (name)". The panel says "Auto notices a controller by itself. On always shows the button hints, Off never does on a narrow screen."
- **Why:** Don't know.
- **Picture:** `settings_controls`
- **Code:** `ui/SettingsScreens.kt`, row `pad`
- **Suggestion:** Change both texts.

### B19. The word on B doesn't change on the lockscreen
- **Where:** Lockscreen, asking for the combination. All shapes
- **Guide:** "Screen layout", 3: the word says what the button does there. "Roost, the lockscreen": holding B starts over, or leaves when nothing is entered.
- **Now:** It always says "Hold to start over", also with nothing entered, where it goes back to the start. The window in the settings does change its word.
- **Why:** Don't know.
- **Picture:** `ask_empty`, `ask_half`
- **Code:** `ui/LockScreen.kt`, `Bar`
- **Suggestion:** Change it: "Hold to go back" or "Hold to leave" with nothing entered.

### B20. Select doesn't leave the combination on the lockscreen
- **Where:** Lockscreen, asking for the combination. With a controller
- **Guide:** "Roost, the lockscreen": "Select leaves too."
- **Now:** Select does nothing there. In the window in the settings it leaves.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `Keys.kt`; `LockActivity.kt`, `dispatchKeyEvent`
- **Suggestion:** Change it, or say in the guide that it is meant for the window only.

### B21. The lockscreen's message stays
- **Where:** Lockscreen, "The game didn't open". All shapes
- **Guide:** "Messages at the bottom" (Shared parts): 3 seconds.
- **Now:** It stays until a button is held or the device wakes again.
- **Why:** Don't know.
- **Picture:** `lock_notopened`
- **Code:** `LockModel.kt`, `notOpened`
- **Suggestion:** Keep it and change the guide: with the screen just back, 3 seconds are easily missed.

### B22. The finger's area on a held hint is small
- **Where:** Lockscreen (A, X, B) and the window of the combination (B). By touch
- **Guide:** "Screen layout", 3: a hint's touch area is as high as the bar (56) and reaches halfway to the next.
- **Now:** Only the hint itself, 40 high, can be held: the kit gives the larger area only to hints with an `onClick`. Seen in the code only.
- **Why:** Don't know; it comes from the kit's `FireHoldHint`.
- **Picture:** no picture
- **Code:** `firelight_kit/kit/FireRoost.kt`, `FireHoldHint`; `ui/LockScreen.kt`, `Bar`
- **Suggestion:** Change it in the kit: this is how a finger unlocks.

### B23. A hint "Confirm" that can't confirm yet
- **Where:** Window "Set a combination", fewer than four presses. With hints
- **Guide:** "Screen layout", 3: a hint is only there while its button does something.
- **Now:** "Start Confirm" shows from the first press on. Start then throws away what was entered and says "At least four presses".
- **Why:** Don't know.
- **Picture:** `window_combination`
- **Code:** `ui/CombinationWindow.kt`, `hints` and `finish`
- **Suggestion:** Change it: show it from four presses on, and let Start do nothing before.

### B24. A combination is offered where nobody can enter one
- **Where:** Setup, step 3; Settings, Combination. Without any controller
- **Guide:** "Screen layout", 3: every action on a phone has a touch button. "What a setup asks": only what the app needs.
- **Now:** The card and the row are there without a controller too. A finger can only cancel the window, because the combination has no buttons for a finger.
- **Why:** Don't know.
- **Picture:** `setup3_phone`, `setup_combination_phone`
- **Code:** `ui/SetupScreen.kt`, `Opt("combination")`; `ui/SettingsScreens.kt`, row `set`
- **Suggestion:** Change it: lock it without a controller, with the reason in its line.

### B25. "Last played game" looks on without Hearth
- **Where:** Setup, step 3; Settings, Lockscreen. Without Hearth
- **Guide:** "Embers": a lit ember means on or ready, a coal means missing.
- **Now:** The setup's card says "Needs Hearth" beside a lit ember. The row in the settings has its switch on and says "From Hearth".
- **Why:** Don't know.
- **Picture:** `setup_combination_phone` (the card behind the window); the row: no picture
- **Code:** `ui/SetupScreen.kt`, `Opt("game")`; `ui/SettingsScreens.kt`, row `game`
- **Suggestion:** Change it: a coal, and the row locked with "Needs Hearth".

### B26. Texts speak of the last game without Hearth
- **Where:** Setup, last step; tour, card 1. Without Hearth
- **Guide:** "Screen layout", 3: the words say what a button does there.
- **Now:** "Hold A to unlock, or X to play your last game" and "Hold X to go back to your last game" stand there too when there is no Hearth, or the game is switched off.
- **Why:** Don't know.
- **Picture:** `tour1`, `tour1_phone`; the setup without Hearth: no picture
- **Code:** `ui/SetupScreen.kt`, `text`; `ui/Tour.kt`, `text`
- **Suggestion:** Change it: leave that half out.

### B27. Texts name a button where only a finger is used
- **Where:** Setup, last step; tour, card 1. Phone without a controller
- **Guide:** "A message to finish a step" and "Closing an app" (Shared parts): by touch the words do without the key.
- **Now:** "Hold A until the ring is full." Nothing says that a finger holds the hint.
- **Why:** Don't know.
- **Picture:** `tour1_phone`
- **Code:** `ui/SetupScreen.kt`, `text`; `ui/Tour.kt`, `text`
- **Suggestion:** Change it: by touch "Hold the hint at the bottom right".

### B28. The time in the example is always 21:47
- **Where:** Window "Time" (Settings, Lockscreen). With a 12 hour clock
- **Guide:** "Clock" (Further decisions): follows the phone's 12 or 24 hour setting.
- **Now:** The setup's card says "9:47" there, the window "21:47".
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/SettingsScreens.kt`, row `clock`
- **Suggestion:** Change it.

### B29. A colour written into a screen
- **Where:** Settings, Look and sound: the check mark on the chosen colour. All shapes
- **Guide:** "Colours, type and logos": no colour is written into a screen.
- **Now:** The check mark is always `#2A1B06`. The test that looks for such colours lets this one pass by name.
- **Why:** Don't know.
- **Picture:** `settings_look_hearth_colour`
- **Code:** `ui/SettingsScreens.kt`, `Dots`; `FitTest.kt`, `nothingOfItsOwn`
- **Suggestion:** Change it: take it from the kit, and take the exception out of the test.

### B30. Buttons of a question stand 10 apart
- **Where:** Every question with two buttons. All shapes
- **Guide:** The kit's `FireDialogSpec.BUTTON_GAP`: 12.
- **Now:** 10, because Roost puts them in a row of its own that can wrap.
- **Why:** My own decision (made before this chat): the row wraps on narrow phones. No reason for the 10.
- **Picture:** `window_pin`
- **Code:** `ui/Windows.kt`, `Question.Draw`
- **Suggestion:** Change it to 12.

### B31. Hints on the licences don't fit the back button
- **Where:** Licences and a licence's page, focus on the back button. With a controller
- **Guide:** "Screen layout", 3: a hint is there while its button does something, and its word says what.
- **Now:** On the wide list and on a licence's page there is no hint for A, though it goes back. On the narrow list it says "A Open", though it goes back there.
- **Why:** Don't know.
- **Picture:** `licence_43`
- **Code:** `ui/SettingsScreens.kt`, `LicencesScreen.hints`, `LicencePage.hints`
- **Suggestion:** Change the narrow list. The others can stay: B does the same, one hint is enough.

### B32. Several parts in one licence row, and names cut off
- **Where:** Licences. 16:9
- **Guide:** "Licences" (Shared parts): one row for each part, with its real name and owner. "Long names" (Further decisions): the focused item shows the full name.
- **Now:** "AndroidX and Compose" is one row, "Kotlin, coroutines, serialization" another. On 16:9 both names are cut and don't scroll by with the focus.
- **Why:** Don't know. The cut comes from the kit's page.
- **Picture:** `licences`
- **Code:** `NOTICE.md`; `firelight_kit/kit`, `FireLicences`
- **Suggestion:** Change the rows. Let the names scroll in the kit.

### B33. The message in the setup may lie on the buttons
- **Where:** Setup, on a phone with Android's three buttons at the bottom
- **Guide:** "A message in the setup" (Screens): 12 above the large buttons; it never covers them.
- **Now:** The setup's buttons keep clear of Android's bar, the message doesn't. Android's bars are hidden, so it can only happen while they show. Seen in the code only.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/Root.kt`, `Root` (the message); `ui/SetupScreen.kt`, `Draw`
- **Suggestion:** Change it: the same room for both.

### B34. The tour and the messages don't know the camera
- **Where:** Tour, messages, the lockscreen's message. Phones with a camera in the screen
- **Guide:** "Phones keep clear of the camera" (Further decisions): everything keeps clear; floating cards move in as a whole.
- **Now:** Pages and windows keep clear. A tour's card (as near as 6 to 12 to the edge), the message at the bottom held sideways, and "The game didn't open" under the header don't ask for the camera. Seen in the code only.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/Tour.kt`, `Tour.Draw`; `ui/Root.kt`, `Root`; `ui/LockScreen.kt`, `LockScreen`
- **Suggestion:** Change it.

### B35. The step "Access" is called "Let Roost do its work"
- **Where:** Setup, step 2. All shapes
- **Guide:** "What a setup asks" (Screens): a step's name in the panel fits its title.
- **Now:** The panel says "Access", the title "Let Roost do its work". The last step's text sends people to "the step Access".
- **Why:** Don't know.
- **Picture:** `setup2`
- **Code:** `ui/SetupScreen.kt`, `Step` and `title`
- **Suggestion:** Change it: for example the title "Access for Roost".

### B36. Two sentences on the first step
- **Where:** Setup, step 1, with Hearth. All shapes
- **Guide:** "What a setup asks", 1: what the app is, in one sentence.
- **Now:** "A calm lockscreen for your handheld. Hearth is here too, so Roost can follow it."
- **Why:** Don't know.
- **Picture:** `setup1`
- **Code:** `ui/SetupScreen.kt`, `text`
- **Suggestion:** Keep it, or cut the second sentence in all apps alike.

### B37. The pictures have other names
- **Where:** Tests
- **Guide:** "A new or changed screen": `FirelightShotsTest`, pictures named `real_<screen>`.
- **Now:** The tests are `ShotsLockTest` and `ShotsPagesTest`; the pictures are named after the screen alone, such as `settings_lock`.
- **Why:** Don't know.
- **Picture:** all pictures
- **Code:** `ShotsLockTest.kt`, `ShotsPagesTest.kt`
- **Suggestion:** Keep it: every picture in Roost is drawn by the app's own code. Change the guide.

### B38. No backup of the settings
- **Where:** Settings, System. All shapes
- **Guide:** "Same order everywhere" (Further decisions): Updates, Backup, Access, Help, About, as far as an app has the rows. The guide itself says "Roost has no backup yet."
- **Now:** There is none, so there is none before an update either.
- **Why:** It is under "Later" in docs/STATUS.md: in the Hearth folder, without the combination. Who decided "later": don't know.
- **Picture:** no picture
- **Code:** nothing yet
- **Suggestion:** Paul decides when.

### B39. Dead buttons, once
- **Where:** The whole device, after a restart (rc1)
- **Guide:** "Roost, the lockscreen": nobody is ever locked out.
- **Now:** No physical button worked in any app, touch did. It never came back, and the cause isn't known. Since rc2 Roost checks after unlocking whether the buttons reach the open app.
- **Why:** An open fault in docs/STATUS.md.
- **Picture:** no picture
- **Code:** `Locker.kt`, `buttons`
- **Suggestion:** Keep watching. If it comes back, copy the log before restarting.

### B40. Links in the README point to the work branch
- **Where:** README on `main`
- **Guide:** Nothing.
- **Now:** They point to `firelight-kit` until the full 0.3.0.
- **Why:** It is noted in docs/STATUS.md, under Paul's decisions.
- **Picture:** no picture
- **Code:** `README.md`
- **Suggestion:** Change it with the full 0.3.0.

## C. Unclear in the guide

### C1. The first page has neither a logo nor a back button
- **Where:** Settings cards. All shapes
- **Guide:** "Screen layout", 1: the logo, tabs or a back button at the left. "Settings" (Screens): a round back button and "Settings" on the cards. "Roost, the lockscreen": Roost opens on its settings.
- **Now:** Only the word "Settings". B and Android's back leave the app; a finger has no button for it.
- **Why:** My own decision (made before this chat): Roost has no page behind this one.
- **Picture:** `settings`, `settings_phone`
- **Code:** `ui/SettingsScreens.kt`, `SettingsHome.Draw`
- **Suggestion:** Change the guide: say what an app shows that opens on its settings. The rooster at the left would fit.

### C2. Roost's own logo on its card
- **Where:** Settings cards, "Lockscreen". All shapes
- **Guide:** "Colours, type and logos": `FireMark` in place of an icon where an app names another app. Nothing about the app itself.
- **Now:** The card "Lockscreen" has the rooster in the colour of the icons.
- **Why:** Don't know.
- **Picture:** `settings`
- **Code:** `ui/SettingsScreens.kt`, `settingsPages`
- **Suggestion:** Keep it, and allow it in the guide.

### C3. The time held upright on the lockscreen
- **Where:** Lockscreen. Phone upright
- **Guide:** "Phones keep clear of the camera": the strip has the time at the left and the battery at the right, and the header not again. "Roost, the lockscreen": the header shows the exact time and the battery at the right.
- **Now:** No strip. The header stands below the camera and shows both at the right, with 16 at the sides instead of the strip's 28.
- **Why:** My own decision (made before this chat): Roost's own section counts first.
- **Picture:** `lock_phone`
- **Code:** `ui/LockScreen.kt`, `LockScreen`
- **Suggestion:** Keep it, and say so in the guide.

### C4. Where the card stands on a narrow lockscreen
- **Where:** Lockscreen. Phone upright, 4:3, square
- **Guide:** "Roost, the lockscreen": the clock in the lower left, the game at the lower right. Nothing about screens where they don't fit beside each other.
- **Now:** The card stands below the clock, at the left.
- **Why:** My own decision (made before this chat): there is no room beside each other.
- **Picture:** `lock_43`, `lock_phone`
- **Code:** `ui/LockScreen.kt`, `LockScreen`
- **Suggestion:** Keep it, and write it down.

### C5. No "About this setting" on narrow screens
- **Where:** Settings pages. Phone, 4:3, square
- **Guide:** "Settings" (Screens) and the kit: the panel is not there on narrow screens. Nothing says where its text goes.
- **Now:** Its text is nowhere to be read there, also not that uninstalling can't bring Android's lockscreen back.
- **Why:** My own decision (made before this chat): I followed the kit.
- **Picture:** `settings_lock_43`
- **Code:** `ui/SettingsScreens.kt`, `ABOUT_FROM`
- **Suggestion:** Change the guide, for all apps.

### C6. The panel's width is right in the guide and wrong in the kit
- **Where:** Settings pages. From 760 wide
- **Guide:** "Settings" (Screens): 244 wide in every app. The kit's `FireAboutPanel` is 380 wide by itself.
- **Now:** Roost sets 244 itself.
- **Why:** Paul decided the 244 (docs/STATUS.md, written down on 31 December).
- **Picture:** `settings_combination_small`
- **Code:** `ui/SettingsScreens.kt`, `ABOUT_WIDTH`
- **Suggestion:** Keep it. Put 244 into the kit.

### C7. Lines that are only read answer to A
- **Where:** Settings, Combination, "Good to know"; "Before you uninstall Roost"; "Hearth is not on this device". All shapes
- **Guide:** "Screen layout", 3: no "A Select" on a line that is only read. "Update": pressing always gets an answer (said there of its own row).
- **Now:** They have the focus and the hint "A Select". A shows a message that mostly repeats the line.
- **Why:** Don't know.
- **Picture:** `settings_combination_small`, `settings_lock`
- **Code:** `ui/SettingsScreens.kt`, rows `limits`, `forgot`, `home`, `remove`, `none`
- **Suggestion:** Change it: no hint and no message. The guide should say whether such a row may answer a finger.

### C8. A finger on a locked row gets a message, A doesn't
- **Where:** Rows that Hearth sets. All shapes
- **Guide:** "Screen layout", 3, and the kit's `FireSettingRow`: A does nothing on a locked row. Nothing about a finger.
- **Now:** A does nothing. A tap says "Hearth sets this. See Settings, Hearth".
- **Why:** My own decision (made before this chat): a finger has no panel on a phone that says why.
- **Picture:** `settings_look_hearth`
- **Code:** `ui/SettingsScreens.kt`, `locked`; `ui/App.kt`, `App.press`
- **Suggestion:** Keep it, and write it down for all apps.

### C9. The focus stands on "Cancel", but A doesn't press it
- **Where:** Window "Press the button you use to confirm". With a controller
- **Guide:** "The confirm button is learned by pressing it" (Screens): the window has "Cancel". "Focus": the item with the focus is cream.
- **Now:** "Cancel" has the focus and looks pressable, but A and B are what is being learned. A controller can't cancel; a finger can. In the settings the bar is empty meanwhile.
- **Why:** My own decision (made before this chat): the window takes every A and B.
- **Picture:** `window_learn`, `window_learn_43`, `window_learn_phone`
- **Code:** `ui/SettingsScreens.kt`, `LearnWindow`; `MainActivity.kt`, `dispatchKeyEvent`
- **Suggestion:** Change the guide: say whether this window shows a focus, and whether Start or Select cancels.

### C10. B on the tour's first card ends the tour without a hint
- **Where:** Tour, card 1. With a controller
- **Guide:** "Tours" (Screens): "Start only ends the tour", the first card has "Start Skip tour". Nothing about B there.
- **Now:** B ends the tour. The bar shows only A and Start.
- **Why:** My own decision (made before this chat): two buttons do the same, one hint is enough.
- **Picture:** `tour1`, `tour1_phone_pad`
- **Code:** `ui/Tour.kt`, `back` and `hints`
- **Suggestion:** Keep it, and write it down.

### C11. Where the focus starts in the update's window
- **Where:** Window of a new version. All shapes
- **Guide:** "Dialogs" (Shared parts): on Cancel when the text has to be read first, such as something from the internet. The kit's `FireUpdateDialog`: on "Update".
- **Now:** On "Update", as the kit says, though the points come from GitHub.
- **Why:** My own decision (made before this chat): I followed the kit.
- **Picture:** no picture
- **Code:** `ui/Windows.kt`, `UpdateQuestion`
- **Suggestion:** Keep it, and name it as the exception.

### C12. Messages without an ember
- **Where:** Messages at the bottom, such as "Hearth sets this. See Settings, Hearth". All shapes
- **Guide:** "Messages at the bottom" (Shared parts): a lit ember for done, a coal for failed. The kit also knows neither.
- **Now:** A message that only explains has no ember and no sound.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/App.kt`, `say`
- **Suggestion:** Keep it, and write the third kind down.

### C13. Which messages stay 5 seconds
- **Where:** Messages at the bottom. All shapes
- **Guide:** "Messages at the bottom": one that says what to do may stay for 5 seconds.
- **Now:** The length decides: more than 60 letters stay 5 seconds. So "No root access. Allow Roost in Magisk" goes after 3.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/App.kt`, `say`
- **Suggestion:** Change it: those that say what to do stay 5 seconds.

### C14. Long messages on a phone
- **Where:** Messages at the bottom. Phone upright
- **Guide:** "Messages at the bottom": one line on a pill. Nothing about a text that doesn't fit.
- **Now:** The kit cuts it with "…". Roost's longest have about 60 letters, which probably don't fit on a narrow phone. Not measured.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/App.kt`, `turn`; `ui/SettingsScreens.kt`, `say(...)`
- **Suggestion:** Change the guide: two lines on narrow screens, or a longest length with a test.

### C15. Choices in the setup look like tasks
- **Where:** Setup, step 3. All shapes
- **Guide:** "Tasks inside a setup step" (Screens): coals until done. "Embers": on or off. Nothing about a choice between two cards.
- **Now:** "Time in words" and "Time in numbers" are one choice: the chosen one is lit, the other a coal, as in a picker. "Button combination" is a coal while it is off, though nothing is missing.
- **Why:** Don't know.
- **Picture:** `setup3`, `setup3_phone`
- **Code:** `ui/SetupScreen.kt`, `Step.LOCK`
- **Suggestion:** Keep it, and write it down.

### C16. A card in the setup that is only read
- **Where:** Setup, step 2, "Android's lockscreen". All shapes
- **Guide:** "Setup" (Screens): alternatives are quiet cards without an ember. Nothing about a card that only says something.
- **Now:** It is quiet and has no ember, but looks like the other cards. The focus skips it and a tap does nothing.
- **Why:** Don't know.
- **Picture:** `setup2`, `setup2_open`
- **Code:** `ui/SetupScreen.kt`, `Opt("own")`
- **Suggestion:** Paul decides: the same sentence could stand in the step's text instead.

### C17. Rows with a switch in the setup
- **Where:** Setup, step 1, with Hearth. All shapes
- **Guide:** "What a setup asks", 1, and "The confirm button": there are rows below Hearth's, but the kit has no part for them.
- **Now:** Roost draws them itself: glass, grow focus, the title in one line.
- **Why:** My own decision (made before this chat): the kit has only cards.
- **Picture:** `setup1`, `setup1_pad`
- **Code:** `ui/SetupScreen.kt`, `Row`
- **Suggestion:** Put one such row into the kit, for every app.

### C18. Text size isn't said for Roost
- **Where:** All screens
- **Guide:** "Text size" (Further decisions): Hearth, Cauldron and Wildfire don't follow Android's font size, Ember and Skewer do. Roost isn't named.
- **Now:** Roost doesn't follow it.
- **Why:** My own decision (made before this chat). Paul knows it: he decided how it is tested.
- **Picture:** no picture
- **Code:** `ui/Root.kt`, `Units`
- **Suggestion:** Keep it, and name Roost.

### C19. Wide screens held upright
- **Where:** Every page. 640 units or wider and upright, such as a tablet
- **Guide:** "Held upright" and "narrow" are always meant together. Nothing about a screen that is upright and wide.
- **Now:** The setup draws the panel at the left as on a wide screen, but with the strip for the time at the top. Cards stand two beside each other.
- **Why:** Don't know.
- **Picture:** no picture
- **Code:** `ui/Root.kt`, `Units`; `ui/SetupScreen.kt`, `Draw`
- **Suggestion:** Leave it, and say in the guide whether tablets count.

## D. Not checked

### D1. Settings pages on other shapes
- **Where:** 4:3 has only the page Lockscreen, very small 16:9 only Combination, a phone upright only the cards. Square and phone sideways have none. The cards on 4:3 and square are only seen behind the tour (`tour2_43`, `tour2_square`).
- **Guide:** "A new or changed screen": a picture of every screen and shape
- **Now:** Tests reach every row on 16:9 only.
- **Why:** No picture test was written for it.
- **Picture:** `settings_lock_43`, `settings_combination_small`, `settings_phone`
- **Code:** `ui/SettingsScreens.kt`; `ShotsPagesTest.kt`
- **Suggestion:** A picture of each page on 4:3 and phone upright, one page on square and phone sideways.

### D2. Rows never seen in a picture
- **Where:** System: Access and Help, the row with a new version, its download, "Up to date", "No connection", the badge "Update". Hearth: the page without Hearth.
- **Guide:** "Update", "Permissions" (Shared parts)
- **Now:** Read in the code only.
- **Why:** No picture test was written for it.
- **Picture:** no picture
- **Code:** `ui/SettingsScreens.kt`, `settingsPages`; `ui/Updates.kt`
- **Suggestion:** Pictures of them.

### D3. Windows without a picture
- **Where:** The new version, "Let Roost install apps?", the choices Time, Controller and Button layout, the sound volume, changing and removing a combination ("Your combination", "Your new combination").
- **Guide:** "Dialogs", "Update" (Shared parts)
- **Now:** A test opens every window on very small 16:9 and on a small phone and checks that nothing is cut off. How they look was not seen.
- **Why:** No picture test was written for it.
- **Picture:** no picture
- **Code:** `ui/Windows.kt`; `FitTest.kt`, `fit`
- **Suggestion:** Pictures of them.

### D4. Windows on 4:3, square and phones
- **Where:** Only the confirm button, its letter, the setup's windows and "What changed" have pictures there (`window_learn_43`, `window_letter_phone`, `setup_window_43`, `camera_window`). Square has none.
- **Guide:** "Dialogs" (Shared parts); "Screen layout"
- **Now:** The test in D3 covers two shapes, not 4:3 and square.
- **Why:** No picture test was written for it.
- **Picture:** see What
- **Code:** `ui/Windows.kt`; `FitTest.kt`, `fit`
- **Suggestion:** Add 4:3 and square to the test.

### D5. Messages at the bottom
- **Where:** None has a picture. Only the lockscreen's message has one on 16:9 (`lock_notopened`), none under the header on narrow screens.
- **Guide:** "Messages at the bottom" (Shared parts)
- **Now:** Read in the code only.
- **Why:** No picture test was written for it.
- **Picture:** `lock_notopened`
- **Code:** `ui/App.kt`, `say`; `ui/Root.kt`, `Root`
- **Suggestion:** Pictures on 16:9 and phone upright, also with the longest text.

### D6. The setup's steps on other shapes
- **Where:** Step 1 with Hearth's rows, step 3 on 4:3, square and sideways, step 4 anywhere but 16:9.
- **Guide:** "Setup" (Screens)
- **Now:** Tests check the large buttons and the way through on these shapes, not the look.
- **Why:** No picture test was written for it.
- **Picture:** no picture
- **Code:** `ui/SetupScreen.kt`
- **Suggestion:** Pictures of steps 3 and 4 on 4:3 and square.

### D7. The lockscreen on other shapes
- **Where:** 4:3 and phone upright have the clock in words with the card, resting. Without pictures there: the combination, the numbers, a held button, the start of a game, an own picture. Square and phone sideways have none at all. A combination of eight has none anywhere.
- **Guide:** "Roost, the lockscreen"
- **Now:** The clock beside the card is measured in a test on 16:9 only.
- **Why:** No picture test was written for it.
- **Picture:** `lock_43`, `lock_phone`; the others: no picture
- **Code:** `ui/LockScreen.kt`; `ShotsLockTest.kt`
- **Suggestion:** Pictures of the combination on 4:3 and phone upright, the resting lockscreen on square and sideways.

### D8. Licences and splash on other shapes
- **Where:** Licences: none on square or sideways, none in Light and AMOLED. Splash: only 16:9.
- **Guide:** "Licences" (Shared parts); "Splash" (Screens)
- **Now:** Read in the code only.
- **Why:** No picture test was written for it.
- **Picture:** `licences`, `licences_43`, `licences_phone`, `splash_78`
- **Code:** `ui/SettingsScreens.kt`, `LicencesScreen`; `ui/Root.kt`, `Splash`
- **Suggestion:** Low priority.

### D9. Themes and accents
- **Where:** Flare: only the lockscreen (`lock_words_flare`). The tour in Light: only card 2. Windows, licences and the tour have none in AMOLED. Of the other accents only the colour Hearth hands over in the tests is seen.
- **Guide:** "Colours, type and logos"
- **Now:** Colours come from the kit, and a test looks for others.
- **Why:** No picture test was written for it.
- **Picture:** `lock_words_flare`, `tour2_light`
- **Code:** `ui/App.kt`, `pal`
- **Suggestion:** Settings and one window in Flare, on Dark and Light.

### D10. The camera in the screen
- **Where:** Only the settings cards and one window, held upright (`camera_settings`, `camera_window`). None for the lockscreen, setup and tour, and none held sideways.
- **Guide:** "Phones keep clear of the camera" (Further decisions)
- **Now:** See B34.
- **Why:** No picture test was written for it.
- **Picture:** `camera_settings`, `camera_window`
- **Code:** `ui/Root.kt`; `ui/LockScreen.kt`; `ui/Tour.kt`
- **Suggestion:** Pictures of the lockscreen upright and the tour sideways, with a camera.

### D11. What Android draws
- **Where:** The start screen in the four themes, the app icon, the notifications.
- **Guide:** "Android's start screen" (Screens)
- **Now:** No picture test can draw them.
- **Why:** Only a real device can show it.
- **Picture:** no picture
- **Code:** `app/src/main/res`; `LockService.kt`
- **Suggestion:** Paul looks at them once on the G2.

### D12. Everything that moves
- **Where:** The ring and the light while holding, the card gliding to the middle, tabs, scrolling, focus, splash. Pictures show single moments. Animations off is only tested in parts.
- **Guide:** "Focus"; "Roost, the lockscreen"
- **Now:** Not looked at in motion.
- **Why:** Only a real device can show it.
- **Picture:** single moments, such as `lock_hold_a`, `lock_starting`
- **Code:** `ui/LockScreen.kt`; `ui/Root.kt`
- **Suggestion:** Paul on the G2.

### D13. How the sounds sound
- **Where:** Which sound plays was read in the code. A test measures the splash's loudness.
- **Guide:** "Sounds"
- **Now:** Not heard.
- **Why:** Only a real device can show it.
- **Picture:** no picture
- **Code:** `ui/App.kt`, `Sounds`; `OffSound.kt`
- **Suggestion:** Paul on the G2.

### D14. TalkBack
- **Where:** Labels were read in the code. No screen was heard with it.
- **Guide:** "TalkBack" (Further decisions)
- **Now:** Not tried.
- **Why:** No one has tried it.
- **Picture:** no picture
- **Code:** `ui/Focus.kt`, `Modifier.item`
- **Suggestion:** Try the settings once with TalkBack.

### D15. Only Paul can try it: the last game
- **Where:** With a game open: "STILL RUNNING", and holding A goes back to it. From Hearth: the card with X, every time.
- **Guide:** "Roost, the lockscreen": a game's app is still open
- **Now:** From rc8, no answer yet.
- **Why:** Only a real device can show it.
- **Picture:** `lock_gameopen`, `lock_words`
- **Code:** `LastGame.kt`; `WhichApp.kt`
- **Suggestion:** If the card is missing, copy the log.

### D16. Only Paul can try it: starting a game
- **Where:** Hold X with the newest Hearth, Cauldron and Skewer: no gap, no jump, no flash.
- **Guide:** "Handover from Roost" (Screens)
- **Now:** From rc4, no answer yet.
- **Why:** Only a real device can show it.
- **Picture:** `lock_starting`
- **Code:** `Curtain.kt`; `Locker.kt`
- **Suggestion:** Say which app was used.

### D17. Only Paul can try it: the power button's sound
- **Where:** Is it heard in full before the G2 sleeps, also over a game? Is it silent when the screen goes off by itself?
- **Guide:** "Sounds": `Back` when the power button turns the screen off
- **Now:** From rc5, no answer yet.
- **Why:** Only a real device can show it.
- **Picture:** no picture
- **Code:** `OffSound.kt`
- **Suggestion:** The log says what the G2 named as the reason.

### D18. Only Paul can try it: Home and the recent apps
- **Where:** "Clear all" in the recent apps (Roost has to come back by itself), and the real Home button while locked.
- **Guide:** "Roost, the lockscreen": nobody is ever locked out
- **Now:** From rc3, no answer yet.
- **Why:** Only a real device can show it.
- **Picture:** no picture
- **Code:** `HomeKeyService.kt`; `Locker.kt`
- **Suggestion:** First without a combination.

### D19. Only Paul can try it: the setup
- **Where:** By touch and with the controller: the large buttons, the key in "Back", a combination set inside the setup, the splash and its sound.
- **Guide:** "Setup" (Screens)
- **Now:** From rc3, rc6 and rc7, no answer yet.
- **Why:** Only a real device can show it.
- **Picture:** `setup2_pad`, `setup_combination`
- **Code:** `ui/SetupScreen.kt`; `ui/CombinationWindow.kt`
- **Suggestion:** Settings, System, "Run the setup again".

### D20. Never on a real phone, a real 4:3 or a real square device
- **Where:** Pictures and tests only. Roost needs root there too.
- **Guide:** "Screen layout"
- **Now:** Not tried, as far as I know.
- **Why:** Only a real device can show it.
- **Picture:** all pictures of these shapes
- **Code:** the whole app
- **Suggestion:** Say so in the README until someone has.
