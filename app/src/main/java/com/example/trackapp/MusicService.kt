package com.example.trackapp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

class MusicService : Service() {

    companion object {
        const val CHANNEL_ID = "track_music_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "ACTION_START"
        const val ACTION_PLAY = "ACTION_PLAY"
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_NEXT = "ACTION_NEXT"
        const val ACTION_PREVIOUS = "ACTION_PREVIOUS"
        const val ACTION_STOP = "ACTION_STOP"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        if (MusicPlayerManager.player == null) {
            MusicPlayerManager.player = ExoPlayer.Builder(this).build()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {

            ACTION_START -> {
                MusicPlayerManager.currentUrl = intent.getStringExtra("url") ?: ""
                MusicPlayerManager.currentTitle = intent.getStringExtra("title") ?: "Unknown Title"
                MusicPlayerManager.currentArtist = intent.getStringExtra("artist") ?: "Unknown Artist"
                MusicPlayerManager.currentDescription = intent.getStringExtra("description") ?: ""
                MusicPlayerManager.currentImage = intent.getStringExtra("image") ?: ""
                MusicPlayerManager.currentDuration = intent.getStringExtra("duration") ?: "0:00"

                playUrl(MusicPlayerManager.currentUrl)
                startForeground(NOTIFICATION_ID, buildNotification())
            }

            ACTION_PLAY -> {
                MusicPlayerManager.player?.play()
                updateNotification()
            }

            ACTION_PAUSE -> {
                MusicPlayerManager.player?.pause()
                updateNotification()
            }

            ACTION_NEXT -> {
                playNext()
                updateNotification()
            }

            ACTION_PREVIOUS -> {
                playPrevious()
                updateNotification()
            }

            ACTION_STOP -> {
                MusicPlayerManager.player?.pause()
                updateNotification()
            }
        }

        return START_STICKY
    }

    private fun playUrl(url: String) {
        if (url.isEmpty()) return

        MusicPlayerManager.player?.apply {
            setMediaItem(MediaItem.fromUri(url))
            prepare()
            play()
        }
    }

    private fun playNext() {
        val list = MusicPlayerManager.playlist
        if (list.isEmpty()) return

        MusicPlayerManager.currentIndex = (MusicPlayerManager.currentIndex + 1) % list.size
        val track = list[MusicPlayerManager.currentIndex]
        setCurrentTrack(track)
        playUrl(track.url)
    }

    private fun playPrevious() {
        val list = MusicPlayerManager.playlist
        if (list.isEmpty()) return

        MusicPlayerManager.currentIndex =
            if (MusicPlayerManager.currentIndex - 1 < 0) list.size - 1
            else MusicPlayerManager.currentIndex - 1

        val track = list[MusicPlayerManager.currentIndex]
        setCurrentTrack(track)
        playUrl(track.url)
    }

    private fun setCurrentTrack(track: TrackItem) {
        MusicPlayerManager.currentTitle = track.title
        MusicPlayerManager.currentArtist = track.artist
        MusicPlayerManager.currentDescription = track.description
        MusicPlayerManager.currentImage = track.image
        MusicPlayerManager.currentUrl = track.url
        MusicPlayerManager.currentDuration = track.duration
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, PlayerActivity::class.java)
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val isPlaying = MusicPlayerManager.player?.isPlaying == true

        val playPauseAction = if (isPlaying) {
            NotificationCompat.Action(
                android.R.drawable.ic_media_pause,
                "Pause",
                servicePendingIntent(ACTION_PAUSE, 1)
            )
        } else {
            NotificationCompat.Action(
                android.R.drawable.ic_media_play,
                "Play",
                servicePendingIntent(ACTION_PLAY, 2)
            )
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.empty_splash_icon)
            .setContentTitle(MusicPlayerManager.currentTitle)
            .setContentText(MusicPlayerManager.currentArtist)
            .setContentIntent(openPendingIntent)
            .setOnlyAlertOnce(true)
            .setOngoing(isPlaying)
            .addAction(
                android.R.drawable.ic_media_previous,
                "Previous",
                servicePendingIntent(ACTION_PREVIOUS, 3)
            )
            .addAction(playPauseAction)
            .addAction(
                android.R.drawable.ic_media_next,
                "Next",
                servicePendingIntent(ACTION_NEXT, 4)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, MusicService::class.java).apply {
            this.action = action
        }

        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Track Music Player",
                NotificationManager.IMPORTANCE_HIGH
            )

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}