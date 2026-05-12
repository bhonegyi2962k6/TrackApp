package com.example.trackapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.trackapp.network.Media
import com.example.trackapp.network.RetrofitClient

class MainAdapter(
    private var mediaList: List<Media>,
    private val layoutResId: Int = R.layout.item_media,
    private val onItemClick: ((Media) -> Unit)? = null
) : RecyclerView.Adapter<MainAdapter.MainViewHolder>() {

    class MainViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val itemImage: ImageView = itemView.findViewById(R.id.itemImage)
        val itemTitle: TextView = itemView.findViewById(R.id.itemTitle)
        val itemInfo: TextView = itemView.findViewById(R.id.itemInfo)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MainViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(layoutResId, parent, false)

        return MainViewHolder(view)
    }

    override fun onBindViewHolder(holder: MainViewHolder, position: Int) {
        val media = mediaList[position]

        holder.itemTitle.text = media.title ?: "Unknown Title"

        val genreOrType = media.genre_name ?: media.media_type ?: "Media"
        val year = media.release_year ?: ""

        holder.itemInfo.text = if (year.isNotBlank()) {
            "$genreOrType • $year"
        } else {
            genreOrType
        }

        val imageUrl = RetrofitClient.imageBaseUrl + (media.thumbnail ?: "")

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .placeholder(R.drawable.empty_splash_icon)
            .error(R.drawable.empty_splash_icon)
            .centerCrop()
            .into(holder.itemImage)

        holder.itemView.setOnClickListener {
            onItemClick?.invoke(media)
        }
    }

    override fun getItemCount(): Int = mediaList.size

    fun updateData(newList: List<Media>) {
        mediaList = newList
        notifyDataSetChanged()
    }
}