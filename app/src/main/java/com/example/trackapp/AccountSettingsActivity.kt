package com.example.trackapp

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.trackapp.network.BasicResponse
import com.example.trackapp.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AccountSettingsActivity : AppCompatActivity() {

    private lateinit var rootLayout: LinearLayout
    private lateinit var btnBack: ImageView
    private lateinit var inputFullName: EditText
    private lateinit var inputUsername: EditText
    private lateinit var inputEmail: EditText
    private lateinit var btnUpdateProfile: Button
    private lateinit var btnChangePassword: Button

    private lateinit var prefs: SharedPreferences
    private var userId = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.BLACK

        prefs = getSharedPreferences("TrackAppPrefs", MODE_PRIVATE)
        userId = prefs.getInt("user_id", 0)

        if (userId == 0) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_account_settings)

        bindViews()
        applyInsets()
        loadSavedData()
        setupActions()
    }

    private fun bindViews() {
        rootLayout = findViewById(R.id.accountSettingsRoot)
        btnBack = findViewById(R.id.btnBack)
        inputFullName = findViewById(R.id.inputFullName)
        inputUsername = findViewById(R.id.inputUsername)
        inputEmail = findViewById(R.id.inputEmail)
        btnUpdateProfile = findViewById(R.id.btnUpdateProfile)
        btnChangePassword = findViewById(R.id.btnChangePassword)
    }

    private fun applyInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { view: View, insets ->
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

    private fun loadSavedData() {
        inputFullName.setText(prefs.getString("full_name", ""))
        inputUsername.setText(prefs.getString("username", ""))
        inputEmail.setText(prefs.getString("email", ""))
    }

    private fun setupActions() {
        btnBack.setOnClickListener {
            finish()
        }

        btnUpdateProfile.setOnClickListener {
            updateProfile()
        }

        btnChangePassword.setOnClickListener {
            showChangePasswordDialog()
        }
    }

    private fun updateProfile() {
        val fullName = inputFullName.text.toString().trim()
        val username = inputUsername.text.toString().trim()
        val email = inputEmail.text.toString().trim()

        if (fullName.isEmpty() || username.isEmpty() || email.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        RetrofitClient.apiService.updateProfile(userId, fullName, username, email)
            .enqueue(object : Callback<BasicResponse> {
                override fun onResponse(
                    call: Call<BasicResponse>,
                    response: Response<BasicResponse>
                ) {
                    val body = response.body()

                    if (response.isSuccessful && body?.success == true) {
                        prefs.edit()
                            .putString("full_name", fullName)
                            .putString("username", username)
                            .putString("email", email)
                            .apply()

                        Toast.makeText(
                            this@AccountSettingsActivity,
                            body.message,
                            Toast.LENGTH_SHORT
                        ).show()

                        finish()
                    } else {
                        Toast.makeText(
                            this@AccountSettingsActivity,
                            body?.message ?: "Update failed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<BasicResponse>, t: Throwable) {
                    Toast.makeText(
                        this@AccountSettingsActivity,
                        "Error: ${t.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
    }

    private fun showChangePasswordDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 10)
        }

        val currentPassword = EditText(this).apply {
            hint = "Current Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            textSize = 16f
        }

        val newPassword = EditText(this).apply {
            hint = "New Password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            textSize = 16f
        }

        layout.addView(currentPassword)
        layout.addView(newPassword)

        AlertDialog.Builder(this)
            .setTitle("Change Password")
            .setView(layout)
            .setPositiveButton("Update") { _, _ ->
                changePassword(
                    currentPassword.text.toString().trim(),
                    newPassword.text.toString().trim()
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun changePassword(currentPassword: String, newPassword: String) {
        if (currentPassword.isEmpty() || newPassword.isEmpty()) {
            Toast.makeText(this, "Please fill all password fields", Toast.LENGTH_SHORT).show()
            return
        }

        RetrofitClient.apiService.changePassword(userId, currentPassword, newPassword)
            .enqueue(object : Callback<BasicResponse> {
                override fun onResponse(
                    call: Call<BasicResponse>,
                    response: Response<BasicResponse>
                ) {
                    val body = response.body()

                    Toast.makeText(
                        this@AccountSettingsActivity,
                        body?.message ?: "Password updated",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                override fun onFailure(call: Call<BasicResponse>, t: Throwable) {
                    Toast.makeText(
                        this@AccountSettingsActivity,
                        "Error: ${t.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
    }
}