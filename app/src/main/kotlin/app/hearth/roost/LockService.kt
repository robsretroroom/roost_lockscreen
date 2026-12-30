package app.hearth.roost

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.IBinder
import app.hearth.roost.firelight.FireSounds

/** Listens for the screen while Roost is on: when it goes off, the lockscreen comes up behind it. */
class LockService : Service() {
    private val app get() = application as RoostApp
    private val screen = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { if (i.action == Intent.ACTION_SCREEN_OFF) app.locker.screenOff() else if (i.action == Intent.ACTION_SCREEN_ON) app.locker.screenOn() } }
    /** Asked for beforehand and kept, so the lockscreen has the game at once. */
    private val games by lazy { object : ContentObserver(app.main) { override fun onChange(self: Boolean) = app.locker.readGame() } }

    override fun onBind(i: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate(); Notes.channels(this); runCatching { FireSounds.init(applicationContext) }
        if (Build.VERSION.SDK_INT >= 34) startForeground(Notes.ON, Notes.on(this), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(Notes.ON, Notes.on(this))
        registerReceiver(screen, IntentFilter().apply { addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON) })
        runCatching { contentResolver.registerContentObserver(LastGame.changes, true, games) }; app.locker.readGame()
    }
    /** Android starts it again by itself after a crash. Then the guard has already counted, see [RoostApp]. */
    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int { if (!app.guard.state.on) { stopSelf(); return START_NOT_STICKY }; return START_STICKY }
    /** The settings were closed in the recent apps: Roost goes on listening. A force stop is the helper's part, see [app.hearth.roost.guard.Helper]. */
    override fun onTaskRemoved(i: Intent?) { super.onTaskRemoved(i); if (app.guard.state.on) start(this) }
    override fun onDestroy() { unregisterReceiver(screen); runCatching { contentResolver.unregisterContentObserver(games) }; super.onDestroy() }

    companion object { fun start(c: Context) { runCatching { c.startForegroundService(Intent(c, LockService::class.java)) }.onFailure { (c.applicationContext as RoostApp).log.add("The service didn’t start: ${it.javaClass.simpleName}") } } }
}

/** After a restart of the device, or a new version: listen again. The lockscreen itself waits for the next time the screen goes off, so a restart always gets past it. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { val app = c.applicationContext as RoostApp; app.log.add((if (i.action == Intent.ACTION_BOOT_COMPLETED) "The device started" else "A new version of Roost") + ". " + app.locker.controllers()); if (app.guard.state.on) LockService.start(c) }
}

/** Roost's notifications: the quiet one Android asks for while it listens, and the word when it turned itself off. */
object Notes {
    const val ON = 1; private const val TOLD = 2; private const val QUIET = "on"; private const val LOUD = "told"
    fun channels(c: Context) = c.getSystemService(NotificationManager::class.java).run {
        createNotificationChannel(NotificationChannel(QUIET, "While Roost is on", NotificationManager.IMPORTANCE_MIN)); createNotificationChannel(NotificationChannel(LOUD, "When Roost turned itself off", NotificationManager.IMPORTANCE_HIGH)) }
    private fun open(c: Context) = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
    fun on(c: Context): Notification = Notification.Builder(c, QUIET).setSmallIcon(R.drawable.ic_sign).setContentTitle("Roost is on").setContentText("The lockscreen comes up when the screen goes off").setOngoing(true).setContentIntent(open(c)).build()
    fun tell(c: Context, title: String, text: String) { channels(c); runCatching { c.getSystemService(NotificationManager::class.java).notify(TOLD, Notification.Builder(c, LOUD).setSmallIcon(R.drawable.ic_sign).setContentTitle(title).setContentText(text).setStyle(Notification.BigTextStyle().bigText(text)).setAutoCancel(true).setContentIntent(open(c)).build()) } }
}
