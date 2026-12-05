package com.kroos.aistudymentor.ui.auth

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.util.Patterns
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.databinding.ActivityRegisterBinding
import com.kroos.aistudymentor.util.PasswordRules
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var b: ActivityRegisterBinding
    private val repo = AuthRepository()

    private val mutedColorList by lazy {
        ColorStateList.valueOf(ContextCompat.getColor(this, R.color.muted))
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.kroos.aistudymentor.util.StatusBarUtils.setupStatusBar(this, isLightBackground = true)
        b = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(b.root)

        keepEyeIconsMuted()

        com.kroos.aistudymentor.util.KeyboardUtils.setupKeyboardAwareLayout(
            rootView = b.rootRegisterParent,
            scrollContainer = b.rootRegister,
            topInsetView = b.btnBack
        )

        b.rootRegister.setOnTouchListener { _, _ ->
            hideKeyboard()
            false
        }

        b.btnBack.setOnClickListener {
            hideKeyboard()
            onBackPressedDispatcher.onBackPressed()
        }

        b.edtEmail.doAfterTextChanged {
            b.tilEmail.error = null
        }

        b.edtPassword.doAfterTextChanged { text ->
            val p = text?.toString().orEmpty()
            b.tilPassword.error = null
            keepEyeIconsMuted()
            b.txtStrength.text = PasswordRules.problemWith(p) ?: "Password meets requirements"
        }

        b.edtConfirm.doAfterTextChanged {
            b.tilConfirm.error = null
            keepEyeIconsMuted()
        }

        b.btnRegister.setOnClickListener {
            hideKeyboard()
            doRegister()
        }
    }

    private fun keepEyeIconsMuted() {
        b.tilPassword.setEndIconTintList(mutedColorList)
        b.tilConfirm.setEndIconTintList(mutedColorList)
    }

    private fun doRegister() {
        val email = b.edtEmail.text.toString().trim()
        val password = b.edtPassword.text.toString()
        val confirm = b.edtConfirm.text.toString()

        b.tilEmail.error = null
        b.tilPassword.error = null
        b.tilConfirm.error = null
        keepEyeIconsMuted()

        var hasError = false

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.error = "Invalid email address"
            hasError = true
        }

        val passwordProblem = PasswordRules.problemWith(password)
        if (passwordProblem != null) {
            b.tilPassword.error = passwordProblem
            keepEyeIconsMuted()
            hasError = true
        }

        if (password.isNotEmpty() && password != confirm) {
            b.tilConfirm.error = "Passwords do not match"
            keepEyeIconsMuted()
            hasError = true
        } else if (password.isEmpty() && confirm.isNotEmpty()) {
            b.tilConfirm.error = "Passwords do not match"
            keepEyeIconsMuted()
            hasError = true
        }

        if (hasError) {
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            repo.register(email, password)
                .onSuccess {
                    startActivity(Intent(this@RegisterActivity, OnboardingActivity::class.java))
                    finish()
                }
                .onFailure {
                    Toast.makeText(this@RegisterActivity, friendly(it), Toast.LENGTH_LONG).show()
                }
            setLoading(false)
        }
    }

    private fun setLoading(loading: Boolean) {
        b.progress.isVisible = loading
        b.btnRegister.isEnabled = !loading
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        currentFocus?.let { view ->
            imm?.hideSoftInputFromWindow(view.windowToken, 0)
            view.clearFocus()
        }
    }

    private fun friendly(e: Throwable): String = when (e) {
        is FirebaseAuthUserCollisionException -> "This email is already registered"
        is FirebaseAuthWeakPasswordException -> "Password is too weak"
        is FirebaseNetworkException -> "No network connection"
        else -> "Registration failed: " + (e.message ?: "")
    }
}
