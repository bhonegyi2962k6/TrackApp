package com.example.trackapp

import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.trackapp.network.BrowseResponse
import com.example.trackapp.network.HomeResponse
import com.example.trackapp.network.Media
import com.example.trackapp.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Calendar

class HomeActivity : AppCompatActivity() {

    private lateinit var txtWelcome: TextView
    private lateinit var imgProfile: ImageView

    private lateinit var imgTrending: ImageView
    private lateinit var txtTrendingTitle: TextView
    private lateinit var txtTrendingDesc: TextView

    private lateinit var recyclerMovies: RecyclerView
    private lateinit var recyclerMusic: RecyclerView

    private lateinit var movieAdapter: MainAdapter
    private lateinit var musicAdapter: MainAdapter

    private lateinit var prefs: SharedPreferences

    private var allMovies: List<Media> = emptyList()
    private var allMusic: List<Media> = emptyList()
    private var fullMusicList: List<Media> = emptyList()

    private var sliderItems: List<Media> = emptyList()
    private var currentSliderIndex = 0

    private val sliderHandler = Handler(Looper.getMainLooper())
    private val baseUrl = "http://192.168.100.77/track_api/"

    private val sliderRunnable = object : Runnable {
        override fun run() {
            if (sliderItems.isNotEmpty()) {
                currentSliderIndex = (currentSliderIndex + 1) % sliderItems.size
                showTrendingItem(sliderItems[currentSliderIndex])
            }

            sliderHandler.postDelayed(this, 5000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("TrackAppPrefs", MODE_PRIVATE)

        setContentView(R.layout.activity_home)

        bindViews()
        setupGreeting()
        setupHeaderProfileImage()
        setupRecyclerViews()
        setupBottomNav()
        loadHomeData()
        loadFullMusicData()
    }

    override fun onResume() {
        super.onResume()
        setupGreeting()
        setupHeaderProfileImage()
    }

    override fun onDestroy() {
        super.onDestroy()
        sliderHandler.removeCallbacks(sliderRunnable)
    }

    private fun bindViews() {
        txtWelcome = findViewById(R.id.txtWelcome)
        imgProfile = findViewById(R.id.imgProfile)

        imgTrending = findViewById(R.id.imgTrending)
        txtTrendingTitle = findViewById(R.id.txtTrendingTitle)
        txtTrendingDesc = findViewById(R.id.txtTrendingDesc)

        recyclerMovies = findViewById(R.id.recyclerMovies)
        recyclerMusic = findViewById(R.id.recyclerMusic)
    }

    private fun setupHeaderProfileImage() {
        val profileImage = prefs.getString("profile_image", null)

        Glide.with(this)
            .load(makeImageUrl(profileImage))
            .placeholder(R.drawable.empty_splash_icon)
            .error(R.drawable.empty_splash_icon)
            .circleCrop()
            .into(imgProfile)

        imgProfile.setOnClickListener {
            val userId = prefs.getInt("user_id", 0)

            if (userId == 0) {
                startActivity(Intent(this, LoginActivity::class.java))
            } else {
                startActivity(Intent(this, ProfileActivity::class.java))
            }
        }
    }

    private fun setupGreeting() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        val greeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }

        val username = prefs.getString("username", null)
        val fullName = prefs.getString("full_name", null)

        txtWelcome.text = when {
            !username.isNullOrBlank() -> "$greeting, $username"
            !fullName.isNullOrBlank() -> "$greeting, $fullName"
            else -> greeting
        }
    }

    private fun setupRecyclerViews() {
        movieAdapter = MainAdapter(
            emptyList(),
            R.layout.item_media
        ) { media ->
            openMedia(media)
        }

        musicAdapter = MainAdapter(
            emptyList(),
            R.layout.item_media
        ) { media ->
            openMedia(media)
        }

        recyclerMovies.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        recyclerMusic.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        recyclerMovies.adapter = movieAdapter
        recyclerMusic.adapter = musicAdapter
    }

