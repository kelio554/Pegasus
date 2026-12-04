package app.pegasus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder

/**
 * Local-only AI bridge. The HTTP socket is bound to 127.0.0.1 by TermuxBridgeServer.
 * No LAN listener, peer discovery, Bluetooth, or device-to-device transport exists here.
 */
class BridgeService : Service() {
    companion object {
        const val ACTION_STOP = "app.pegasus.STOP_BRIDGE"
        private const val CHANNEL_ID = "pegasus_ai_bridge"
        private const val NOTIFICATION_ID = 43823

        @Volatile var isRunning: Boolean = false
            private set
        @Volatile private var current: BridgeService? = null
    }

    private var bridge: TermuxBridgeServer? = null

    override fun onCreate() {
        super.onCreate()
        current = this
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopBridge()
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (bridge?.running != true) {
            val prefs = getSharedPreferences("pegasus", MODE_PRIVATE)
            val pin = prefs.getString("pin", null) ?: (100000..999999).random().toString().also {
                prefs.edit().putString("pin", it).apply()
            }
            val token = prefs.getString("termux_bridge_token", null) ?: TermuxBridgeServer.generateToken().also {
                prefs.edit().putString("termux_bridge_token", it).apply()
            }
            val next = TermuxBridgeServer(this, pin, token)
            try {
                next.start()
                bridge = next
                isRunning = true
            } catch (_: Exception) {
                next.stop()
                bridge = null
                isRunning = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun stopBridge() {
        try { bridge?.stop() } catch (_: Exception) { }
        bridge = null
        isRunning = false
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE)
        else @Suppress("DEPRECATION") stopForeground(true)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pegasus AI control bridge",
                NotificationManager.IMPORTANCE_LOW
            )
            channel.description = "Keeps the local Termux AI-control bridge available."
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID)
        else Notification.Builder(this)
        val stopIntent = Intent(this, BridgeService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(
            this, NOTIFICATION_ID, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return builder.setContentTitle("Pegasus AI bridge is active")
            .setContentText("Local-only control via Termux on this phone.")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopPending)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        stopBridge()
        current = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
