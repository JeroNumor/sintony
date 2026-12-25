package app.sintonia

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.IBinder

/** Mantiene viva la app mientras hay algo sonando y muestra los controles. */
class PlaybackService : Service() {
    private val playback get() = (application as App).browser.playback

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Reproducción", NotificationManager.IMPORTANCE_LOW),
        )
        playback.service = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        refresh()
        when (intent?.action) {
            ACTION_TOGGLE -> if (playback.isPlaying) playback.pause() else playback.play()
            ACTION_NEXT -> playback.next()
            ACTION_PREVIOUS -> playback.previous()
        }
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Cerrar la app desde recientes solo la detiene si no está sonando nada.
        if (!playback.isPlaying) stopSelf()
    }

    override fun onDestroy() {
        playback.service = null
        super.onDestroy()
    }

    fun refresh() {
        startForeground(
            NOTIFICATION_ID,
            notification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
    }

    private fun notification(): Notification {
        val playback = playback
        val builder = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_playback)
            .setContentTitle(playback.title ?: "Sintonía")
            .setContentText(playback.artist)
            .setLargeIcon(playback.cover)
            .setContentIntent(Playback.openApp(this))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(playback.isPlaying)

        // Android 13+ dibuja los botones a partir de la sesión; estos son para 10 a 12.
        var count = 0
        fun add(icon: Int, label: String, action: String) {
            builder.addAction(button(icon, label, action))
            count++
        }
        if (playback.canSkipPrevious) {
            add(android.R.drawable.ic_media_previous, "Anterior", ACTION_PREVIOUS)
        }
        if (playback.isPlaying) {
            add(android.R.drawable.ic_media_pause, "Pausar", ACTION_TOGGLE)
        } else {
            add(android.R.drawable.ic_media_play, "Reproducir", ACTION_TOGGLE)
        }
        if (playback.canSkipNext) {
            add(android.R.drawable.ic_media_next, "Siguiente", ACTION_NEXT)
        }

        return builder
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(playback.token)
                    .setShowActionsInCompactView(*IntArray(count) { it }),
            )
            .build()
    }

    private fun button(icon: Int, label: String, action: String): Notification.Action {
        val intent = Intent(this, PlaybackService::class.java).setAction(action)
        val pending = PendingIntent.getService(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        return Notification.Action.Builder(Icon.createWithResource(this, icon), label, pending)
            .build()
    }

    private companion object {
        const val CHANNEL = "playback"
        const val NOTIFICATION_ID = 1
        const val ACTION_TOGGLE = "app.sintonia.TOGGLE"
        const val ACTION_NEXT = "app.sintonia.NEXT"
        const val ACTION_PREVIOUS = "app.sintonia.PREVIOUS"
    }
}
