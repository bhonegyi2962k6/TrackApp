package com.example.trackapp

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.trackapp.network.LoginResponse
import com.example.trackapp.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoginActivity : AppCompatActivity() {

    private lateinit var emailField: EditText
    private lateinit var passwordField: EditText
    private lateinit var btnTogglePassword: ImageView
    private lateinit var loginButton: Button
    private lateinit var registerText: TextView
    private lateinit var prefs: SharedPreferences

    private var isPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("TrackAppPrefs", MODE_PRIVATE)

        if (prefs.getInt("user_id", 0) != 0) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_login)

        bindViews()
        setupActions()
    }

    private fun bindViews() {
        emailField = findViewById(R.id.emailInput)
        passwordField = findViewById(R.id.passwordInput)
        btnTogglePassword = findViewById(R.id.btnTogglePassword)
        loginButton = findViewById(R.id.loginButton)
        registerText = findViewById(R.id.registerText)
    }

    private fun setupActions() {
        btnTogglePassword.setOnClickListener {
            togglePasswordVisibility()
        }

        registerText.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        loginButton.setOnClickListener {
            validateAndLogin()
        }
    }

    private fun togglePasswordVisibility() {
        isPasswordVisible = !isPasswordVisible

        if (isPasswordVisible) {
            passwordField.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            btnTogglePassword.setImageResource(R.drawable.ic_close_eye)
        } else {
            passwordField.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            btnTogglePassword.setImageResource(R.drawable.ic_open_eye)
        }

        passwordField.setSelection(passwordField.text.length)
    }

    private fun validateAndLogin() {
        val email = emailField.text.toString().trim()
        val password = passwordField.text.toString().trim()

        if (email.isEmpty()) {
            emailField.error = "Email is required"
            return
        }

        if (password.isEmpty()) {
            passwordField.error = "Password is required"
            return
        }

        setLoading(true)

        RetrofitClient.apiService.loginUser(email, password)
            .enqueue(object : Callback<LoginResponse> {

                override fun onResponse(
                    call: Call<LoginResponse>,
                    response: Response<LoginResponse>
                ) {
                    setLoading(false)

                    val result = response.body()

                    if (response.isSuccessful && result != null) {
                        Toast.makeText(
                            this@LoginActivity,
                            result.message,
                            Toast.LENGTH_SHORT
                        ).show()

                        if (result.success && result.user != null) {
                            val user = result.user

                            prefs.edit()
                                .putInt("user_id", user.user_id)
                                .putString("full_name", user.full_name)
                                .putString("username", user.username)
                                .putString("email", user.email)
                                .putString("profile_image", user.profile_image)
                                .apply()

                            val intent = Intent(this@LoginActivity, HomeActivity::class.java)
                            intent.flags =
                                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                            finish()
                        }
                    } else {
                        Toast.makeText(
                            this@LoginActivity,
                            "Server error",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<LoginResponse>, t: Throwable) {
                    setLoading(false)

                    Toast.makeText(
                        this@LoginActivity,
                        "Connection failed: ${t.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
    }

    private fun setLoading(isLoading: Boolean) {
        loginButton.isEnabled = !isLoading
        loginButton.text = if (isLoading) "Logging in..." else "Login"
    }
}