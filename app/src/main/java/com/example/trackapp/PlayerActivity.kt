package com.example.trackapp

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.method.ScrollingMovementMethod
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.media3.common.Player
import com.bumptech.glide.Glide
import com.google.android.material.floatingactionbutton.FloatingActionButton

class PlayerActivity : AppCompatActivity() {

    private lateinit var btnPlay: FloatingActionButton
    private lateinit var btnNext: ImageView
    private lateinit var btnPrevious: ImageView
    private lateinit var seekBar: SeekBar
    private lateinit var txtCurrentTime: TextView
    private lateinit var txtTotalTime: TextView
    private lateinit var txtTitle: TextView
    private lateinit var txtArtist: TextView
    private lateinit var txtDescription: TextView
    private lateinit var imgArt: ImageView

    private val handler = Handler(Looper.getMainLooper())

    private val updateSeekRunnable = object : Runnable {
        override fun run() {
            val player = MusicPlayerManager.player

            if (player != null) {
                val current = player.currentPosition
                val total = player.duration

                if (total > 0) {
                    seekBar.max = total.toInt()
                    seekBar.progress = current.toInt()
                    txtCurrentTime.text = formatTime(current)
                    txtTotalTime.text = formatTime(total)
                }

                btnPlay.setImageResource(
                    if (player.isPlaying) android.R.drawable.ic_media_pause
                    else android.R.drawable.ic_media_play
                )
            }

            bindCurrentTrack()
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)

        applySystemBarPadding()
        bindViews()
        bindCurrentTrack()
        setupPlayerListener()
        setupClicks()

        handler.post(updateSeekRunnable)
    }

    private fun bindViews() {
        btnPlay = findViewById(R.id.btnMainPlay)
        btnNext = findViewById(R.id.btnNext)
        btnPrevious = findViewById(R.id.btnPrevious)
        seekBar = findViewById(R.id.playerSeekBar)
        txtCurrentTime = findViewById(R.id.txtCurrentTime)
        txtTotalTime = findViewById(R.id.txtTotalTime)
        txtTitle = findViewById(R.id.txtPlayerTitle)
        txtArtist = findViewById(R.id.txtPlayerArtist)
        txtDescription = findViewById(R.id.txtPlayerDescription)
        imgArt = findViewById(R.id.imgAlbumArt)

        // Enable scrolling movement for the description text
        txtDescription.movementMethod = ScrollingMovementMethod()
    }

    private fun bindCurrentTrack() {
        txtTitle.text = MusicPlayerManager.currentTitle
        txtArtist.text = MusicPlayerManager.currentArtist
        txtDescription.text = MusicPlayerManager.currentDescription

        if (MusicPlayerManager.currentDuration.isNotEmpty()) {
            txtTotalTime.text = MusicPlayerManager.currentDuration
        }

        Glide.with(this)
            .load(MusicPlayerManager.currentImage)
            .placeholder(R.drawable.track_logo_transparent)
            .error(R.drawable.track_logo_transparent)
            .into(imgArt)
    }

    private fun setupPlayerListener() {
        MusicPlayerManager.player?.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                btnPlay.setImageResource(
                    if (isPlaying) android.R.drawable.ic_media_pause
                    else android.R.drawable.ic_media_play
                )
            }
        })
    }

    private fun setupClicks() {
        btnPlay.setOnClickListener {
            val player = MusicPlayerManager.player ?: return@setOnClickListener

            val action = if (player.isPlaying) {
                MusicService.ACTION_PAUSE
            } else {
                MusicService.ACTION_PLAY
            }

            startMusicService(action)
        }

        btnNext.setOnClickListener {
            startMusicService(MusicService.ACTION_NEXT)
        }

        btnPrevious.setOnClickListener {
            startMusicService(MusicService.ACTION_PREVIOUS)
        }

        findViewById<ImageView>(R.id.btnClosePlayer).setOnClickListener {
            finish()
        }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    MusicPlayerManager.player?.seekTo(progress.toLong())
                    txtCurrentTime.text = formatTime(progress.toLong())
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun startMusicService(action: String) {
        val intent = Intent(this, MusicService::class.java).apply {
            this.action = action
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun applySystemBarPadding() {
        val root = findViewById<RelativeLayout>(R.id.playerRoot)

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(0, systemBars.top, 0, systemBars.bottom)
            insets
        }
    }

    private fun formatTime(milliseconds: Long): String {
        val totalSeconds = milliseconds / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "$minutes:${seconds.toString().padStart(2, '0')}"
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(updateSeekRunnable)
    }
}