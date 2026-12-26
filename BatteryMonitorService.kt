package com.note20.diagnostics

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class BatteryMonitorService : Service() {

    companion object {
        const val CHANNEL_ID = "note20_battery_monitor_channel"
        const val NOTIFICATION_ID = 2026
        const val PREFS_NAME = "battery_monitor_prefs"
        @Volatile var isRunning = false
    }

    private var lastEventTimeMs = 0L
    private var lastLevel = -1

    // استقبال تغيرات البطارية فقط عند حدوثها (بدون استهلاك معالج أو WakeLock)
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null || context == null) return
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0
            val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

            val now = System.currentTimeMillis()
            val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val editor = prefs.edit()

            if (lastLevel != -1 && lastEventTimeMs > 0L) {
                val deltaPct = lastLevel - level
                val deltaMin = ((now - lastEventTimeMs) / 60000L).coerceAtLeast(0L)
                if (deltaPct > 0 && !isCharging) {
                    val prevDischarged = prefs.getInt("discharged_pct", 0)
                    editor.putInt("discharged_pct", prevDischarged + deltaPct)
                    val prevMinutes = prefs.getLong("discharged_min", 0L)
                    editor.putLong("discharged_min", prevMinutes + deltaMin)
                }
            }

            lastLevel = level
            lastEventTimeMs = now
            editor.putInt("last_level", level)
            editor.putFloat("last_temp", temp.toFloat())
            editor.putInt("last_voltage_mv", voltageMv)
            editor.putBoolean("is_charging", isCharging)
            editor.apply()

            // تحديث الإشعار الدائم الخفيف فقط عند تغير البيانات
            val statusLabel = if (isCharging) "جاري الشحن" else "تفريغ"
            val notifText = "البطارية: $level% | $temp°C | ${voltageMv}mV ($statusLabel)"
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, buildNotification(notifText))
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("جاري المراقبة الخلفية بأقل استهلاك للطاقة..."))
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "مراقبة البطارية الدائمة",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إشعار دائم خفيف لمراقبة البطارية دون استنزاف الطاقة"
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(content: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Note20 Diagnostics")
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }
}
