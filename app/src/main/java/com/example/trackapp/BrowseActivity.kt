package com.example.trackapp

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.trackapp.network.BrowseResponse
import com.example.trackapp.network.Media
import com.example.trackapp.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class BrowseActivity : AppCompatActivity() {

    private lateinit var rvBrowse: RecyclerView
    private lateinit var browseAdapter: MainAdapter
    private lateinit var prefs: SharedPreferences
    private lateinit var imgProfile: ImageView

    private var currentTypeFilter: String? = null
    private var currentMediaList: List<Media> = emptyList()

    private val baseUrl = "http://192.168.100.77/track_api/"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("TrackAppPrefs", MODE_PRIVATE)

        setContentView(R.layout.activity_browse)

        bindHeaderViews()
        setupHeaderProfileImage()
        requestNotificationPermission()
        applySystemBarPadding()
        setupNavigation()
        setupRecyclerView()
        setupFilters()
        fetchMediaData()
    }

    override fun onResume() {
        super.onResume()

        if (::prefs.isInitialized && ::imgProfile.isInitialized) {
            setupHeaderProfileImage()
        }
    }

    private fun bindHeaderViews() {
        imgProfile = findViewById(R.id.imgProfile)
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

    private fun requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            val permission = Manifest.permission.POST_NOTIFICATIONS

            if (
                ContextCompat.checkSelfPermission(
                    this,
                    permission
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(permission),
                    200
                )
            }
        }
    }

    private fun applySystemBarPadding() {

        val root = findViewById<RelativeLayout>(R.id.rootLayout)

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->

            val systemBars =
                insets.getInsets(WindowInsetsCompat.Type.systemBars())

            view.setPadding(
                0,
                systemBars.top,
                0,
                systemBars.bottom
            )

            insets
        }
    }

    private fun setupNavigation() {

        val pink = Color.parseColor("#E91E63")
        val grey = Color.parseColor("#8A8A8A")

        findViewById<ImageView>(R.id.iconBrowse)?.imageTintList =
            ColorStateList.valueOf(pink)

        findViewById<TextView>(R.id.txtBrowse)?.apply {
            setTextColor(pink)
            setTypeface(null, Typeface.BOLD)
        }

        findViewById<ImageView>(R.id.iconHome)?.imageTintList =
            ColorStateList.valueOf(grey)

        findViewById<TextView>(R.id.txtHome)?.apply {
            setTextColor(grey)
            setTypeface(null, Typeface.NORMAL)
        }

        findViewById<LinearLayout>(R.id.navHome)?.setOnClickListener {

            val intent = Intent(this, HomeActivity::class.java)

            intent.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT

            startActivity(intent)
            finish()
        }

        findViewById<LinearLayout>(R.id.navLibrary)?.setOnClickListener {
            startActivity(Intent(this, LibraryActivity::class.java))
            finish()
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

    private fun setupRecyclerView() {

        rvBrowse = findViewById(R.id.rvBrowse)

        rvBrowse.layoutManager = GridLayoutManager(this, 2)

        rvBrowse.setHasFixedSize(true)

        rvBrowse.addItemDecoration(
            GridSpacingItemDecoration(
                2,
                dpToPx(14),
                true
            )
        )

        browseAdapter = MainAdapter(
            emptyList(),
            R.layout.item_browse_media
        ) { media ->

            when (media.media_type.lowercase()) {

                "music" -> openMusicPlayer(media)

                "movie" -> openMovieDetail(media)

                else -> {
                    Toast.makeText(
                        this,
                        "Unknown media type",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        rvBrowse.adapter = browseAdapter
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

        val musicList = currentMediaList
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
            musicList.indexOfFirst {
                it.title == selectedMedia.title
            }.takeIf { it >= 0 } ?: 0

        val selectedTrack =
            MusicPlayerManager.playlist[MusicPlayerManager.currentIndex]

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

    private fun setupFilters() {

        val btnMusic = findViewById<Button>(R.id.btnFilterMusic)
        val btnMovies = findViewById<Button>(R.id.btnFilterMovies)

        btnMusic.setOnClickListener {
            updateFilter("music", btnMusic, btnMovies)
        }

        btnMovies.setOnClickListener {
            updateFilter("movie", btnMovies, btnMusic)
        }
    }

    private fun updateFilter(
        type: String,
        selectedBtn: Button,
        otherBtn: Button
    ) {

        val pink = Color.parseColor("#E91E63")
        val greyBtn = Color.parseColor("#212121")
        val greyText = Color.parseColor("#8A8A8A")
        val white = Color.parseColor("#FFFFFF")

        if (currentTypeFilter == type) {

            currentTypeFilter = null

            selectedBtn.backgroundTintList =
                ColorStateList.valueOf(greyBtn)

            selectedBtn.setTextColor(greyText)

        } else {

            currentTypeFilter = type

            selectedBtn.backgroundTintList =
                ColorStateList.valueOf(pink)

            selectedBtn.setTextColor(white)

            otherBtn.backgroundTintList =
                ColorStateList.valueOf(greyBtn)

            otherBtn.setTextColor(greyText)
        }

        fetchMediaData()
    }

    private fun fetchMediaData() {

        RetrofitClient.apiService
            .getBrowseData(currentTypeFilter, null)
            .enqueue(object : Callback<BrowseResponse> {

                override fun onResponse(
                    call: Call<BrowseResponse>,
                    response: Response<BrowseResponse>
                ) {

                    if (response.isSuccessful) {

                        currentMediaList =
                            response.body()?.media ?: emptyList()

                        browseAdapter.updateData(currentMediaList)

                    } else {

                        Toast.makeText(
                            this@BrowseActivity,
                            "Failed to load data",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(
                    call: Call<BrowseResponse>,
                    t: Throwable
                ) {

                    Toast.makeText(
                        this@BrowseActivity,
                        "Network Error: ${t.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    class GridSpacingItemDecoration(
        private val spanCount: Int,
        private val spacing: Int,
        private val includeEdge: Boolean
    ) : RecyclerView.ItemDecoration() {

        override fun getItemOffsets(
            outRect: Rect,
            view: View,
            parent: RecyclerView,
            state: RecyclerView.State
        ) {

            val position = parent.getChildAdapterPosition(view)

            if (position == RecyclerView.NO_POSITION) return

            val column = position % spanCount

            if (includeEdge) {

                outRect.left =
                    spacing - column * spacing / spanCount

                outRect.right =
                    (column + 1) * spacing / spanCount

                if (position < spanCount) {
                    outRect.top = spacing
                }

                outRect.bottom = spacing
            }
        }
    }
}