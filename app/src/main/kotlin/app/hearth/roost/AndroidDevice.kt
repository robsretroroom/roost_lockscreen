package app.hearth.roost

import android.Manifest
import android.app.Activity
import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.text.format.DateFormat
import androidx.core.content.FileProvider
import java.io.File

/** Android itself. [window] is the open window, for what Android wants to show over it. */
class AndroidDevice(private val ctx: Context) : Device {
    var window: Activity? = null
    var askNotes: (() -> Unit)? = null
    override fun h24() = DateFormat.is24HourFormat(ctx)
    override fun battery(): Int? = ctx.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).takeIf { it in 0..100 }

    private fun go(i: Intent): Boolean = runCatching { val w = window; if (w != null) w.startActivity(i) else ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
    private val own get() = Uri.parse("package:${ctx.packageName}")
    override fun hasPin() = ctx.getSystemService(KeyguardManager::class.java).isDeviceSecure
    override fun openSecurity() { if (!go(Intent(Settings.ACTION_SECURITY_SETTINGS))) go(Intent(Settings.ACTION_SETTINGS)) }
    override fun hasOverlay() = Settings.canDrawOverlays(ctx)
    override fun askOverlay() { if (!go(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, own))) go(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)) }
    override fun hasNotifications() = ctx.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    override fun askNotifications() {
        val w = window
        // Android asks at most twice; after that only its own page can change it
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED && w != null && (!asked || w.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) { asked = true; askNotes?.invoke() }
        else go(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
    }
    private var asked: Boolean
        get() = ctx.getSharedPreferences("asked", 0).getBoolean("notes", false)
        set(v) = ctx.getSharedPreferences("asked", 0).edit().putBoolean("notes", v).apply()
    override fun hasInstall() = ctx.packageManager.canRequestPackageInstalls()
    override fun askInstall() { go(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, own)) }

    override fun install(f: File): Boolean = runCatching { go(Intent(Intent.ACTION_VIEW).setDataAndType(FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f), "application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }.getOrDefault(false)
    override fun installed(apk: File): Boolean? = runCatching { val p = ctx.packageManager.getPackageArchiveInfo(apk.path, 0) ?: return null; try { ctx.packageManager.getPackageInfo(p.packageName, 0).longVersionCode >= p.longVersionCode } catch (_: PackageManager.NameNotFoundException) { false } }.getOrNull()
    override fun openPage(url: String) { go(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    override fun copyText(label: String, text: String) = ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text))
    private val vibrator: Vibrator by lazy { ctx.getSystemService(VibratorManager::class.java).defaultVibrator }
    override fun vibrate() { runCatching { if (vibrator.hasVibrator()) vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)) } }
    var pick: (((java.io.InputStream?) -> Unit) -> Unit)? = null
    override fun pickImage(then: (java.io.InputStream?) -> Unit) { pick?.invoke(then) }
    override fun leave() { window?.moveTaskToBack(true) }
    override fun hearthInstalled() = runCatching { ctx.packageManager.getPackageInfo(BuildConfig.HEARTH_PACKAGE, 0); true }.getOrDefault(false)
    // gone with Hearth itself, or an older Hearth that hands over no game
    override fun lastArt(): Art = if (ctx.packageManager.resolveContentProvider(LastGame.uri.authority!!, 0) == null) Art.None else LastGame.art(ctx)
    override fun openArt(address: String) = Uri.parse(address).takeIf { it.scheme == "content" }?.let(ctx.contentResolver::openInputStream)
    override fun asset(name: String): String? = runCatching { ctx.assets.open(name).use { it.readBytes().decodeToString() } }.getOrNull()
}
