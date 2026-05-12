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
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.ImageViewCompat
import com.bumptech.glide.Glide
import com.example.trackapp.network.ProfileResponse
import com.example.trackapp.network.RetrofitClient
import com.example.trackapp.network.UploadProfileImageResponse
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream

class ProfileActivity : AppCompatActivity() {

    private lateinit var rootLayout: LinearLayout
    private lateinit var imgProfile: ImageView
    private lateinit var imgMainProfile: ImageView
    private lateinit var txtFullName: TextView
    private lateinit var txtEmail: TextView
    private lateinit var btnEditProfile: Button
    private lateinit var btnLogout: Button
    private lateinit var cardAccountSettings: LinearLayout

    private lateinit var navHome: LinearLayout
    private lateinit var navBrowse: LinearLayout
    private lateinit var navLibrary: LinearLayout
    private lateinit var navProfile: LinearLayout

    private lateinit var prefs: SharedPreferences

    private val baseUrl = "http://192.168.100.77/track_api/"
    private val activeColor = Color.parseColor("#E91E63")
    private val normalColor = Color.parseColor("#8A8A8A")

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { uploadSelectedProfileImage(it) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("TrackAppPrefs", MODE_PRIVATE)

        val userId = prefs.getInt("user_id", 0)
        if (userId == 0) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show()
            goToLogin()
            return
        }

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_profile)

        bindViews()
        applySystemBarPadding()
        setupBottomNav()
        setupActions()
        loadProfile(userId)
    }

    override fun onResume() {
        super.onResume()

        if (::prefs.isInitialized) {
            val userId = prefs.getInt("user_id", 0)
            if (userId != 0) {
                loadProfile(userId)
            }
        }
    }

    private fun bindViews() {
        rootLayout = findViewById(R.id.profileRoot)

        imgProfile = findViewById(R.id.imgProfile)
        imgMainProfile = findViewById(R.id.imgMainProfile)
        txtFullName = findViewById(R.id.txtFullName)
        txtEmail = findViewById(R.id.txtEmail)
        btnEditProfile = findViewById(R.id.btnEditProfile)
        btnLogout = findViewById(R.id.btnLogout)
        cardAccountSettings = findViewById(R.id.cardAccountSettings)

        navHome = findViewById(R.id.navHome)
        navBrowse = findViewById(R.id.navBrowse)
        navLibrary = findViewById(R.id.navLibrary)
        navProfile = findViewById(R.id.navProfile)
    }

    private fun applySystemBarPadding() {
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            view.setPadding(
                view.paddingLeft,
                systemBars.top,
                view.paddingRight,
                systemBars.bottom
            )

            insets
        }
    }

    private fun setupActions() {
        btnEditProfile.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        imgMainProfile.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        cardAccountSettings.setOnClickListener {
            startActivity(Intent(this, AccountSettingsActivity::class.java))
        }

        btnLogout.setOnClickListener {
            prefs.edit().clear().apply()
            goToLogin()
        }
    }

    private fun setupBottomNav() {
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
        ImageViewCompat.setImageTintList(iconLibrary, ColorStateList.valueOf(normalColor))
        ImageViewCompat.setImageTintList(iconProfile, ColorStateList.valueOf(activeColor))

        txtHome.setTextColor(normalColor)
        txtBrowse.setTextColor(normalColor)
        txtLibrary.setTextColor(normalColor)
        txtProfile.setTextColor(activeColor)

        txtHome.setTypeface(null, Typeface.NORMAL)
        txtBrowse.setTypeface(null, Typeface.NORMAL)
        txtLibrary.setTypeface(null, Typeface.NORMAL)
        txtProfile.setTypeface(null, Typeface.BOLD)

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
            // Already on Profile
        }
    }

    private fun loadProfile(userId: Int) {
        RetrofitClient.apiService.getProfile(userId)
            .enqueue(object : Callback<ProfileResponse> {

                override fun onResponse(
                    call: Call<ProfileResponse>,
                    response: Response<ProfileResponse>
                ) {
                    if (!response.isSuccessful) {
                        Toast.makeText(
                            this@ProfileActivity,
                            "Server error: ${response.code()}",
                            Toast.LENGTH_SHORT
                        ).show()
                        return
                    }

                    val body = response.body()

                    if (body?.success == true && body.user != null) {
                        val user = body.user

                        txtFullName.text = user.full_name.uppercase()
                        txtEmail.text = user.email

                        prefs.edit()
                            .putInt("user_id", user.user_id)
                            .putString("full_name", user.full_name)
                            .putString("username", user.username)
                            .putString("email", user.email)
                            .putString("profile_image", user.profile_image)
                            .apply()

                        val imageUrl = makeImageUrl(user.profile_image)

                        Glide.with(this@ProfileActivity)
                            .load(imageUrl)
                            .placeholder(R.drawable.empty_splash_icon)
                            .error(R.drawable.empty_splash_icon)
                            .circleCrop()
                            .into(imgMainProfile)

                        Glide.with(this@ProfileActivity)
                            .load(imageUrl)
                            .placeholder(R.drawable.empty_splash_icon)
                            .error(R.drawable.empty_splash_icon)
                            .circleCrop()
                            .into(imgProfile)

                    } else {
                        Toast.makeText(
                            this@ProfileActivity,
                            body?.message ?: "Failed to load profile",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<ProfileResponse>, t: Throwable) {
                    Toast.makeText(
                        this@ProfileActivity,
                        "Network error: ${t.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
    }

    private fun uploadSelectedProfileImage(uri: Uri) {
        val userId = prefs.getInt("user_id", 0)
        if (userId == 0) {
            goToLogin()
            return
        }

        val file = uriToFile(uri)

        val userIdBody = userId.toString()
            .toRequestBody("text/plain".toMediaTypeOrNull())

        val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())

        val imagePart = MultipartBody.Part.createFormData(
            "profile_image",
            file.name,
            requestFile
        )

        RetrofitClient.apiService.uploadProfileImage(userIdBody, imagePart)
            .enqueue(object : Callback<UploadProfileImageResponse> {

                override fun onResponse(
                    call: Call<UploadProfileImageResponse>,
                    response: Response<UploadProfileImageResponse>
                ) {
                    val body = response.body()

                    if (response.isSuccessful && body?.success == true) {
                        Toast.makeText(
                            this@ProfileActivity,
                            body.message,
                            Toast.LENGTH_SHORT
                        ).show()

                        body.profile_image?.let {
                            prefs.edit().putString("profile_image", it).apply()
                        }

                        loadProfile(userId)

                    } else {
                        Toast.makeText(
                            this@ProfileActivity,
                            body?.message ?: response.errorBody()?.string() ?: "Upload failed",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                override fun onFailure(call: Call<UploadProfileImageResponse>, t: Throwable) {
                    Toast.makeText(
                        this@ProfileActivity,
                        "Upload error: ${t.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
    }

    private fun uriToFile(uri: Uri): File {
        val inputStream = contentResolver.openInputStream(uri)
        val file = File(cacheDir, "profile_${System.currentTimeMillis()}.jpg")
        val outputStream = FileOutputStream(file)

        inputStream?.copyTo(outputStream)

        inputStream?.close()
        outputStream.close()

        return file
    }

    private fun makeImageUrl(path: String?): String {
        if (path.isNullOrBlank()) return ""

        return if (path.startsWith("http")) {
            path
        } else {
            baseUrl + path
        }
    }

    private fun goToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}