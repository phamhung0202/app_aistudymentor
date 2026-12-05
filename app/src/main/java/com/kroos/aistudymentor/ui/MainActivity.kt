package com.kroos.aistudymentor.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.NavigationUI
import androidx.navigation.ui.setupWithNavController
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.data.NotificationPrefs
import com.kroos.aistudymentor.data.NotificationRepository
import com.kroos.aistudymentor.data.WeeklySummaryWorker
import com.kroos.aistudymentor.databinding.ActivityMainBinding
import com.kroos.aistudymentor.ui.notification.LevelUpDetailActivity
import com.kroos.aistudymentor.ui.notification.WeeklySummaryDetailActivity
import com.kroos.aistudymentor.util.StatusBarUtils
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private lateinit var authRepo: AuthRepository
    private lateinit var notificationRepo: NotificationRepository

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StatusBarUtils.setupStatusBar(this, isLightBackground = true)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        authRepo = AuthRepository(this)
        notificationRepo = NotificationRepository(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        WeeklySummaryWorker.scheduleNextWeeklySummary(this)

        ViewCompat.setOnApplyWindowInsetsListener(b.rootMain) { _, insets ->
            val statusBarInset = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val navBarInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val isKeyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime())

            b.toolbar.setPadding(
                b.toolbar.paddingLeft,
                statusBarInset.top,
                b.toolbar.paddingRight,
                b.toolbar.paddingBottom
            )

            b.layoutBottomNavContainer.setPadding(
                b.layoutBottomNavContainer.paddingLeft,
                b.layoutBottomNavContainer.paddingTop,
                b.layoutBottomNavContainer.paddingRight,
                navBarInset.bottom
            )

            b.layoutBottomNavContainer.isVisible = !isKeyboardVisible

            insets
        }

        val navHost = supportFragmentManager
            .findFragmentById(b.navHost.id) as NavHostFragment
        val navController = navHost.navController

        b.bottomNav.setupWithNavController(navController)

        b.bottomNav.setOnItemSelectedListener { item ->
            hideKeyboard()
            NavigationUI.onNavDestinationSelected(item, navController)
        }

        b.layoutBellContainer.setOnClickListener {
            hideKeyboard()
            if (navController.currentDestination?.id != R.id.notificationsFragment) {
                navController.navigate(R.id.notificationsFragment)
            }
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            hideKeyboard()
            b.toolbar.title = ""
            b.toolbar.isVisible = (destination.id != R.id.notificationsFragment)
            b.layoutBellContainer.isVisible = (destination.id != R.id.notificationsFragment)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (navController.currentDestination?.id != R.id.askFragment) {
                    navController.popBackStack(R.id.askFragment, false)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        handleSystemNotificationIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        updateUnreadBadge()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSystemNotificationIntent(intent)
    }

    private fun updateUnreadBadge() {
        val uid = authRepo.currentUid ?: return
        lifecycleScope.launch {
            val unreadCount = notificationRepo.getUnreadCount(uid)
            if (unreadCount > 0) {
                b.txtUnreadBadge.isVisible = true
                b.txtUnreadBadge.text = if (unreadCount > 99) "99+" else unreadCount.toString()
            } else {
                b.txtUnreadBadge.isVisible = false
            }
        }
    }

    private fun handleSystemNotificationIntent(intent: Intent?) {
        if (intent == null) return
        val notifId = intent.getStringExtra("extra_notification_id") ?: return
        val category = intent.getStringExtra("extra_category") ?: return
        val targetId = intent.getStringExtra("extra_target_id").orEmpty()
        val uid = authRepo.currentUid ?: return

        lifecycleScope.launch {
            notificationRepo.markAsRead(uid, notifId)
            updateUnreadBadge()

            when (category) {
                NotificationPrefs.CATEGORY_WEEKLY_SUMMARY -> {
                    val detailIntent = Intent(this@MainActivity, WeeklySummaryDetailActivity::class.java).apply {
                        putExtra("extra_period_key", targetId)
                    }
                    startActivity(detailIntent)
                }
                NotificationPrefs.CATEGORY_LEVEL_UP -> {
                    val detailIntent = Intent(this@MainActivity, LevelUpDetailActivity::class.java).apply {
                        putExtra("extra_data_json", targetId)
                    }
                    startActivity(detailIntent)
                }
                NotificationPrefs.CATEGORY_STUDY_REMINDER -> {
                    val navHost = supportFragmentManager.findFragmentById(b.navHost.id) as? NavHostFragment
                    navHost?.navController?.navigate(R.id.historyFragment)
                }
                NotificationPrefs.CATEGORY_MOTIVATION -> {
                    val navHost = supportFragmentManager.findFragmentById(b.navHost.id) as? NavHostFragment
                    navHost?.navController?.navigate(R.id.quizFragment)
                }
            }
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        currentFocus?.let { view ->
            imm?.hideSoftInputFromWindow(view.windowToken, 0)
            view.clearFocus()
        }
    }
}
