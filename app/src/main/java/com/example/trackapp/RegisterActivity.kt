package com.example.trackapp

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.trackapp.network.RegisterResponse
import com.example.trackapp.network.RetrofitClient
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class RegisterActivity : AppCompatActivity() {

    private lateinit var fullNameInput: EditText
    private lateinit var usernameInput: EditText
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var confirmPasswordInput: EditText
    private lateinit var btnTogglePassword: ImageView
    private lateinit var btnToggleConfirmPassword: ImageView
    private lateinit var termsCheckBox: CheckBox
    private lateinit var registerButton: MaterialButton
    private lateinit var signInText: TextView

    private var isPasswordVisible = false
    private var isConfirmPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        bindViews()
        setupActions()
    }

    private fun bindViews() {
        fullNameInput = findViewById(R.id.fullNameInput)
        usernameInput = findViewById(R.id.usernameInput)
        emailInput = findViewById(R.id.registerEmailInput)
        passwordInput = findViewById(R.id.registerPasswordInput)
        confirmPasswordInput = findViewById(R.id.confirmPasswordInput)
        btnTogglePassword = findViewById(R.id.btnTogglePassword)
        btnToggleConfirmPassword = findViewById(R.id.btnToggleConfirmPassword)
        termsCheckBox = findViewById(R.id.termsCheckBox)
        registerButton = findViewById(R.id.registerButton)
        signInText = findViewById(R.id.signInText)
    }

    private fun setupActions() {
        btnTogglePassword.setOnClickListener {
            togglePasswordVisibility()
        }

        btnToggleConfirmPassword.setOnClickListener {
            toggleConfirmPasswordVisibility()
        }

        registerButton.setOnClickListener {
            validateAndRegister()
        }

        signInText.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun togglePasswordVisibility() {
        isPasswordVisible = !isPasswordVisible

        if (isPasswordVisible) {
            passwordInput.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            btnTogglePassword.setImageResource(R.drawable.ic_close_eye)
        } else {
            passwordInput.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            btnTogglePassword.setImageResource(R.drawable.ic_open_eye)
        }

        passwordInput.setSelection(passwordInput.text.length)
    }

    private fun toggleConfirmPasswordVisibility() {
        isConfirmPasswordVisible = !isConfirmPasswordVisible

        if (isConfirmPasswordVisible) {
            confirmPasswordInput.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            btnToggleConfirmPassword.setImageResource(R.drawable.ic_close_eye)
        } else {
            confirmPasswordInput.inputType =
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            btnToggleConfirmPassword.setImageResource(R.drawable.ic_open_eye)
        }

        confirmPasswordInput.setSelection(confirmPasswordInput.text.length)
    }

    private fun validateAndRegister() {
        val fullName = fullNameInput.text.toString().trim()
        val username = usernameInput.text.toString().trim()
        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString().trim()
        val confirmPassword = confirmPasswordInput.text.toString().trim()

        if (fullName.isEmpty()) {
            fullNameInput.error = "Full name is required"
            return
        }

        if (username.isEmpty()) {
            usernameInput.error = "Username is required"
            return
        }

        if (email.isEmpty()) {
            emailInput.error = "Email is required"
            return
        }

        if (password.isEmpty()) {
            passwordInput.error = "Password is required"
            return
        }

        if (confirmPassword.isEmpty()) {
            confirmPasswordInput.error = "Confirm password is required"
            return
        }

        if (password != confirmPassword) {
            confirmPasswordInput.error = "Passwords do not match"
            return
        }

        if (!termsCheckBox.isChecked) {
            Toast.makeText(this, "Please agree to the terms", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)

        RetrofitClient.apiService.registerUser(
            fullName,
            username,
            email,
            password
        ).enqueue(object : Callback<RegisterResponse> {

            override fun onResponse(
                call: Call<RegisterResponse>,
                response: Response<RegisterResponse>
            ) {
                setLoading(false)

                val result = response.body()

                if (response.isSuccessful && result != null) {
                    Toast.makeText(
                        this@RegisterActivity,
                        result.message,
                        Toast.LENGTH_SHORT
                    ).show()

                    if (result.success) {
                        startActivity(Intent(this@RegisterActivity, LoginActivity::class.java))
                        finish()
                    }

                } else {
                    Toast.makeText(
                        this@RegisterActivity,
                        "Server error",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onFailure(call: Call<RegisterResponse>, t: Throwable) {
                setLoading(false)

                Toast.makeText(
                    this@RegisterActivity,
                    "Connection failed: ${t.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        })
    }

    private fun setLoading(isLoading: Boolean) {
        registerButton.isEnabled = !isLoading
        registerButton.text = if (isLoading) "Registering..." else "Register  →"
    }
}