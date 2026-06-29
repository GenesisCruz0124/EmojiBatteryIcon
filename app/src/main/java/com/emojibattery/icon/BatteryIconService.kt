package com.emojibattery.icon

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.ImageView
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat

/**
 * Keeps a persistent notification alive showing a custom emoji battery icon, and optionally
 * a small always-on-top overlay view near the real status bar icon. Android does not allow
 * replacing the real status-bar battery glyph without root, so these are the closest in-app
 * equivalents: the notification icon shows in the shade/quick settings, and the overlay floats
 * beside (not over) the real icon.
 */
class BatteryIconService : Service() {

    private lateinit var prefs: Prefs
    private var receiver: BroadcastReceiver? = null
    private var overlayView: ImageView? = null

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (receiver == null) {
            receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    onBatteryChanged(intent)
                }
            }
            registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }

        val percent = currentLevel()
        startForeground(NOTIFICATION_ID, buildNotification(percent, prefs.emoji))
        syncOverlay(percent)
        return START_STICKY
    }

    override fun onDestroy() {
        receiver?.let { unregisterReceiver(it) }
        receiver = null
        removeOverlay()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun currentLevel(): Int {
        val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }

    private fun onBatteryChanged(batteryIntent: Intent) {
        val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val percent = if (level >= 0 && scale > 0) (level * 100 / scale) else currentLevel()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(percent, prefs.emoji))
        syncOverlay(percent)
        BatteryWidgetProvider.updateAll(this, batteryIntent)
    }

    private fun buildNotification(percent: Int, currentEmoji: String): Notification {
        val color = prefs.colorForLevel(percent)
        val bitmap = BatteryIconRenderer.render(currentEmoji, percent, color)
        val title = "$currentEmoji $percent%"
        val text = if (prefs.serviceEnabled) {
            if (prefs.showPercentage) "Battery at $percent%" else "Custom battery icon active"
        } else {
            "Floating battery icon is active near your status bar"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(IconCompat.createWithBitmap(bitmap))
            .setLargeIcon(bitmap)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
    }

    /** Adds, updates, or removes the floating overlay view depending on the current preference. */
    private fun syncOverlay(percent: Int) {
        if (!prefs.overlayEnabled || !Settings.canDrawOverlays(this)) {
            removeOverlay()
            return
        }
        val view = overlayView ?: addOverlay()
        val color = prefs.colorForLevel(percent)
        view.setImageBitmap(BatteryIconRenderer.render(prefs.emoji, percent, color, sizePx = 128))
    }

    private fun addOverlay(): ImageView {
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val sizePx = (24 * resources.displayMetrics.density).toInt()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = (60 * resources.displayMetrics.density).toInt()
            y = (2 * resources.displayMetrics.density).toInt()
        }
        val view = ImageView(this)
        windowManager.addView(view, params)
        overlayView = view
        return view
    }

    private fun removeOverlay() {
        val view = overlayView ?: return
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager.removeView(view)
        overlayView = null
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Custom battery icon",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows your customized emoji battery icon"
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "emoji_battery_channel"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, BatteryIconService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, BatteryIconService::class.java))
        }

        fun refresh(context: Context, prefs: Prefs) {
            if (prefs.serviceEnabled || prefs.overlayEnabled) start(context) else stop(context)
        }
    }
}
