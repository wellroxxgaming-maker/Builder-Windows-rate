package com.example.stream

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object StreamSessionBridge {
    private val _isCaptureServiceRunning = MutableStateFlow(false)
    val isCaptureServiceRunning: StateFlow<Boolean> = _isCaptureServiceRunning.asStateFlow()

    fun setRunning(running: Boolean) {
        _isCaptureServiceRunning.value = running
    }
}

class StreamCaptureService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            StreamSessionBridge.setRunning(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        ensureNotificationChannel()
        val profileTitle = intent?.getStringExtra(EXTRA_PROFILE_NAME) ?: "Well Roxx Stream Studio"
        val notification = buildNotification(profileTitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        StreamSessionBridge.setRunning(true)
        return START_STICKY
    }

    override fun onDestroy() {
        StreamSessionBridge.setRunning(false)
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Well Roxx Stream Capture",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Lightweight background screen & stream overlay session"
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(profileTitle: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, StreamCaptureService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Well Roxx Stream Active")
            .setContentText("$profileTitle • Lightweight overlay running")
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "wellroxx_stream_channel"
        const val NOTIFICATION_ID = 4102
        const val ACTION_STOP = "com.example.stream.STOP"
        const val EXTRA_PROFILE_NAME = "profile_name"
    }
}
