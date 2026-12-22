package app.tinks.tink.speaking

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.tinks.tink.MainActivity
import app.tinks.tink.R
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

enum class RemoteMediaCommand {
    TOGGLE_PAUSE,
    SKIP_NEXT,
    REPLAY_CURRENT,
    STOP,
}

object SpeakingServiceBridge {
    private val _commands = MutableSharedFlow<RemoteMediaCommand>(extraBufferCapacity = 8)
    val commands: SharedFlow<RemoteMediaCommand> = _commands

    fun emit(command: RemoteMediaCommand) {
        _commands.tryEmit(command)
    }
}

/**
 * Foreground Service keeping CPU + microphone + audio playback active when the user
 * turns off the phone screen during an eyes-free shadowing loop, and exposing Lock Screen /
 * Bluetooth headset controls via Android `MediaSession`.
 */
class SpeakingHandsFreeService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        setupMediaSession()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                releaseResources()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_CMD_TOGGLE -> {
                SpeakingServiceBridge.emit(RemoteMediaCommand.TOGGLE_PAUSE)
                return START_NOT_STICKY
            }
            ACTION_CMD_NEXT -> {
                SpeakingServiceBridge.emit(RemoteMediaCommand.SKIP_NEXT)
                return START_NOT_STICKY
            }
            ACTION_CMD_REPLAY -> {
                SpeakingServiceBridge.emit(RemoteMediaCommand.REPLAY_CURRENT)
                return START_NOT_STICKY
            }
        }

        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "口语熄屏自动跟读"
        val subtitle = intent?.getStringExtra(EXTRA_SUBTITLE) ?: "满 80 分自动朗读下一句"
        val isPlaying = intent?.getBooleanExtra(EXTRA_IS_PLAYING, true) ?: true

        acquireWakeLockIfNeeded()
        updateMediaSessionState(isPlaying)
        val notification = buildNotification(title, subtitle, isPlaying)

        val hasMicPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        val serviceTypes = if (hasMicPerm) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK or
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        } else {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        }
        runCatching {
            startForeground(NOTIFICATION_ID, notification, serviceTypes)
        }.onFailure {
            runCatching {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        releaseResources()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun setupMediaSession() {
        val session = MediaSession(this, "TinkSpeakingSession")
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() {
                SpeakingServiceBridge.emit(RemoteMediaCommand.TOGGLE_PAUSE)
            }

            override fun onPause() {
                SpeakingServiceBridge.emit(RemoteMediaCommand.TOGGLE_PAUSE)
            }

            override fun onSkipToNext() {
                SpeakingServiceBridge.emit(RemoteMediaCommand.SKIP_NEXT)
            }

            override fun onSkipToPrevious() {
                SpeakingServiceBridge.emit(RemoteMediaCommand.REPLAY_CURRENT)
            }

            override fun onStop() {
                SpeakingServiceBridge.emit(RemoteMediaCommand.STOP)
            }
        })
        session.isActive = true
        mediaSession = session
    }

    private fun updateMediaSessionState(isPlaying: Boolean) {
        val state = PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY or
                    PlaybackState.ACTION_PAUSE or
                    PlaybackState.ACTION_PLAY_PAUSE or
                    PlaybackState.ACTION_SKIP_TO_NEXT or
                    PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                    PlaybackState.ACTION_STOP,
            )
            .setState(
                if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                PlaybackState.PLAYBACK_POSITION_UNKNOWN,
                if (isPlaying) 1.0f else 0.0f,
            )
            .build()
        mediaSession?.setPlaybackState(state)
    }

    private fun buildNotification(title: String, subtitle: String, isPlaying: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val replayPending = serviceActionPendingIntent(1, ACTION_CMD_REPLAY)
        val togglePending = serviceActionPendingIntent(2, ACTION_CMD_TOGGLE)
        val nextPending = serviceActionPendingIntent(3, ACTION_CMD_NEXT)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(openAppIntent)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_previous, "重听", replayPending)
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isPlaying) "暂停" else "继续",
                togglePending,
            )
            .addAction(android.R.drawable.ic_media_next, "下一句", nextPending)
            .build()
    }

    private fun serviceActionPendingIntent(reqCode: Int, action: String): PendingIntent =
        PendingIntent.getService(
            this,
            reqCode,
            Intent(this, SpeakingHandsFreeService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun acquireWakeLockIfNeeded() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TinkSpeaking::HandsFreeLoop").apply {
            setReferenceCounted(false)
            acquire(45 * 60 * 1000L) // 45-minute safety cap
        }
    }

    private fun releaseResources() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
    }

    private fun ensureChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "口语熄屏跟读",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "保持熄屏状态下英语示范朗读与麦克风跟读评分循环"
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "speaking_hands_free_channel"
        private const val NOTIFICATION_ID = 2708
        const val ACTION_START_OR_UPDATE = "app.tinks.tink.speaking.START_OR_UPDATE"
        const val ACTION_STOP = "app.tinks.tink.speaking.STOP"
        private const val ACTION_CMD_TOGGLE = "app.tinks.tink.speaking.CMD_TOGGLE"
        private const val ACTION_CMD_NEXT = "app.tinks.tink.speaking.CMD_NEXT"
        private const val ACTION_CMD_REPLAY = "app.tinks.tink.speaking.CMD_REPLAY"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_SUBTITLE = "extra_subtitle"
        private const val EXTRA_IS_PLAYING = "extra_is_playing"

        fun startOrUpdate(context: Context, title: String, subtitle: String, isPlaying: Boolean) {
            runCatching {
                val intent = Intent(context, SpeakingHandsFreeService::class.java).apply {
                    action = ACTION_START_OR_UPDATE
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_SUBTITLE, subtitle)
                    putExtra(EXTRA_IS_PLAYING, isPlaying)
                }
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.startService(
                    Intent(context, SpeakingHandsFreeService::class.java).setAction(ACTION_STOP),
                )
            }
        }
    }
}