    private fun loadHomeData() {
        RetrofitClient.apiService.getHomeData()
            .enqueue(object : Callback<HomeResponse> {

                override fun onResponse(
                    call: Call<HomeResponse>,
                    response: Response<HomeResponse>
                ) {
                    val body = response.body()

                    if (!response.isSuccessful || body == null) {
                        Toast.makeText(this@HomeActivity, "Invalid server response", Toast.LENGTH_SHORT).show()
                        return
                    }

                    if (!body.success) {
                        Toast.makeText(this@HomeActivity, body.message, Toast.LENGTH_SHORT).show()
                        return
                    }

                    allMovies = body.movies
                    allMusic = body.music

                    movieAdapter.updateData(allMovies)
                    musicAdapter.updateData(allMusic)

                    sliderItems = if (body.trending.isNotEmpty()) {
                        body.trending
                    } else {
                        allMovies + allMusic
                    }

                    setupTrendingSlider()
                }

                override fun onFailure(call: Call<HomeResponse>, t: Throwable) {
                    Toast.makeText(
                        this@HomeActivity,
                        "API Error: ${t.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
    }

    private fun loadFullMusicData() {
        RetrofitClient.apiService.getBrowseData("music", null)
            .enqueue(object : Callback<BrowseResponse> {

                override fun onResponse(
                    call: Call<BrowseResponse>,
                    response: Response<BrowseResponse>
                ) {
                    if (response.isSuccessful) {
                        fullMusicList = response.body()?.media ?: emptyList()
                    }
                }

                override fun onFailure(call: Call<BrowseResponse>, t: Throwable) {
                    // Home can still work even if this fails.
                }
            })
    }

    private fun setupTrendingSlider() {
        sliderHandler.removeCallbacks(sliderRunnable)

        if (sliderItems.isEmpty()) {
            txtTrendingTitle.text = "No media available"
            txtTrendingDesc.text = ""
            imgTrending.setImageResource(R.drawable.empty_splash_icon)
            return
        }

        currentSliderIndex = 0
        showTrendingItem(sliderItems[currentSliderIndex])
        sliderHandler.postDelayed(sliderRunnable, 5000)
    }

    private fun showTrendingItem(media: Media) {
        txtTrendingTitle.text = media.title
        txtTrendingDesc.text = media.description ?: ""

        Glide.with(this)
            .load(makeImageUrl(media.thumbnail))
            .placeholder(R.drawable.empty_splash_icon)
            .error(R.drawable.empty_splash_icon)
            .centerCrop()
            .into(imgTrending)

        imgTrending.setOnClickListener {
            openMedia(media)
        }
    }

    private fun openMedia(media: Media) {
        when (media.media_type.lowercase()) {
            "movie" -> openMovieDetail(media)
            "music" -> openMusicPlayer(media)
            else -> Toast.makeText(this, "Unknown media type", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openMovieDetail(media: Media) {
        val intent = Intent(this, MovieDetailActivity::class.java).apply {
            putExtra("media_id", media.media_id)
            putExtra("title", media.title)
            putExtra("description", media.description ?: "")
            putExtra("thumbnail", makeImageUrl(media.thumbnail))
            putExtra("media_url", makeImageUrl(media.media_url))
            putExtra("duration", media.duration ?: "")
            putExtra("release_year", media.release_year ?: "")
            putExtra("media_type", media.media_type)
        }

        startActivity(intent)
    }

    private fun openMusicPlayer(selectedMedia: Media) {
        val sourceMusicList = if (fullMusicList.isNotEmpty()) {
            fullMusicList
        } else {
            allMusic
        }

        val musicList = sourceMusicList
            .filter { it.media_type.lowercase() == "music" }
            .map {
                TrackItem(
                    title = it.title,
                    artist = it.artist ?: "Unknown Artist",
                    description = it.description ?: "",
                    image = makeImageUrl(it.thumbnail),
                    url = makeImageUrl(it.media_url),
                    duration = it.duration ?: "0:00"
                )
            }

        if (musicList.isEmpty()) {
            Toast.makeText(this, "No music found", Toast.LENGTH_SHORT).show()
            return
        }

        MusicPlayerManager.playlist = ArrayList(musicList)

        MusicPlayerManager.currentIndex =
            sourceMusicList.indexOfFirst {
                it.media_id == selectedMedia.media_id
            }.takeIf { it >= 0 } ?: musicList.indexOfFirst {
                it.title == selectedMedia.title
            }.takeIf { it >= 0 } ?: 0

        val selectedTrack = MusicPlayerManager.playlist[MusicPlayerManager.currentIndex]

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

    private fun setupBottomNav() {
        findViewById<LinearLayout>(R.id.navHome)?.setOnClickListener {
            // Already on Home
        }

        findViewById<LinearLayout>(R.id.navBrowse)?.setOnClickListener {
            startActivity(Intent(this, BrowseActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.navLibrary)?.setOnClickListener {
            startActivity(Intent(this, LibraryActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.navProfile)?.setOnClickListener {
            val userId = prefs.getInt("user_id", 0)

            if (userId == 0) {
                Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, LoginActivity::class.java))
            } else {
                startActivity(Intent(this, ProfileActivity::class.java))
            }
        }
    }

    private fun makeImageUrl(path: String?): String {
        if (path.isNullOrBlank()) return ""

        return if (path.startsWith("http")) {
            path
        } else {
            baseUrl + path
        }
    }
}