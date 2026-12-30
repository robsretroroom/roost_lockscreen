package app.hearth.roost.guard

import java.io.File

/**
 * The small helper outside Roost's own process. Some devices force-stop an app when its card is closed in the recent apps, and then Android starts nothing of it
 * any more, not even after a restart. While Roost is on, this shell of its own looks for that and starts Roost's service again.
 *
 * Stopped twice within five minutes, it lets Roost be: "Force stop" in Android's settings, done twice, always is a way out. Then, and when Roost was removed
 * from the device, it puts Android's own lockscreen back as it was. It ends as soon as Roost is turned off, or a newer helper took its place.
 *
 * In Roost's folder: `stay` (the number of the helper that counts; gone when Roost is off), `last` (when it had to start Roost, in seconds since the
 * device started) and `gaveup`. Roost makes all three itself, so that it may read and empty them.
 */
object Helper {
    const val SPAN = 300
    private const val BACK = "[ \"\$B\" = on ] && locksettings set-disabled false"
    /** $1 Roost's folder, $2 its package, $3 the helper's number, $4 how Android's lockscreen was, $5 Roost's process, $6 seconds between two looks. */
    const val SCRIPT = "D=\$1; A=\$2; T=\$3; B=\$4; P=\$5; W=\$6; n=0; " +
        "while :; do sleep \$W; n=\$((n+1)); " +
        "[ -d \$D ] || { $BACK; exit 0; }; " +
        "[ -f \$D/stay ] || exit 0; t=; read -r t < \$D/stay; [ \"\$t\" = \"\$T\" ] || exit 0; " +
        "[ -d /proc/\$P ] && [ \$((n%10)) -ne 0 ] && continue; " +
        "p=\$(pidof \$A); [ -n \"\$p\" ] && { P=\${p%% *}; continue; }; " +
        // gone without a force stop: Android itself starts it again
        "dumpsys package \$A | grep -q \" stopped=true\" || continue; " +
        "read -r u x < /proc/uptime; u=\${u%%.*}; l=; read -r l < \$D/last; " +
        "if [ -n \"\$l\" ] && [ \$l -le \$u ] && [ \$((u-l)) -le $SPAN ]; then " +
        "echo \$T > \$D/gaveup; $BACK; cmd notification post -S bigtext -t \"Roost turned itself off\" roost \"It was stopped twice within five minutes. Open Roost to turn it on again.\"; exit 0; fi; " +
        "echo \$u > \$D/last; am start-foreground-service --user current -n \$A/app.hearth.roost.LockService; done"

    fun start(dir: String, app: String, number: Int, before: String, pid: Int, wait: Int = 3) = "setsid sh -c '$SCRIPT' roost-stay $dir $app $number $before $pid $wait > /dev/null 2>&1 < /dev/null &"
}

/** The helper, from Roost's side. */
class Stay(private val dir: File, private val app: String, private val root: Root, private val log: Log, private val pid: () -> Int) {
    private val stay = File(dir, "stay"); private val last = File(dir, "last"); private val gaveup = File(dir, "gaveup")
    private fun read(f: File) = runCatching { f.readText().trim() }.getOrDefault("")

    /** Starts one for this process; an older one sees the new number and ends. [before]: how Android's lockscreen was, "on" or "off". */
    @Synchronized fun start(before: String): Boolean {
        dir.mkdirs(); val number = (System.nanoTime() / 1000 % 1_000_000_000).toInt().coerceAtLeast(1)
        runCatching { if (!last.isFile) last.writeText(""); if (!gaveup.isFile) gaveup.writeText(""); stay.writeText("$number\n") }
        return root.stay(dir.path, app, number, if (before == "on") "on" else "off", pid()).also { if (!it) log.add("The helper didn’t start") }
    }
    @Synchronized fun stop() { stay.delete() }
    /** It started Roost again after a force stop, this long after the device started. Empty: never. */
    fun lastTime(): String = read(last)
    /** The person stopped Roost twice, and the helper let it be. True once. */
    fun gaveUp(): Boolean = read(gaveup).isNotEmpty().also { if (it) runCatching { gaveup.writeText(""); last.writeText("") } }
}
