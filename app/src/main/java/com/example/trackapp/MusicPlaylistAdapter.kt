package com.example.trackapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.trackapp.network.MusicPlaylist

class MusicPlaylistAdapter(
    private val playlists: MutableList<MusicPlaylist>,
    private val baseUrl: String,
    private val canEdit: Boolean,
    private val onClick: (MusicPlaylist) -> Unit,
    private val onChangeCover: (MusicPlaylist) -> Unit,
    private val onDelete: (MusicPlaylist) -> Unit
) : RecyclerView.Adapter<MusicPlaylistAdapter.PlaylistViewHolder>() {

    inner class PlaylistViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgCover: ImageView = itemView.findViewById(R.id.imgPlaylistCover)
        val txtName: TextView = itemView.findViewById(R.id.txtPlaylistName)
        val txtTracks: TextView = itemView.findViewById(R.id.txtPlaylistTracks)
        val btnMenu: TextView = itemView.findViewById(R.id.btnPlaylistMenu)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlaylistViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_music_playlist, parent, false)
        return PlaylistViewHolder(view)
    }

    override fun getItemCount(): Int = playlists.size

    override fun onBindViewHolder(holder: PlaylistViewHolder, position: Int) {
        val playlist = playlists[position]

        holder.txtName.text = playlist.playlist_name
        holder.txtTracks.text = "${playlist.total_tracks} TRACKS"

        val cover = playlist.cover_image

        val imageUrl = if (cover.isNullOrBlank()) {
            null
        } else if (cover.startsWith("http")) {
            cover
        } else {
            baseUrl + cover
        }

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .placeholder(R.drawable.track_logo_transparent)
            .error(R.drawable.track_logo_transparent)
            .centerCrop()
            .into(holder.imgCover)

        holder.itemView.setOnClickListener {
            onClick(playlist)
        }

        holder.btnMenu.visibility = if (canEdit) View.VISIBLE else View.GONE

        holder.btnMenu.setOnClickListener {
            val popup = PopupMenu(holder.itemView.context, holder.btnMenu)
            popup.menu.add("Change cover")
            popup.menu.add("Delete playlist")

            popup.setOnMenuItemClickListener { item ->
                when (item.title.toString()) {
                    "Change cover" -> onChangeCover(playlist)
                    "Delete playlist" -> onDelete(playlist)
                }
                true
            }

            popup.show()
        }
    }

    fun updateData(newPlaylists: List<MusicPlaylist>) {
        playlists.clear()
        playlists.addAll(newPlaylists)
        notifyDataSetChanged()
    }
}