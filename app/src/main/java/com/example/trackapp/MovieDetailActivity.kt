package com.example.trackapp

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.example.trackapp.network.MovieDetailResponse
import com.example.trackapp.network.RetrofitClient
import com.example.trackapp.network.SimpleResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class MovieDetailActivity : AppCompatActivity() {

    private var mediaId = 0
    private var userId = 0
    private var movieUrl = ""
    private var movieTitle = "Movie"
    private var isFavourite = false

    private lateinit var topBar: LinearLayout
    private lateinit var imgMovie: ImageView
    private lateinit var imgDirector: ImageView
    private lateinit var txtTitle: TextView
    private lateinit var txtDescription: TextView
    private lateinit var txtInfoDescription: TextView
    private lateinit var txtDirector: TextView
    private lateinit var txtGenre: TextView
    private lateinit var txtRelease: TextView
    private lateinit var txtDuration: TextView
    private lateinit var txtRating: TextView
    private lateinit var castContainer: LinearLayout
    private lateinit var reviewContainer: LinearLayout
    private lateinit var btnPlayNow: Button
    private lateinit var btnBack: ImageView
    private lateinit var btnFavourite: ImageView
    private lateinit var btnWriteReview: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_movie_detail)

        bindViews()
        applyStatusBarPadding()
        loadUserId()
        getIntentData()
        setupClicks()
        fetchMovieDetail()
    }

    private fun bindViews() {
        topBar = findViewById(R.id.topBar)
        imgMovie = findViewById(R.id.imgMovie)
        imgDirector = findViewById(R.id.imgDirector)
        txtTitle = findViewById(R.id.txtMovieTitle)
        txtDescription = findViewById(R.id.txtMovieDescription)
        txtInfoDescription = findViewById(R.id.txtInfoDescription)
        txtDirector = findViewById(R.id.txtDirector)
        txtGenre = findViewById(R.id.txtGenre)
        txtRelease = findViewById(R.id.txtRelease)
        txtDuration = findViewById(R.id.txtDuration)
        txtRating = findViewById(R.id.txtRating)
        castContainer = findViewById(R.id.castContainer)
        reviewContainer = findViewById(R.id.reviewContainer)
        btnPlayNow = findViewById(R.id.btnPlayNow)
        btnBack = findViewById(R.id.btnBack)
        btnFavourite = findViewById(R.id.btnFavourite)
        btnWriteReview = findViewById(R.id.btnWriteReview)

        txtDescription.movementMethod = ScrollingMovementMethod()
        txtInfoDescription.movementMethod = ScrollingMovementMethod()
    }

    private fun applyStatusBarPadding() {
        ViewCompat.setOnApplyWindowInsetsListener(topBar) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            view.setPadding(
                view.paddingLeft,
                bars.top,
                view.paddingRight,
                view.paddingBottom
            )
            insets
        }
    }

    private fun loadUserId() {
        val prefs = getSharedPreferences("TrackAppPrefs", MODE_PRIVATE)
        userId = prefs.getInt("user_id", 0)

        if (userId == 0) {
            userId = intent.getIntExtra("user_id", 0)
        }
    }

    private fun getIntentData() {
        mediaId = intent.getIntExtra("media_id", 0)
        movieUrl = intent.getStringExtra("media_url")?.trim() ?: ""
        movieTitle = intent.getStringExtra("title") ?: "Movie"

        txtTitle.text = movieTitle
        txtDescription.text = intent.getStringExtra("description") ?: ""
        txtInfoDescription.text = intent.getStringExtra("description") ?: ""
        txtRelease.text = intent.getStringExtra("release_year") ?: "Unknown"
        txtDuration.text = intent.getStringExtra("duration") ?: "Unknown"

        Glide.with(this)
            .load(buildFullUrl(intent.getStringExtra("thumbnail")))
            .placeholder(R.drawable.ic_person_placeholder)
            .centerCrop()
            .into(imgMovie)
    }

    private fun setupClicks() {
        btnBack.setOnClickListener {
            finish()
        }

        btnFavourite.setOnClickListener {
            toggleFavourite()
        }

        btnWriteReview.setOnClickListener {
            showReviewDialog()
        }

        btnPlayNow.setOnClickListener {
            val finalMovieUrl = movieUrl.trim()

            if (finalMovieUrl.isBlank()) {
                Toast.makeText(this, "Movie file URL is empty", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            startActivity(
                Intent(this, MoviePlayerActivity::class.java).apply {
                    putExtra("movie_url", finalMovieUrl)
                    putExtra("title", movieTitle)
                }
            )
        }
    }

    private fun fetchMovieDetail() {
        if (mediaId == 0) {
            Toast.makeText(this, "Invalid movie", Toast.LENGTH_SHORT).show()
            return
        }

        RetrofitClient.apiService.getMovieDetail(mediaId, userId)
            .enqueue(object : Callback<MovieDetailResponse> {
                override fun onResponse(
                    call: Call<MovieDetailResponse>,
                    response: Response<MovieDetailResponse>
                ) {
                    val body = response.body()

                    if (!response.isSuccessful || body == null || !body.success || body.movie == null) {
                        Toast.makeText(
                            this@MovieDetailActivity,
                            "Movie detail failed",
                            Toast.LENGTH_SHORT
                        ).show()
                        return
                    }

                    val movie = body.movie

                    movieTitle = movie.title
                    movieUrl = buildFullUrl(movie.media_url)

                    txtTitle.text = movie.title
                    txtDescription.text = movie.description ?: ""
                    txtInfoDescription.text = movie.description ?: ""
                    txtDirector.text = movie.director_name ?: "Unknown"
                    txtGenre.text = movie.genre_name ?: "Unknown"
                    txtRelease.text = movie.release_year ?: "Unknown"
                    txtDuration.text = movie.duration ?: "Unknown"
                    txtRating.text = "${movie.average_rating ?: "0.0"}/5"

                    Glide.with(this@MovieDetailActivity)
                        .load(buildFullUrl(movie.thumbnail))
                        .placeholder(R.drawable.ic_person_placeholder)
                        .centerCrop()
                        .into(imgMovie)

                    Glide.with(this@MovieDetailActivity)
                        .load(buildFullUrl(movie.director_image))
                        .placeholder(R.drawable.ic_person_placeholder)
                        .error(R.drawable.ic_person_placeholder)
                        .centerCrop()
                        .into(imgDirector)

                    isFavourite = body.is_favourite
                    updateFavouriteIcon()

                    castContainer.removeAllViews()
                    if (body.actors.isEmpty()) {
                        addEmptyCast()
                    } else {
                        body.actors.forEach { actor ->
                            addActorView(
                                actor.actor_name,
                                actor.role_name ?: "",
                                buildFullUrl(actor.profile_image)
                            )
                        }
                    }

                    reviewContainer.removeAllViews()
                    if (body.reviews.isEmpty()) {
                        addEmptyReview()
                    } else {
                        body.reviews.forEach { review ->
                            addReviewView(
                                review.username,
                                review.rating ?: "0.0",
                                review.comment ?: "",
                                review.created_at
                            )
                        }
                    }
                }

                override fun onFailure(call: Call<MovieDetailResponse>, t: Throwable) {
                    Toast.makeText(
                        this@MovieDetailActivity,
                        "Network error: ${t.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun toggleFavourite() {
        if (userId == 0) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java))
            return
        }

        if (mediaId == 0) {
            Toast.makeText(this, "Invalid movie", Toast.LENGTH_SHORT).show()
            return
        }

        RetrofitClient.apiService.toggleFavourite(userId, mediaId)
            .enqueue(object : Callback<SimpleResponse> {
                override fun onResponse(
                    call: Call<SimpleResponse>,
                    response: Response<SimpleResponse>
                ) {
                    val body = response.body()

                    if (response.isSuccessful && body != null && body.success) {
                        isFavourite = !isFavourite
                        updateFavouriteIcon()

                        Toast.makeText(
                            this@MovieDetailActivity,
                            "Favourite updated",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(
                            this@MovieDetailActivity,
                            "Favourite failed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                    Toast.makeText(
                        this@MovieDetailActivity,
                        "Favourite failed: ${t.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun updateFavouriteIcon() {
        btnFavourite.setImageResource(
            if (isFavourite) R.drawable.ic_favorite_filled
            else R.drawable.ic_favorite_border
        )
    }

    private fun showReviewDialog() {
        if (userId == 0) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java))
            return
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(24), dpToPx(12), dpToPx(24), dpToPx(8))
        }

        val ratingBar = RatingBar(this).apply {
            numStars = 5
            stepSize = 0.5f
            rating = 4f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, dpToPx(8), 0, dpToPx(22))
            }
        }

        val input = EditText(this).apply {
            hint = "Write your review"
            minLines = 3
            setSingleLine(false)
        }

        layout.addView(ratingBar)
        layout.addView(input)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Write Review")
            .setView(layout)
            .setPositiveButton("Submit", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val comment = input.text.toString().trim()

                if (ratingBar.rating <= 0f) {
                    Toast.makeText(this, "Please select rating", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (comment.isEmpty()) {
                    input.error = "Review cannot be empty"
                    return@setOnClickListener
                }

                addReview(ratingBar.rating, comment)
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    private fun addReview(rating: Float, comment: String) {
        RetrofitClient.apiService.addReview(userId, mediaId, rating, comment)
            .enqueue(object : Callback<SimpleResponse> {
                override fun onResponse(
                    call: Call<SimpleResponse>,
                    response: Response<SimpleResponse>
                ) {
                    val body = response.body()

                    if (response.isSuccessful && body != null && body.success) {
                        Toast.makeText(
                            this@MovieDetailActivity,
                            "Review added",
                            Toast.LENGTH_SHORT
                        ).show()

                        fetchMovieDetail()
                    } else {
                        Toast.makeText(
                            this@MovieDetailActivity,
                            body?.message ?: "Review failed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                    Toast.makeText(
                        this@MovieDetailActivity,
                        "Review failed: ${t.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun addActorView(name: String, role: String, imageUrl: String) {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dpToPx(6), 0, dpToPx(18), 0)
        }

        val image = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dpToPx(96), dpToPx(96))
            scaleType = ImageView.ScaleType.CENTER_CROP
        }

        Glide.with(this)
            .load(imageUrl)
            .placeholder(R.drawable.ic_person_placeholder)
            .error(R.drawable.ic_person_placeholder)
            .centerCrop()
            .into(image)

        val txtName = TextView(this).apply {
            text = name
            setTextColor(Color.WHITE)
            textSize = 15f
            maxLines = 1
            gravity = Gravity.CENTER
        }

        val txtRole = TextView(this).apply {
            text = role
            setTextColor(Color.GRAY)
            textSize = 12f
            maxLines = 1
            gravity = Gravity.CENTER
        }

        item.addView(image)
        item.addView(txtName)
        item.addView(txtRole)

        castContainer.addView(item)
    }

    private fun addEmptyCast() {
        val emptyText = TextView(this).apply {
            text = "No cast found"
            setTextColor(Color.GRAY)
            textSize = 15f
        }

        castContainer.addView(emptyText)
    }

    private fun addReviewView(username: String, rating: String, comment: String, date: String) {
        val finalUsername = if (username.isBlank()) "Unknown User" else username
        val finalRating = if (rating.isBlank()) "0.0" else rating

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(20), dpToPx(16), dpToPx(20), dpToPx(16))
            setBackgroundResource(R.drawable.movie_card_bg)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, dpToPx(16))
            }
        }

        val nameText = TextView(this).apply {
            text = "$finalUsername   ★ $finalRating/5"
            setTextColor(Color.WHITE)
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
        }

        val commentText = TextView(this).apply {
            text = comment
            setTextColor(Color.LTGRAY)
            textSize = 14f
            setPadding(0, dpToPx(10), 0, 0)
        }

        val dateText = TextView(this).apply {
            text = date
            setTextColor(Color.GRAY)
            textSize = 11f
            setPadding(0, dpToPx(8), 0, 0)
        }

        card.addView(nameText)
        card.addView(commentText)
        card.addView(dateText)

        reviewContainer.addView(card)
    }

    private fun addEmptyReview() {
        val emptyText = TextView(this).apply {
            text = "No reviews yet"
            setTextColor(Color.GRAY)
            textSize = 15f
        }

        reviewContainer.addView(emptyText)
    }

    private fun buildFullUrl(path: String?): String {
        if (path.isNullOrBlank()) return ""

        val cleanPath = path.trim()

        return if (cleanPath.startsWith("http://") || cleanPath.startsWith("https://")) {
            cleanPath
        } else {
            RetrofitClient.imageBaseUrl + cleanPath
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}