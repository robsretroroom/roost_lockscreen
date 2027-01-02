#!/usr/bin/env bash
# lockout-test.sh [without|with]: nobody gets locked out, on the emulator that runs. Roost is locked, and then it is killed, hangs, loses root, loses its Home service or is
# force-stopped, each with and without a combination. Within five seconds nothing of it may be left, and a finger and the real Home button have to work again.
# The buttons come from a gamepad Android itself makes (uinput): "input keyevent" goes past the service that swallows Home. Root comes as in restart-test.sh.
# "without" runs the half without a combination, "with" the one with it, and no word runs both. GitHub runs the halves on two machines at the same time.
case "$#:${1-}" in 0:) HALVES=(without with);; 1:without|1:with) HALVES=("$1");; *) echo "::error::lockout-test.sh runs \"without\" or \"with\" a combination, or both when it gets no word. It got: $*"; exit 1;; esac
# The situations of each half, in their order. Each half has to go through every one of them, or it fails: a new one is added here too
SITUATIONS=(
  "Home and the recent apps do nothing, and the buttons unlock"
  "killed"
  "it hangs, and so does its Home service"
  "root is gone"
  "its Home service is turned off from outside"
  "force-stopped while locked, and once more"
  "the game's app shows its card: the picture stays until then, and not longer"
  "it says so 600 ms after its card is there, as Cauldron and Skewer do at the latest"
  "it says so too late: five seconds stay five seconds"
  "an app that doesn't know the card"
  "the game's app never answers"
  "while the picture waits: Roost is killed"
  "while the picture waits: Roost hangs"
  "while the picture waits: root goes"
  "while the picture waits: the game's app crashes"
  "no game follows"
  "the screen goes off while the picture waits"
  "the last game's artwork is missing: locked, killed, back and unlocked"
  "the last game's artwork is broken: locked, killed, back and unlocked"
  "the last game's artwork is very large: locked, killed, back and unlocked"
  "a restart while it is locked"
)
PASSED="${RUNNER_TEMP:-/tmp}/lockout-passed"; rm -f "$PASSED"
P=app.hearth.roost.debug; T=$P.test; F=/data/data/$P/files; O=$T/app.hearth.roost.other.OtherService; OWN=$P/app.hearth.roost.HomeKeyService; bad=0; LIMIT=5000
sh_() { adb shell "su 0 sh -c '$1'" 2>&1 | tr -d '\r'; }
say() { echo "$(date +%T) $*"; }
step() { RAN+=("$1"); say "---- $1"; }
fail() { echo "::error::$MODE, $*"; bad=1; say "the log:"; sh_ "tail -n 14 $F/log.txt"; adb shell dumpsys window displays | grep -E 'mCurrentFocus|mFocusedApp='; }
focus() { adb shell dumpsys window displays | tr -d '\r' | grep -m1 'mCurrentFocus='; }
waitfor() { local what=$1 max=$2; shift 2; local end=$(($(date +%s) + max)); while [ "$(date +%s)" -le "$end" ]; do "$@" && { say "ok: $what"; return 0; }; sleep 0.3; done; fail "$what"; return 1; }
on() { focus | grep -q "$1"; }; not() { ! "$@"; }
curtain() { adb shell dumpsys window windows | grep -q 'Window{.*RoostCurtain'; }
blocked() { adb shell dumpsys statusbar | tr -d '\r' | grep -oE 'mDisabled1=0x[0-9a-fA-F]+' | cut -d= -f2 | while read -r v; do [ $((v & 0x200000)) != 0 ] && echo yes; done | grep -q yes; }
services() { adb shell settings get secure enabled_accessibility_services | tr -d '\r'; }
has() { services | tr ':' '\n' | grep -qx "$1"; }
bound() { adb shell dumpsys accessibility | tr -d '\r' | sed -n '/Bound services/,/}}/p' | grep -q "$1"; }
stateon() { sh_ "cat $F/guard.json" | grep -q '"on":true'; }
running() { [ -n "$(adb shell pidof $P | tr -d '\r')" ]; }
root_on() { (adb shell "su 0 toybox nc -s 127.0.0.1 -p 5577 -L sh" > /dev/null 2>&1 &); sleep 2; }
root_off() { sh_ "pkill -f \"[n]c -s 127.0.0.1 -p 5577\"; pkill -f \"[n]c 127.0.0.1 5577\""; }
other() { adb shell am start -W -a android.settings.SETTINGS --activity-clear-task > /dev/null 2>&1; }
# pad <ms> <key>...: presses each key of a real gamepad for that long. 304 A, 305 B, 310 L1, 311 R1, 172 Home, 580 recent apps
pad() { local ms=$1 k j='{"id":1,"command":"register","name":"Roost Test Pad","vid":6353,"pid":4660,"bus":"usb","configuration":[{"type":100,"data":[1]},{"type":101,"data":[304,305,307,308,310,311,172,580]}]}
{"id":1,"command":"delay","duration":1500}'; shift
  for k in "$@"; do j="$j
{\"id\":1,\"command\":\"inject\",\"events\":[1,$k,1,0,0,0]}
{\"id\":1,\"command\":\"delay\",\"duration\":$ms}
{\"id\":1,\"command\":\"inject\",\"events\":[1,$k,0,0,0,0]}
{\"id\":1,\"command\":\"delay\",\"duration\":150}"; done
  echo "$j" > /tmp/pad.json; adb push /tmp/pad.json /data/local/tmp/pad.json > /dev/null; sh_ "uinput /data/local/tmp/pad.json" | grep -v '^$' | head -3; }
settings() { on 'com.android.settings'; }
launcher() { focus | grep -qiE 'launcher'; }
# A finger and the real Home button reach what is open, and Android blocks nothing
usable() {
  waitfor "$1: nothing is blocked" 3 not blocked; other; waitfor "$1: the open app has the buttons" 20 settings
  # a row of the list may still be loading under the first tap: up to three, and it says how many it took
  local before n; before=$(focus); for n in 1 2 3; do adb shell input tap $((W / 2)) $((H * (6 - n + 1) / 10)); sleep 2; [ "$(focus)" != "$before" ] && break; done
  [ "$(focus)" != "$before" ] && say "ok: $1: a finger reaches the open app (tap $n)" || fail "$1: a finger does nothing"
  pad 80 172; waitfor "$1: the Home button works" 5 launcher
  has "$O" && bound "Other" && say "ok: $1: the other accessibility service is still on" || fail "$1: the other accessibility service is gone: $(services)"; }
# Locked, awake and drawn, with everything blocked
lock() { other; waitfor "an app is open" 10 settings; adb shell input keyevent KEYCODE_SLEEP; sleep 2; adb shell input keyevent KEYCODE_WAKEUP; waitfor "locked" 15 on LockActivity; waitfor "blocked" 8 blocked; waitfor "the sheet is there" 8 curtain; sleep "${1:-4}"; }
# measured <command>: runs it on the device and counts the milliseconds until neither the sheet nor the lockscreen nor the block is there
measured() { cat > /tmp/m.sh <<'M'
now() { read -r u x < /proc/uptime; echo $(( ${u%.*} * 1000 + 10#${u#*.} * 10 )); }
P=$(pidof app.hearth.roost.debug); t=$(now); eval "$1"
while :; do n=$(( $(now) - t )); [ $n -gt 15000 ] && break
  dumpsys window windows | grep -q "Window{.*RoostCurtain" && continue
  dumpsys window displays | grep -m1 mCurrentFocus= | grep -q LockActivity && continue
  break; done
echo "free after $n"
M
  adb push /tmp/m.sh /data/local/tmp/m.sh > /dev/null; local o n; o=$(adb shell "su 0 sh /data/local/tmp/m.sh '$1'" 2>&1 | tr -d '\r'); n=$(echo "$o" | grep -oE 'free after [0-9]+' | grep -oE '[0-9]+'); say "$2: ${n:-?} ms"
  [ -n "$n" ] && [ "$n" -le $LIMIT ] || fail "$2: free only after ${n:-?} ms ($o)"; }
game() { adb shell settings put global roost_test_game "$1"; adb shell settings put global roost_test_card "$2"; }
# artwork <missing|broken|large> <what the log or the folder has to say>: behind the lockscreen, and everything as without it
artwork() { adb shell settings put global roost_test_art "$1"; cp /tmp/lo/settings.json /tmp/settings.off; sed 's/^{/{"lastArt":true,/' /tmp/settings.off > /tmp/lo/settings.json; fresh; waitfor "$1: Roost has looked at it" 60 "$2"
  lock; curtain && say "ok: $1: with its picture" || fail "$1: without its picture"; pad 80 172 580; sleep 1; on LockActivity && say "ok: $1: still locked" || fail "$1: Home or recent apps got past it"; measured 'kill -9 $P' "$1: Roost is killed"; usable "$1: after it was killed"
  waitfor "$1: Roost is back by itself" 40 running; stateon && say "ok: $1: it is still on" || fail "$1: it turned itself off"; waitfor "$1: with its Home service" 25 has "$OWN"; lock; unlock; waitfor "$1: the buttons unlock" 8 settings; waitfor "$1: nothing of it is left" 3 not curtain; usable "$1: after unlocking"
  [ "$1" = large ] && ! madeit && fail "$1: the copy is gone"; adb shell settings delete global roost_test_art > /dev/null; cp /tmp/settings.off /tmp/lo/settings.json; }
unread() { sh_ "cat $F/log.txt" | grep -q "The artwork couldn.*t be read"; }
madeit() { sh_ "ls $F/artwork" | grep -q "^art-.*png"; }
ingame() { on 'other.FakeGame'; }
# counted: names and counts the situations this half went through
counted() { local i; say "$MODE: ${#RAN[@]} of ${#SITUATIONS[@]} situations"; for i in "${!RAN[@]}"; do say "  $((i + 1)). ${RAN[i]}"; done
  [ "$(printf '%s\n' "${RAN[@]}")" = "$(printf '%s\n' "${SITUATIONS[@]}")" ] || fail "not every situation ran, or not in their order. This differs: $(diff <(printf '%s\n' "${SITUATIONS[@]}") <(printf '%s\n' "${RAN[@]}") | grep '^[<>]' | tr '\n' ' ')"; }
# The buttons that unlock; pads "$X" first where X stands for the game
unlock() { if [ "$MODE" = "with a combination" ]; then pad 1300 "${1:-304}"; sleep 1; pad 80 310 311 311 310; else pad 1300 "${1:-304}"; fi; }
# begin_: holds X, enters the combination, and comes back as soon as the picture waits. All of it on the device, because the picture only waits five seconds
begin_() { local k='{"id":1,"command":"register","name":"Roost Test Pad","vid":6353,"pid":4660,"bus":"usb","configuration":[{"type":100,"data":[1]},{"type":101,"data":[304,305,307,308,310,311,172,580]}]}
{"id":1,"command":"delay","duration":1500}' c=""
  p_() { k="$k
{\"id\":1,\"command\":\"inject\",\"events\":[1,$1,1,0,0,0]}
{\"id\":1,\"command\":\"delay\",\"duration\":$2}
{\"id\":1,\"command\":\"inject\",\"events\":[1,$1,0,0,0,0]}
{\"id\":1,\"command\":\"delay\",\"duration\":$3}"; }
  p_ 307 1300 700; [ "$MODE" = "with a combination" ] && for c in 310 311 311 310; do p_ $c 80 150; done
  echo "$k" > /tmp/pad.json; adb push /tmp/pad.json /data/local/tmp/pad.json > /dev/null
  cat > /tmp/s.sh <<'M'
now() { read -r u x < /proc/uptime; echo $(( ${u%.*} * 1000 + 10#${u#*.} * 10 )); }
sheet() { dumpsys window windows 2>/dev/null | grep -q "Window{.*RoostCurtain"; }
L=/data/data/app.hearth.roost.debug/files/log.txt; P=$(pidof app.hearth.roost.debug)
uinput /data/local/tmp/pad.json > /dev/null 2>&1 &
i=0; until tail -n 1 $L | grep -qE "Waits for the card|app is in front|Freed|Unlocked"; do i=$((i+1)); [ $i -gt 400 ] && { echo "never began: $(tail -n 3 $L)"; exit 1; }; sleep 0.03; done
t=$(now); sheet && echo "it waits"; eval "$1"
while :; do n=$(( $(now) - t )); [ $n -gt 15000 ] && break
  if sheet; then [ "$2" = lock_too ] && grep -q "The game didn" $L && { echo "back after $n"; exit 0; }; continue; fi
  [ "$2" = says ] && gone=$(now)
  dumpsys window displays | grep -m1 mCurrentFocus= | grep -q LockActivity && continue
  break; done
echo "free after $n"
# when the game said that its card is there: its own note, and only one from this start. A report that is still to come is waited for
[ "$2" = says ] && { i=0; while [ $i -lt 30 ]; do said=$(logcat -d -v raw -s RoostFakeGame:I | sed -n "s/^says //p" | tail -n 1); [ "${said:-0}" -gt "$t" ] && { echo "said at $said"; break; }; i=$((i+1)); sleep 0.1; done; echo "gone at $gone"; }
M
  adb push /tmp/s.sh /data/local/tmp/s.sh > /dev/null; adb shell "su 0 sh /data/local/tmp/s.sh '${1:-exit 0}' $2" 2>&1 | tr -d '\r' | grep -v "Broken pipe"; }
# start_ <least ms> <most ms> <what happens meanwhile> <name> [lock_too: the lockscreen may be back instead; says: the picture never goes before the game said so] [most ms after that]
start_() { local o n; o=$(begin_ "$3" "$5"); n=$(echo "$o" | grep -oE '(free|back) after [0-9]+' | grep -oE '[0-9]+'); say "$4: ${n:-?} ms ($(echo "$o" | tr '\n' ' '))"
  if [ "$5" = lock_too ]; then echo "$o" | grep -q "^back after" && say "ok: $4: the lockscreen says so" || { fail "$4: it opened instead"; sh_ "tail -n 12 $F/log.txt"; adb shell "logcat -b events -d | grep -E 'wm_(create|resume|pause|stop|finish|set_resumed|task|on_)' | tail -40 | cut -c1-200"; }; fi
  # the test sees the end of the picture a little late, so the least time still counts too
  if [ "$5" = says ]; then local said gone; said=$(echo "$o" | sed -n 's/^said at //p'); gone=$(echo "$o" | sed -n 's/^gone at //p')
    if [ -z "$said" ] || [ -z "$gone" ]; then fail "$4: no note of when the game said so (${said:-none}), or of when the picture went (${gone:-none})"; elif [ "$gone" -lt "$said" ]; then fail "$4: the picture went $((said - gone)) ms before the game said so"; elif [ -n "$6" ] && [ $((gone - said)) -gt "$6" ]; then fail "$4: the picture went only $((gone - said)) ms after the game said so, wanted $6 at most"; else say "ok: $4: the picture went $((gone - said)) ms after the game said so"; fi; fi
  [ "$1" = 0 ] && [ "$2" != $LIMIT ] || echo "$o" | grep -q "it waits" || fail "$4: the picture didn't wait"
  [ -n "$n" ] && [ "$n" -ge "$1" ] && [ "$n" -le "$2" ] || fail "$4: ${n:-?} ms, wanted $1 to $2"; }
# No game after all: either everything is free, or the lockscreen is there as before and its buttons open it
still() { if on LockActivity; then say "ok: $1: the lockscreen is back"; curtain && say "ok: $1: with its picture" || fail "$1: without its picture"; unlock; waitfor "$1: and the buttons open it" 6 not on LockActivity; fi; waitfor "$1: nothing of it is left" 3 not curtain; usable "$1"; }
# Roost anew, turned on: state files as Roost itself writes them
fresh() {
  # first the helper of the last round, or it would start Roost again
  sh_ "rm -f $F/guard/stay"; sleep 5; adb shell am force-stop $P; root_off > /dev/null; adb shell cmd statusbar send-disable-flag none; adb shell settings put secure enabled_accessibility_services "$O"; adb shell settings put secure accessibility_enabled 1; adb shell locksettings set-disabled true > /dev/null
  sh_ "rm -rf $F/guard $F/log.txt $F/artwork"; root_on; put; adb shell am start -W -n $P/app.hearth.roost.MainActivity > /dev/null; waitfor "its Home service is on, beside the other" 25 has "$OWN"; waitfor "and Android has connected it" 10 bound 'Roost'; }
put() { for f in guard.json settings.json test-root combination.json; do if [ -f /tmp/lo/$f ]; then adb push /tmp/lo/$f /data/local/tmp/$f > /dev/null; sh_ "cp /data/local/tmp/$f $F/$f; chown $U:$U $F/$f; restorecon $F/$f" > /dev/null; else sh_ "rm -f $F/$f"; fi; done; }

# on a slow computer Android's launcher may freeze while Android starts, and its "not responding" window takes every button. Only here, before Roost ever started, is it
# cleared away, and it says so. From then on a frozen window is a failure
thaw() { local n f; adb shell settings put global hide_error_dialogs 1; for n in 1 2 3; do adb shell input keyevent KEYCODE_HOME; f=""; for _ in $(seq 20); do f=$(focus | grep -i 'Not Responding.*launcher') && break; sleep 1; done
  [ -z "$f" ] && { say "before the test: no frozen launcher"; return; }; say "before the test: a frozen launcher was cleared away ($n): $f"; adb shell am force-stop com.google.android.apps.nexuslauncher; sleep 10; done; }
thaw

adb install -r -g app/build/outputs/apk/debug/app-debug.apk > /dev/null || exit 1; adb install -r -g -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk > /dev/null || exit 1
adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb shell settings put secure immersive_mode_confirmations confirmed; adb shell settings put system screen_off_timeout 600000; adb shell wm dismiss-keyguard; adb shell settings put global hide_error_dialogs 1; adb shell input keyevent KEYCODE_BACK
adb shell am start -W -n $P/app.hearth.roost.MainActivity > /dev/null; sleep 4; adb shell am force-stop $P; U=$(sh_ "stat -c %u $F" | tail -1)
read -r W H < <(adb shell wm size | tr -d '\r' | grep -oE '[0-9]+x[0-9]+' | tail -1 | tr x ' '); mkdir -p /tmp/lo
echo '{"setupDone":true,"tourDone":true,"autoUpdate":false,"confirmLetter":"A","animations":true}' > /tmp/lo/settings.json; echo '{"on":true,"before":"on"}' > /tmp/lo/guard.json; : > /tmp/lo/test-root

# the measure itself: without Roost, the Home button and a finger work
MODE="before Roost"; adb shell settings put secure enabled_accessibility_services "$O"; adb shell settings put secure accessibility_enabled 1; adb shell locksettings set-disabled true > /dev/null; other; sleep 15; usable "at first"
[ $bad = 0 ] || { say "the test itself doesn't work here"; exit 1; }

for HALF in "${HALVES[@]}"; do MODE="$HALF a combination"; RAN=()
  say "======== $MODE"; rm -f /tmp/lo/combination.json
  [ "$MODE" = "with a combination" ] && python3 -c "import hashlib,json; s=bytes(range(16)); print(json.dumps({'salt':s.hex(),'hash':hashlib.pbkdf2_hmac('sha256',b'L1 R1 R1 L1',s,60000).hex(),'length':4,'rounds':60000}))" > /tmp/lo/combination.json

  step "Home and the recent apps do nothing, and the buttons unlock"; fresh; lock
  pad 80 172 580 172; sleep 1; on LockActivity && say "ok: still locked" || fail "Home or recent apps got past it"
  sh_ "cat $F/log.txt" | grep -q "Back to the front" && fail "Home reached Android" || say "ok: the Home button never reached Android"
  if [ "$MODE" = "with a combination" ]; then pad 1300 304; sleep 1; on LockActivity && say "ok: it asks" || fail "it opened without the combination"; pad 80 310 311 311 311; sleep 1; on LockActivity && say "ok: a wrong one doesn't open" || fail "a wrong one opened it"; pad 80 310 311 311 310; else pad 1300 304; fi
  waitfor "unlocked, back where it was" 6 settings; usable "after unlocking"

  step "killed"; fresh; lock; measured 'kill -9 $P' "Roost is killed"; usable "after it was killed"
  step "it hangs, and so does its Home service"; fresh; lock; measured 'kill -STOP $P' "Roost hangs"; usable "after it hung"
  waitfor "Roost is back by itself" 40 running; stateon && say "ok: one time is forgiven" || fail "it turned itself off after one time"
  step "root is gone"; fresh; lock; measured 'pkill -f "[n]c -s 127.0.0.1 -p 5577"; pkill -f "[n]c 127.0.0.1 5577"' "root goes"; usable "without root"; stateon && fail "it is still on without root" || say "ok: it turned itself off"
  step "its Home service is turned off from outside"; fresh; lock; adb shell settings put secure enabled_accessibility_services "$O"; sleep 2; waitfor "still there" 5 on LockActivity
  pad 80 172; waitfor "Roost comes back to the front" 8 on LockActivity; sleep 2; pad 1300 304; [ "$MODE" = "with a combination" ] && { sleep 1; pad 80 310 311 311 310; }; waitfor "the buttons still unlock, back where it was" 8 settings; waitfor "nothing of it is left" 3 not curtain; usable "without its Home service"
  step "force-stopped while locked, and once more"; fresh; lock; measured 'am force-stop app.hearth.roost.debug' "Roost is force-stopped"; usable "after the force stop"
  waitfor "the helper starts it again" 20 running; waitfor "with its Home service" 25 has "$OWN"; lock 1; [ "$MODE" = "with a combination" ] || { pad 1300 304; waitfor "and it unlocks" 6 settings; }
  adb shell am force-stop $P; sleep 9; running && fail "stopped twice, and it runs again" || say "ok: stopped twice, it stays off"
  [ "$(adb shell locksettings get-disabled | tr -d '\r')" = false ] && say "ok: Android's own lockscreen is back" || fail "Android's own lockscreen isn't back"; adb shell locksettings set-disabled true > /dev/null; usable "after two force stops"
  step "the game's app shows its card: the picture stays until then, and not longer"; game shows 1; fresh; lock
  adb shell am broadcast -a app.hearth.roost.CARD_SHOWS -p $P > /dev/null; sleep 1; on LockActivity && curtain && say "ok: without a start the broadcast does nothing" || fail "a broadcast from anywhere took the picture away"
  start_ 1700 $LIMIT ':' "the card is there after two seconds" says 1000; waitfor "the game is in front" 4 ingame; waitfor "nothing is blocked" 3 not blocked; usable "after the start"
  step "it says so 600 ms after its card is there, as Cauldron and Skewer do at the latest"; game later 1; fresh; lock; start_ 500 3600 ':' "the card is there, and 600 ms later it says so" says; waitfor "the game is in front" 4 ingame; waitfor "nothing is blocked" 3 not blocked; usable "after a card that says so later"
  step "it says so too late: five seconds stay five seconds"; game toolate 1; fresh; lock; start_ 3500 $LIMIT ':' "too late"; waitfor "the game is in front" 4 ingame; usable "after a card that came too late"
  step "an app that doesn't know the card"; game silent 0; fresh; lock; start_ 0 2500 ':' "the picture goes when its card has arrived"; waitfor "the game is in front" 4 ingame; usable "after a start without the card"
  step "the game's app never answers"; game silent 1; fresh; lock; start_ 3500 $LIMIT ':' "it says nothing"; waitfor "the game is in front" 4 ingame; usable "after no answer"
  step "while the picture waits: Roost is killed"; fresh; lock; start_ 0 $LIMIT 'kill -9 $P' "killed while it waits"; usable "killed while it waited"
  step "while the picture waits: Roost hangs"; fresh; lock; start_ 0 $LIMIT 'kill -STOP $P' "hangs while it waits"; usable "hung while it waited"
  step "while the picture waits: root goes"; fresh; lock; start_ 0 $LIMIT 'pkill -f "[n]c -s 127.0.0.1 -p 5577"; pkill -f "[n]c 127.0.0.1 5577"' "root goes while it waits"; usable "without root while it waited"
  step "while the picture waits: the game's app crashes"; game crashes 1; fresh; lock; start_ 0 $LIMIT ':' "the game's app crashes" lock_too; still "the game crashed"
  step "no game follows"; game closes 1; fresh; lock; start_ 0 $LIMIT ':' "nothing opens" lock_too; still "nothing opened"
  step "the screen goes off while the picture waits"; game silent 1; fresh; lock; begin_ > /dev/null; adb shell input keyevent KEYCODE_SLEEP; sleep 2; adb shell input keyevent KEYCODE_WAKEUP; waitfor "locked as after any other lock" 10 on LockActivity; waitfor "blocked" 5 blocked; sleep 5; on LockActivity && curtain && say "ok: and it stays" || fail "the old start took the new lock away"; unlock; waitfor "unlocked, the game is there" 6 ingame; usable "after the screen went off"
  step "the last game's artwork is missing: locked, killed, back and unlocked"; artwork missing unread
  step "the last game's artwork is broken: locked, killed, back and unlocked"; artwork broken unread
  step "the last game's artwork is very large: locked, killed, back and unlocked"; artwork large madeit
  step "a restart while it is locked"; fresh; lock; sh_ sync; adb reboot; sleep 5; adb wait-for-device; until [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; do sleep 1; done; sleep 15; curtain && fail "the sheet is there after a restart" || say "ok: no sheet"; usable "after the restart"
  counted
done
sh_ "rm -f $F/guard/stay"; sleep 5; adb shell am force-stop $P; root_off > /dev/null
[ $bad = 0 ] && { say "LOCKOUT TEST: all passed (${HALVES[*]})"; printf '%s\n' "${HALVES[@]}" > "$PASSED"; }
exit $bad
