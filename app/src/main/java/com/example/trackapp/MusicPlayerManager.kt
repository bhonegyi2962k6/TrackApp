package com.example.trackapp

import androidx.media3.exoplayer.ExoPlayer

object MusicPlayerManager {
    var player: ExoPlayer? = null

    var currentTitle: String = "Unknown Title"
    var currentArtist: String = "Unknown Artist"
    var currentDescription: String = ""
    var currentImage: String = ""
    var currentUrl: String = ""
    var currentDuration: String = "0:00"

    var playlist: ArrayList<TrackItem> = arrayListOf()
    var currentIndex: Int = 0
}

data class TrackItem(
    val title: String,
    val artist: String,
    val description: String,
    val image: String,
    val url: String,
    val duration: String
)