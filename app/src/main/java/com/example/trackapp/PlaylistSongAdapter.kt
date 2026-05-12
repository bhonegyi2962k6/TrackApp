package com.example.trackapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.trackapp.network.PlaylistSong

class PlaylistSongAdapter(
    private val songs: MutableList<PlaylistSong>,
    private val baseUrl: String,
    private val canEdit: Boolean,
    private val onSongClick: (Int, PlaylistSong) -> Unit,
    private val onRemoveClick: (PlaylistSong) -> Unit
) : RecyclerView.Adapter<PlaylistSongAdapter.SongViewHolder>() {

    inner class SongViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgSong: ImageView = itemView.findViewById(R.id.imgSong)
        val txtSongTitle: TextView = itemView.findViewById(R.id.txtSongTitle)
        val txtSongArtist: TextView = itemView.findViewById(R.id.txtSongArtist)
        val btnRemoveSong: TextView = itemView.findViewById(R.id.btnRemoveSong)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_playlist_song, parent, false)
        return SongViewHolder(view)
    }

    override fun getItemCount(): Int = songs.size

    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        val song = songs[position]

        holder.txtSongTitle.text = song.title
        holder.txtSongArtist.text = song.artist_name ?: "Unknown Artist"

        val imageUrl = if (song.thumbnail.isNullOrBlank()) {
            null
        } else if (song.thumbnail.startsWith("http")) {
            song.thumbnail
        } else {
            baseUrl + song.thumbnail
        }

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .placeholder(R.drawable.track_logo_transparent)
            .error(R.drawable.track_logo_transparent)
            .centerCrop()
            .into(holder.imgSong)

        holder.itemView.setOnClickListener {
            onSongClick(position, song)
        }

        holder.btnRemoveSong.visibility = if (canEdit) View.VISIBLE else View.GONE

        holder.btnRemoveSong.setOnClickListener {
            onRemoveClick(song)
        }
    }

    fun updateData(newSongs: List<PlaylistSong>) {
        songs.clear()
        songs.addAll(newSongs)
        notifyDataSetChanged()
    }
}