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
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.databinding.ActivityLoginBinding
import com.kroos.aistudymentor.ui.MainActivity
import com.google.firebase.FirebaseNetworkException
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var b: ActivityLoginBinding
    private val repo = AuthRepository()

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.kroos.aistudymentor.util.StatusBarUtils.setupStatusBar(this, isLightBackground = true)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        val mutedColor = ContextCompat.getColor(this, R.color.muted)
        b.tilPassword.setEndIconTintList(ColorStateList.valueOf(mutedColor))

        com.kroos.aistudymentor.util.KeyboardUtils.setupKeyboardAwareLayout(
            rootView = b.rootLogin,
            scrollContainer = b.rootLogin
        )

        // Dismiss keyboard on tapping empty area outside input fields
        b.rootLogin.setOnTouchListener { _, _ ->
            hideKeyboard()
            false
        }

        b.btnLogin.setOnClickListener {
            hideKeyboard()
            doLogin()
        }

        b.txtGoRegister.setOnClickListener {
            hideKeyboard()
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    override fun onStart() {
        super.onStart()
        if (repo.currentUid != null) goMain()
    }

    private fun doLogin() {
        val email = b.edtEmail.text.toString().trim()
        val password = b.edtPassword.text.toString()

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.edtEmail.error = "Invalid email address"
            return
        }
        if (password.isEmpty()) {
            b.edtPassword.error = "Please enter password"
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            repo.login(email, password)
                .onSuccess { goMain() }
                .onFailure {
                    Toast.makeText(this@LoginActivity, friendly(it), Toast.LENGTH_LONG).show()
                }
            setLoading(false)
        }
    }

    private fun goMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun setLoading(loading: Boolean) {
        b.progress.isVisible = loading
        b.btnLogin.isEnabled = !loading
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        currentFocus?.let { view ->
            imm?.hideSoftInputFromWindow(view.windowToken, 0)
            view.clearFocus()
        }
    }

    private fun friendly(e: Throwable): String = when (e) {
        is FirebaseNetworkException -> "No network connection"
        else -> "Incorrect email or password"
    }
}
