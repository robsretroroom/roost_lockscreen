#!/usr/bin/env bash
# restart-test.sh: Roost over a restart of the whole device, on the emulator that runs. Root answers late, as Magisk may; the buttons have to reach
# the open app all the time. The debug build takes its root from a shell this test opens (TestRoot.kt).
P=app.hearth.roost.debug; F=/data/data/$P/files; bad=0
sh_() { adb shell "su 0 sh -c '$1'" 2>&1 | tr -d '\r'; }
focus() { adb shell dumpsys window displays | tr -d '\r' | grep -m1 'mCurrentFocus='; }
state() { sh_ "cat $F/guard.json"; }
say() { echo "$(date +%T) $*"; }
want() { local what=$1 re=$2 max=${3:-15} f; for i in $(seq 1 $((max * 2))); do f=$(focus); echo "$f" | grep -qE "$re" && { say "ok: $what"; return; }; sleep 0.5; done; say "::error::$what: the buttons go to $f"; bad=1; }
up() { adb wait-for-device; until [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; do sleep 1; done; }
root_on() { (adb shell "su 0 toybox nc -s 127.0.0.1 -p 5577 -L sh" > /dev/null 2>&1 &); }
other() { adb shell am start -W -a android.settings.SETTINGS > /dev/null; }
power() { adb shell input keyevent "$1"; }
hold() { adb shell input gamepad keyevent --duration 1500 KEYCODE_BUTTON_A; }

adb install -r -g app/build/outputs/apk/debug/app-debug.apk || exit 1
adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb shell settings put secure immersive_mode_confirmations confirmed; adb shell settings put system screen_off_timeout 600000
adb shell am start -W -n $P/app.hearth.roost.MainActivity > /dev/null; sleep 5; adb shell am force-stop $P
U=$(sh_ "stat -c %u $F" | tail -1)
adb shell locksettings set-disabled true
echo '{"on":true,"before":"on"}' > /tmp/guard.json; echo '{"setupDone":true,"tourDone":true,"autoUpdate":false,"confirmLetter":"A"}' > /tmp/settings.json; : > /tmp/test-root
for f in guard.json settings.json test-root; do adb push /tmp/$f /data/local/tmp/$f > /dev/null; sh_ "cp /data/local/tmp/$f $F/$f; chown $U:$U $F/$f; restorecon $F/$f"; done
adb shell am start -W -n $P/app.hearth.roost.MainActivity > /dev/null; sleep 15; sh_ "sync"; say "state before: $(state)"

for turn in 1 2; do
  say "---- restart $turn"; adb reboot; sleep 5; up; say "started"
  other; want "right after the start the buttons reach the open app" 'com.android.settings' 40
  for i in $(seq 1 40); do adb shell dumpsys activity services $P | grep -q LockService && break; sleep 1; done
  adb shell dumpsys activity services $P | grep -q LockService && say "ok: Roost listens again" || { say "::error::Roost doesn't listen after the restart. $(adb shell dumpsys package $P | tr -d '\r' | grep -m1 -oE 'stopped=[a-z]+')"; bad=1; }
  if [ $turn = 1 ]; then
    # no root yet: no lockscreen, nothing in the way, and Roost stays on
    power KEYCODE_SLEEP; sleep 3; power KEYCODE_WAKEUP; want "without root the buttons reach the open app" 'com.android.settings' 20
    sleep 12; state | grep -q '"on":true' && say "ok: Roost is still on" || { say "::error::Roost turned itself off: $(state)"; bad=1; }
  fi
  root_on; sleep 14; other
  for n in 1 2 3; do power KEYCODE_SLEEP; sleep 3; power KEYCODE_WAKEUP; want "the lockscreen has the buttons" 'LockActivity' 20; sleep 1; hold; want "after unlocking the open app has them" 'com.android.settings' 10; done
  # asleep and awake very quickly
  for n in 1 2 3; do power KEYCODE_SLEEP; power KEYCODE_WAKEUP; done; sleep 3; focus | grep -q LockActivity && hold; want "after a quick off and on the open app has them" 'com.android.settings' 10
done
say "the log:"; sh_ "cat $F/log.txt"
[ $bad = 0 ] && say "RESTART TEST: all passed"
exit $bad
