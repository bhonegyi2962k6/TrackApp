package com.example.trackapp

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

@OptIn(UnstableApi::class)
class MoviePlayerActivity : AppCompatActivity() {

    private var player: ExoPlayer? = null

    private lateinit var playerView: PlayerView
    private lateinit var btnClose: ImageView
    private lateinit var btnFullScreen: ImageView
    private lateinit var loading: ProgressBar

    private var movieUrl = ""
    private var movieTitle = "Movie"
    private var isLandscape = false

    private var playbackPosition = 0L
    private var playWhenReady = true

    private lateinit var windowInsetsController: WindowInsetsControllerCompat

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_movie_player)

        windowInsetsController = WindowInsetsControllerCompat(window, window.decorView)

        bindViews()
        getIntentData()
        setupClicks()
        setupBackPress()
        updateScreenMode()

        if (movieUrl.isBlank()) {
            Toast.makeText(this, "Movie URL is empty", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        startPlayer(fixUrl(movieUrl))
    }

    private fun bindViews() {
        playerView = findViewById(R.id.playerView)
        btnClose = findViewById(R.id.btnCloseMovie)
        btnFullScreen = findViewById(R.id.btnFullScreen)
        loading = findViewById(R.id.videoLoading)
    }

    private fun getIntentData() {
        movieUrl = intent.getStringExtra("movie_url")?.trim() ?: ""
        movieTitle = intent.getStringExtra("title") ?: "Movie"

        Log.d("MOVIE_PLAYER_RAW_URL", movieUrl)
    }

    private fun setupClicks() {
        btnClose.setOnClickListener {
            if (isLandscape) {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            } else {
                finish()
            }
        }

        btnFullScreen.setOnClickListener {
            toggleOrientation()
        }

        playerView.setControllerVisibilityListener(
            PlayerView.ControllerVisibilityListener { visibility ->
                btnClose.visibility = visibility
                btnFullScreen.visibility = visibility
            }
        )
    }

    private fun setupBackPress() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isLandscape) {
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                } else {
                    finish()
                }
            }
        })
    }

    private fun toggleOrientation() {
        requestedOrientation = if (isLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)

        isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        updateScreenMode()
    }

    private fun updateScreenMode() {
        isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        if (isLandscape) {
            hideSystemBars()
            playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
        } else {
            showSystemBars()
            playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
        }
    }

    private fun hideSystemBars() {
        windowInsetsController.hide(
            WindowInsetsCompat.Type.statusBars() or
                    WindowInsetsCompat.Type.navigationBars()
        )

        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun showSystemBars() {
        windowInsetsController.show(
            WindowInsetsCompat.Type.statusBars() or
                    WindowInsetsCompat.Type.navigationBars()
        )
    }

    private fun startPlayer(url: String) {
        loading.visibility = View.VISIBLE

        Log.d("MOVIE_PLAYER_FIXED_URL", url)

        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(20000)
            .setReadTimeoutMs(60000)
            .setUserAgent("TrackApp-Android")

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(url))
            .build()

        val mediaSource = ProgressiveMediaSource.Factory(dataSourceFactory)
            .createMediaSource(mediaItem)

        player = ExoPlayer.Builder(this).build().also { exoPlayer ->
            playerView.player = exoPlayer
            playerView.keepScreenOn = true
            playerView.useController = true

            exoPlayer.addListener(object : Player.Listener {

                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_BUFFERING -> {
                            loading.visibility = View.VISIBLE
                        }

                        Player.STATE_READY -> {
                            loading.visibility = View.GONE
                        }

                        Player.STATE_ENDED -> {
                            loading.visibility = View.GONE
                        }

                        Player.STATE_IDLE -> {
                            Log.d("MOVIE_PLAYER_STATE", "IDLE")
                        }
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    loading.visibility = View.GONE

                    Log.e("MOVIE_PLAYER_ERROR", error.errorCodeName, error)

                    Toast.makeText(
                        this@MoviePlayerActivity,
                        "Play failed: ${error.errorCodeName}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })

            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.seekTo(playbackPosition)
            exoPlayer.playWhenReady = playWhenReady
        }
    }

    private fun fixUrl(url: String): String {
        return url.trim()
            .replace("localhost", "192.168.100.77")
            .replace("127.0.0.1", "192.168.100.77")
            .replace(" ", "%20")
    }

    override fun onPause() {
        super.onPause()

        player?.let {
            playbackPosition = it.currentPosition
            playWhenReady = it.playWhenReady
            it.pause()
        }
    }

    override fun onResume() {
        super.onResume()
        updateScreenMode()
    }

    override fun onDestroy() {
        super.onDestroy()
        releasePlayer()
    }

    private fun releasePlayer() {
        player?.let {
            playbackPosition = it.currentPosition
            playWhenReady = it.playWhenReady
            it.release()
        }

        playerView.player = null
        player = null
    }
}