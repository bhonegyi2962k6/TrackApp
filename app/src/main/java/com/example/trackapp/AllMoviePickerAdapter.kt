package com.example.trackapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.trackapp.network.PlaylistSong

class AllMusicPickerAdapter(
    private val music: MutableList<PlaylistSong>,
    private val baseUrl: String,
    private val onAddClick: (PlaylistSong) -> Unit
) : RecyclerView.Adapter<AllMusicPickerAdapter.MusicViewHolder>() {

    inner class MusicViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgSong: ImageView = itemView.findViewById(R.id.imgSong)
        val txtSongTitle: TextView = itemView.findViewById(R.id.txtSongTitle)
        val txtSongArtist: TextView = itemView.findViewById(R.id.txtSongArtist)
        val btnRemoveSong: TextView = itemView.findViewById(R.id.btnRemoveSong)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MusicViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_playlist_song, parent, false)
        return MusicViewHolder(view)
    }

    override fun getItemCount(): Int = music.size

    override fun onBindViewHolder(holder: MusicViewHolder, position: Int) {
        val song = music[position]

        holder.txtSongTitle.text = song.title
        holder.txtSongArtist.text = song.artist_name ?: "Unknown Artist"
        holder.btnRemoveSong.text = "+"

        Glide.with(holder.itemView.context)
            .load(baseUrl + (song.thumbnail ?: "uploads/default-music.png"))
            .placeholder(R.drawable.track_logo_transparent)
            .error(R.drawable.track_logo_transparent)
            .centerCrop()
            .into(holder.imgSong)

        holder.itemView.setOnClickListener {
            onAddClick(song)
        }

        holder.btnRemoveSong.setOnClickListener {
            onAddClick(song)
        }
    }

    fun updateData(newMusic: List<PlaylistSong>) {
        music.clear()
        music.addAll(newMusic)
        notifyDataSetChanged()
    }
}