package com.example.trackapp

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.trackapp.network.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream

class LibraryActivity : AppCompatActivity() {

    private lateinit var rootLayout: LinearLayout
    private lateinit var recyclerMyPlaylists: RecyclerView
    private lateinit var recyclerCollaborativePlaylists: RecyclerView
    private lateinit var progressLibrary: ProgressBar
    private lateinit var txtEmptyMyPlaylists: TextView
    private lateinit var txtEmptyCollaborative: TextView
    private lateinit var txtPlaylistCount: TextView
    private lateinit var txtCollaborativeCount: TextView
    private lateinit var btnCreatePlaylist: Button
    private lateinit var imgProfile: ImageView
    private lateinit var prefs: SharedPreferences

    private lateinit var myAdapter: MusicPlaylistAdapter
    private lateinit var collaborativeAdapter: MusicPlaylistAdapter

    private val myPlaylists = mutableListOf<MusicPlaylist>()
    private val collaborativePlaylists = mutableListOf<MusicPlaylist>()

    private val activeColor = Color.parseColor("#E91E63")
    private val normalColor = Color.parseColor("#8A8A8A")
    private val baseUrl = "http://192.168.100.77/track_api/"

    private var selectedPlaylistForCover: MusicPlaylist? = null

    private val pickCoverLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null && selectedPlaylistForCover != null) {
                uploadPlaylistCover(selectedPlaylistForCover!!, uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("TrackAppPrefs", MODE_PRIVATE)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_library)

        bindViews()
        setupHeaderProfileImage()
        applySystemInsets()
        setupRecyclerViews()
        setupBottomNav()

        btnCreatePlaylist.setOnClickListener {
            showCreatePlaylistDialog()
        }

        loadMusicPlaylists()
    }

    override fun onResume() {
        super.onResume()
        setupHeaderProfileImage()
        loadMusicPlaylists()
    }

    private fun bindViews() {
        rootLayout = findViewById(R.id.libraryRoot)
        recyclerMyPlaylists = findViewById(R.id.recyclerMyPlaylists)
        recyclerCollaborativePlaylists = findViewById(R.id.recyclerCollaborativePlaylists)
        progressLibrary = findViewById(R.id.progressLibrary)
        txtEmptyMyPlaylists = findViewById(R.id.txtEmptyMyPlaylists)
        txtEmptyCollaborative = findViewById(R.id.txtEmptyCollaborative)
        txtPlaylistCount = findViewById(R.id.txtPlaylistCount)
        txtCollaborativeCount = findViewById(R.id.txtCollaborativeCount)
        btnCreatePlaylist = findViewById(R.id.btnCreatePlaylist)
        imgProfile = findViewById(R.id.imgProfile)
    }

    private fun setupHeaderProfileImage() {
        Glide.with(this)
            .load(makeImageUrl(prefs.getString("profile_image", null)))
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
        return if (path.startsWith("http")) path else baseUrl + path
    }

    private fun applySystemInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                view.paddingLeft,
                bars.top,
                view.paddingRight,
                bars.bottom
            )
            insets
        }
    }

    private fun setupRecyclerViews() {
        myAdapter = MusicPlaylistAdapter(
            playlists = myPlaylists,
            baseUrl = baseUrl,
            canEdit = true,
            onClick = { playlist ->
                openPlaylistDetail(playlist)
            },
            onChangeCover = { playlist ->
                selectedPlaylistForCover = playlist
                pickCoverLauncher.launch("image/*")
            },
            onDelete = { playlist ->
                confirmDeletePlaylist(playlist)
            }
        )

        collaborativeAdapter = MusicPlaylistAdapter(
            playlists = collaborativePlaylists,
            baseUrl = baseUrl,
            canEdit = false,
            onClick = { playlist ->
                openPlaylistDetail(playlist)
            },
            onChangeCover = {},
            onDelete = {}
        )

        recyclerMyPlaylists.layoutManager = GridLayoutManager(this, 2)
        recyclerMyPlaylists.adapter = myAdapter
        recyclerMyPlaylists.isNestedScrollingEnabled = false

        recyclerCollaborativePlaylists.layoutManager = GridLayoutManager(this, 2)
        recyclerCollaborativePlaylists.adapter = collaborativeAdapter
        recyclerCollaborativePlaylists.isNestedScrollingEnabled = false
    }

    private fun openPlaylistDetail(playlist: MusicPlaylist) {
        val currentUserId = prefs.getInt("user_id", 0)
        val ownerId = playlist.user_id ?: 0

        val intent = Intent(this, PlaylistDetailActivity::class.java).apply {
            putExtra("playlist_id", playlist.playlist_id)
            putExtra("playlist_name", playlist.playlist_name)
            putExtra("owner_id", ownerId)
            putExtra("can_edit", ownerId == currentUserId)
        }

        startActivity(intent)
    }

    private fun loadMusicPlaylists() {
        val userId = prefs.getInt("user_id", 0)

        if (userId == 0) {
            txtEmptyMyPlaylists.visibility = android.view.View.VISIBLE
            txtEmptyMyPlaylists.text = "Please login to view playlists"
            txtPlaylistCount.text = "0 PLAYLISTS"
            return
        }

        progressLibrary.visibility = android.view.View.VISIBLE
        txtEmptyMyPlaylists.visibility = android.view.View.GONE
        txtEmptyCollaborative.visibility = android.view.View.GONE

        RetrofitClient.apiService.getMusicPlaylists(userId)
            .enqueue(object : Callback<MusicPlaylistResponse> {
                override fun onResponse(
                    call: Call<MusicPlaylistResponse>,
                    response: Response<MusicPlaylistResponse>
                ) {
                    progressLibrary.visibility = android.view.View.GONE

                    if (response.isSuccessful && response.body()?.success == true) {
                        val body = response.body()!!

                        myAdapter.updateData(body.my_playlists)
                        collaborativeAdapter.updateData(body.collaborative_playlists)

                        txtPlaylistCount.text = "${body.my_playlists.size} PLAYLISTS"
                        txtCollaborativeCount.text = "${body.collaborative_playlists.size} PLAYLISTS"

                        txtEmptyMyPlaylists.visibility =
                            if (body.my_playlists.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE

                        txtEmptyCollaborative.visibility =
                            if (body.collaborative_playlists.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
                    } else {
                        Toast.makeText(
                            this@LibraryActivity,
                            response.body()?.message ?: "Failed to load playlists",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<MusicPlaylistResponse>, t: Throwable) {
                    progressLibrary.visibility = android.view.View.GONE
                    Toast.makeText(
                        this@LibraryActivity,
                        "Error: ${t.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun showCreatePlaylistDialog() {
        val input = EditText(this).apply {
            hint = "Playlist name"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setSingleLine(true)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 20, 50, 0)
            addView(input)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Create Music Playlist")
            .setView(container)
            .setPositiveButton("CREATE", null)
            .setNegativeButton("CANCEL", null)
            .create()

        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawableResource(android.R.color.black)

            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(activeColor)
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.GRAY)

            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = input.text.toString().trim()

                if (name.isEmpty()) {
                    input.error = "Playlist name required"
                    return@setOnClickListener
                }

                createMusicPlaylist(name, dialog)
            }
        }

        dialog.show()
    }

    private fun createMusicPlaylist(name: String, dialog: AlertDialog) {
        val userId = prefs.getInt("user_id", 0)

        if (userId == 0) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            return
        }

        RetrofitClient.apiService.createMusicPlaylist(userId, name)
            .enqueue(object : Callback<CreatePlaylistResponse> {
                override fun onResponse(
                    call: Call<CreatePlaylistResponse>,
                    response: Response<CreatePlaylistResponse>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(
                            this@LibraryActivity,
                            "Playlist created",
                            Toast.LENGTH_SHORT
                        ).show()

                        dialog.dismiss()
                        loadMusicPlaylists()
                    } else {
                        Toast.makeText(
                            this@LibraryActivity,
                            response.body()?.message ?: "Create failed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<CreatePlaylistResponse>, t: Throwable) {
                    Toast.makeText(
                        this@LibraryActivity,
                        "Error: ${t.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun uploadPlaylistCover(playlist: MusicPlaylist, uri: Uri) {
        val userId = prefs.getInt("user_id", 0)

        val file = uriToTempFile(uri)

        val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
        val coverPart = MultipartBody.Part.createFormData(
            "cover",
            file.name,
            requestFile
        )

        RetrofitClient.apiService.uploadPlaylistCover(
            userId.toString().toRequestBody("text/plain".toMediaTypeOrNull()),
            playlist.playlist_id.toString().toRequestBody("text/plain".toMediaTypeOrNull()),
            coverPart
        ).enqueue(object : Callback<UploadPlaylistCoverResponse> {
            override fun onResponse(
                call: Call<UploadPlaylistCoverResponse>,
                response: Response<UploadPlaylistCoverResponse>
            ) {
                Toast.makeText(
                    this@LibraryActivity,
                    response.body()?.message ?: "Cover updated",
                    Toast.LENGTH_SHORT
                ).show()

                loadMusicPlaylists()
            }

            override fun onFailure(call: Call<UploadPlaylistCoverResponse>, t: Throwable) {
                Toast.makeText(
                    this@LibraryActivity,
                    "Upload failed: ${t.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
    }

    private fun uriToTempFile(uri: Uri): File {
        val file = File(cacheDir, "playlist_cover_${System.currentTimeMillis()}.jpg")

        contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
        }

        return file
    }

    private fun confirmDeletePlaylist(playlist: MusicPlaylist) {
        AlertDialog.Builder(this)
            .setTitle("Delete playlist?")
            .setMessage("Delete '${playlist.playlist_name}'?")
            .setPositiveButton("DELETE") { _, _ ->
                deletePlaylist(playlist)
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun deletePlaylist(playlist: MusicPlaylist) {
        val userId = prefs.getInt("user_id", 0)

        RetrofitClient.apiService.deletePlaylist(playlist.playlist_id, userId)
            .enqueue(object : Callback<SimpleResponse> {
                override fun onResponse(
                    call: Call<SimpleResponse>,
                    response: Response<SimpleResponse>
                ) {
                    Toast.makeText(
                        this@LibraryActivity,
                        response.body()?.message ?: "Playlist deleted",
                        Toast.LENGTH_SHORT
                    ).show()

                    loadMusicPlaylists()
                }

                override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                    Toast.makeText(
                        this@LibraryActivity,
                        "Error: ${t.message}",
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
            // Already here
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