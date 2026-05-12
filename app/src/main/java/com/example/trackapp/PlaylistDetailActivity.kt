package com.example.trackapp

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.trackapp.network.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class PlaylistDetailActivity : AppCompatActivity() {

    private lateinit var root: LinearLayout
    private lateinit var txtPlaylistTitle: TextView
    private lateinit var txtSongCount: TextView
    private lateinit var btnAddMusic: Button
    private lateinit var progress: ProgressBar
    private lateinit var txtEmptySongs: TextView
    private lateinit var recyclerSongs: RecyclerView
    private lateinit var prefs: SharedPreferences
    private lateinit var imgProfile: ImageView

    private lateinit var adapter: PlaylistSongAdapter
    private val songs = mutableListOf<PlaylistSong>()

    private var playlistId: Int = 0
    private var playlistName: String = "Playlist"
    private var canEdit: Boolean = false

    private val baseUrl = "http://192.168.100.77/track_api/"
    private val activeColor = Color.parseColor("#E91E63")
    private val normalColor = Color.parseColor("#8A8A8A")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("TrackAppPrefs", MODE_PRIVATE)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_playlist_detail)

        playlistId = intent.getIntExtra("playlist_id", 0)
        playlistName = intent.getStringExtra("playlist_name") ?: "Playlist"
        canEdit = intent.getBooleanExtra("can_edit", false)

        bindViews()
        setupHeaderProfileImage()
        applyInsets()
        setupBottomNav()
        setupRecycler()

        txtPlaylistTitle.text = playlistName

        btnAddMusic.visibility = if (canEdit) View.VISIBLE else View.GONE

        btnAddMusic.setOnClickListener {
            showAddMusicDialog()
        }

        loadPlaylistSongs()
    }

    override fun onResume() {
        super.onResume()

        if (::prefs.isInitialized && ::imgProfile.isInitialized) {
            setupHeaderProfileImage()
        }

        loadPlaylistSongs()
    }

    private fun bindViews() {
        root = findViewById(R.id.playlistDetailRoot)
        txtPlaylistTitle = findViewById(R.id.txtPlaylistTitle)
        txtSongCount = findViewById(R.id.txtSongCount)
        btnAddMusic = findViewById(R.id.btnAddMusic)
        progress = findViewById(R.id.progressPlaylistSongs)
        txtEmptySongs = findViewById(R.id.txtEmptySongs)
        recyclerSongs = findViewById(R.id.recyclerPlaylistSongs)
        imgProfile = findViewById(R.id.imgProfile)
    }

    private fun setupHeaderProfileImage() {
        val profileImage = prefs.getString("profile_image", null)
        val imageUrl = makeImageUrl(profileImage)

        Glide.with(this)
            .load(imageUrl)
            .placeholder(R.drawable.empty_splash_icon)
            .error(R.drawable.empty_splash_icon)
            .circleCrop()
            .into(imgProfile)

        imgProfile.setOnClickListener {
            val userId = prefs.getInt("user_id", 0)

            if (userId == 0) {
                Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, LoginActivity::class.java))
            } else {
                startActivity(Intent(this, ProfileActivity::class.java))
            }
        }
    }

    private fun applyInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }
    }

    private fun setupRecycler() {
        adapter = PlaylistSongAdapter(
            songs = songs,
            baseUrl = baseUrl,
            canEdit = canEdit,
            onSongClick = { position, song ->
                playPlaylistSong(position, song)
            },
            onRemoveClick = { song ->
                confirmRemoveSong(song)
            }
        )

        recyclerSongs.layoutManager = LinearLayoutManager(this)
        recyclerSongs.adapter = adapter
    }

    private fun loadPlaylistSongs() {
        progress.visibility = View.VISIBLE
        txtEmptySongs.visibility = View.GONE

        RetrofitClient.apiService.getPlaylistSongs(playlistId)
            .enqueue(object : Callback<PlaylistSongsResponse> {
                override fun onResponse(
                    call: Call<PlaylistSongsResponse>,
                    response: Response<PlaylistSongsResponse>
                ) {
                    progress.visibility = View.GONE

                    if (response.isSuccessful && response.body()?.success == true) {
                        val result = response.body()?.songs ?: emptyList()

                        songs.clear()
                        songs.addAll(result)

                        adapter.updateData(result)

                        txtSongCount.text = "${result.size} SONGS"

                        txtEmptySongs.visibility =
                            if (result.isEmpty()) View.VISIBLE else View.GONE
                    } else {
                        adapter.updateData(emptyList())
                        txtSongCount.text = "0 SONGS"
                        txtEmptySongs.visibility = View.VISIBLE
                        txtEmptySongs.text = "No songs in this playlist yet"
                    }
                }

                override fun onFailure(call: Call<PlaylistSongsResponse>, t: Throwable) {
                    progress.visibility = View.GONE
                    txtEmptySongs.visibility = View.VISIBLE
                    txtEmptySongs.text = "Failed to load songs"

                    Toast.makeText(
                        this@PlaylistDetailActivity,
                        t.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun playPlaylistSong(position: Int, song: PlaylistSong) {
        val trackList = ArrayList<TrackItem>()

        songs.forEach {
            trackList.add(
                TrackItem(
                    title = it.title,
                    artist = it.artist_name ?: "Unknown Artist",
                    description = it.description ?: "",
                    image = makeImageUrl(it.thumbnail),
                    url = makeImageUrl(it.file_path),
                    duration = it.duration ?: "0:00"
                )
            )
        }

        if (trackList.isEmpty()) {
            Toast.makeText(this, "No songs to play", Toast.LENGTH_SHORT).show()
            return
        }

        MusicPlayerManager.playlist = trackList
        MusicPlayerManager.currentIndex = position

        val selectedTrack = trackList[position]

        val serviceIntent = Intent(this, MusicService::class.java).apply {
            action = MusicService.ACTION_START
            putExtra("url", selectedTrack.url)
            putExtra("title", selectedTrack.title)
            putExtra("artist", selectedTrack.artist)
            putExtra("description", selectedTrack.description)
            putExtra("image", selectedTrack.image)
            putExtra("duration", selectedTrack.duration)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }

        startActivity(Intent(this, PlayerActivity::class.java))
    }

    private fun makeImageUrl(path: String?): String {
        if (path.isNullOrBlank()) return baseUrl + "uploads/default-music.png"
        return if (path.startsWith("http")) path else baseUrl + path
    }

    private fun showAddMusicDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_music, null)
        val recyclerAllMusic = dialogView.findViewById<RecyclerView>(R.id.recyclerAllMusic)
        val progressAddMusic = dialogView.findViewById<ProgressBar>(R.id.progressAddMusic)
        val txtEmptyMusic = dialogView.findViewById<TextView>(R.id.txtEmptyMusic)

        val allMusic = mutableListOf<PlaylistSong>()

        val musicAdapter = AllMusicPickerAdapter(
            music = allMusic,
            baseUrl = baseUrl
        ) { song ->
            addSongToPlaylist(song)
        }

        recyclerAllMusic.layoutManager = LinearLayoutManager(this)
        recyclerAllMusic.adapter = musicAdapter

        val dialog = AlertDialog.Builder(this)
            .setTitle("Add Music")
            .setView(dialogView)
            .setNegativeButton("CLOSE", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(activeColor)
        }

        dialog.show()

        progressAddMusic.visibility = View.VISIBLE
        txtEmptyMusic.visibility = View.GONE

        RetrofitClient.apiService.getAllMusicForPlaylist(playlistId)
            .enqueue(object : Callback<AllMusicResponse> {
                override fun onResponse(
                    call: Call<AllMusicResponse>,
                    response: Response<AllMusicResponse>
                ) {
                    progressAddMusic.visibility = View.GONE

                    if (response.isSuccessful && response.body()?.success == true) {
                        val result = response.body()?.music ?: emptyList()

                        musicAdapter.updateData(result)

                        txtEmptyMusic.visibility =
                            if (result.isEmpty()) View.VISIBLE else View.GONE

                        txtEmptyMusic.text = "No music available to add"
                    } else {
                        txtEmptyMusic.visibility = View.VISIBLE
                        txtEmptyMusic.text =
                            response.body()?.message ?: "No music available to add"
                    }
                }

                override fun onFailure(call: Call<AllMusicResponse>, t: Throwable) {
                    progressAddMusic.visibility = View.GONE
                    txtEmptyMusic.visibility = View.VISIBLE
                    txtEmptyMusic.text = "Failed to load music"

                    Toast.makeText(
                        this@PlaylistDetailActivity,
                        t.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun addSongToPlaylist(song: PlaylistSong) {
        RetrofitClient.apiService.addSongToPlaylist(playlistId, song.media_id)
            .enqueue(object : Callback<SimpleResponse> {
                override fun onResponse(
                    call: Call<SimpleResponse>,
                    response: Response<SimpleResponse>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(
                            this@PlaylistDetailActivity,
                            "Added",
                            Toast.LENGTH_SHORT
                        ).show()

                        loadPlaylistSongs()
                    } else {
                        Toast.makeText(
                            this@PlaylistDetailActivity,
                            response.body()?.message ?: "Add failed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                    Toast.makeText(
                        this@PlaylistDetailActivity,
                        t.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun confirmRemoveSong(song: PlaylistSong) {
        AlertDialog.Builder(this)
            .setTitle("Remove song?")
            .setMessage("Remove ${song.title} from this playlist?")
            .setPositiveButton("REMOVE") { _, _ ->
                removeSongFromPlaylist(song)
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun removeSongFromPlaylist(song: PlaylistSong) {
        RetrofitClient.apiService.removeSongFromPlaylist(playlistId, song.media_id)
            .enqueue(object : Callback<SimpleResponse> {
                override fun onResponse(
                    call: Call<SimpleResponse>,
                    response: Response<SimpleResponse>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(
                            this@PlaylistDetailActivity,
                            "Removed",
                            Toast.LENGTH_SHORT
                        ).show()

                        loadPlaylistSongs()
                    } else {
                        Toast.makeText(
                            this@PlaylistDetailActivity,
                            response.body()?.message ?: "Remove failed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                    Toast.makeText(
                        this@PlaylistDetailActivity,
                        t.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun setupBottomNav() {
        val navHome = findViewById<LinearLayout>(R.id.navHome)
        val navBrowse = findViewById<LinearLayout>(R.id.navBrowse)
        val navLibrary = findViewById<LinearLayout>(R.id.navLibrary)
        val navProfile = findViewById<LinearLayout>(R.id.navProfile)

        val iconHome = findViewById<ImageView>(R.id.iconHome)
        val iconBrowse = findViewById<ImageView>(R.id.iconBrowse)
        val iconLibrary = findViewById<ImageView>(R.id.iconLibrary)
        val iconProfile = findViewById<ImageView>(R.id.iconProfile)

        val txtHome = findViewById<TextView>(R.id.txtHome)
        val txtBrowse = findViewById<TextView>(R.id.txtBrowse)
        val txtLibrary = findViewById<TextView>(R.id.txtLibrary)
        val txtProfile = findViewById<TextView>(R.id.txtProfile)

        ImageViewCompat.setImageTintList(iconHome, ColorStateList.valueOf(normalColor))
        ImageViewCompat.setImageTintList(iconBrowse, ColorStateList.valueOf(normalColor))
        ImageViewCompat.setImageTintList(iconLibrary, ColorStateList.valueOf(activeColor))
        ImageViewCompat.setImageTintList(iconProfile, ColorStateList.valueOf(normalColor))

        txtHome.setTextColor(normalColor)
        txtBrowse.setTextColor(normalColor)
        txtLibrary.setTextColor(activeColor)
        txtProfile.setTextColor(normalColor)

        txtHome.setTypeface(null, Typeface.NORMAL)
        txtBrowse.setTypeface(null, Typeface.NORMAL)
        txtLibrary.setTypeface(null, Typeface.BOLD)
        txtProfile.setTypeface(null, Typeface.NORMAL)

        navHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }

        navBrowse.setOnClickListener {
            startActivity(Intent(this, BrowseActivity::class.java))
            finish()
        }

        navLibrary.setOnClickListener {
            startActivity(Intent(this, LibraryActivity::class.java))
            finish()
        }

        navProfile.setOnClickListener {
            val userId = prefs.getInt("user_id", 0)

            if (userId == 0) {
                Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, LoginActivity::class.java))
            } else {
                startActivity(Intent(this, ProfileActivity::class.java))
            }
        }
    }
}