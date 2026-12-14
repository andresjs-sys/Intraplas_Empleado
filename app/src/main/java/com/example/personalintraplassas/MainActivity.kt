package com.example.personalintraplassas

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.example.personalintraplassas.data.local.SessionManager
import com.example.personalintraplassas.databinding.ActivityMainBinding
import com.example.personalintraplassas.ui.login.LoginActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private lateinit var sessionManager: SessionManager
    private val inactivityHandler = Handler(Looper.getMainLooper())
    private var lastInteractionAt = 0L
    private var inactivityTimerRunning = false
    private var sessionExpired = false

    private val inactivityTicker = object : Runnable {
        override fun run() {
            updateSessionCountdown()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sessionManager = SessionManager(this)
        lastInteractionAt = SystemClock.elapsedRealtime()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false

        setupWindowInsets()
        applyUserHeaderFromSession()

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment_activity_main) as NavHostFragment
        navController = navHostFragment.navController

        setupFooterNavigation()
        binding.headerLayout.btnLogout.setOnClickListener { logout() }
    }

    override fun onResume() {
        super.onResume()
        if (sessionManager.isLoggedIn() && !sessionExpired) {
            inactivityTimerRunning = true
            updateSessionCountdown()
        }
    }

    override fun onPause() {
        inactivityTimerRunning = false
        inactivityHandler.removeCallbacks(inactivityTicker)
        super.onPause()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        if (sessionExpired) return

        lastInteractionAt = SystemClock.elapsedRealtime()
        if (inactivityTimerRunning) {
            inactivityHandler.removeCallbacks(inactivityTicker)
            updateSessionCountdown()
        }
    }

    private fun updateSessionCountdown() {
        val remainingMs = INACTIVITY_TIMEOUT_MS - (SystemClock.elapsedRealtime() - lastInteractionAt)
        if (remainingMs <= 0L) {
            expireSession()
            return
        }

        val remainingSeconds = (remainingMs + 999L) / 1000L
        binding.headerLayout.tvSessionCountdown.text = getString(
            R.string.session_countdown,
            remainingSeconds / 60L,
            remainingSeconds % 60L,
        )
        if (inactivityTimerRunning) {
            inactivityHandler.postDelayed(inactivityTicker, COUNTDOWN_INTERVAL_MS)
        }
    }

    private fun expireSession() {
        if (sessionExpired) return
        sessionExpired = true
        inactivityTimerRunning = false
        inactivityHandler.removeCallbacks(inactivityTicker)
        sessionManager.clearSession()

        val expirationDialog = AlertDialog.Builder(this)
            .setTitle(R.string.session_expired_title)
            .setMessage(R.string.session_expired_message)
            .setCancelable(false)
            .setPositiveButton(R.string.session_expired_action) { _, _ ->
                navigateToLogin()
            }
            .create()
        expirationDialog.setOnShowListener {
            inactivityHandler.postDelayed({
                if (!isFinishing) {
                    expirationDialog.dismiss()
                    navigateToLogin()
                }
            }, SESSION_EXPIRATION_DIALOG_MS)
        }
        expirationDialog.show()
    }

    private fun applyUserHeaderFromSession() {
        val userName = sessionManager.getUserName()
        val userArea = sessionManager.getUserRole()
            ?.substringAfter(" - ")
            ?.trim()
            .orEmpty()
        if (!userName.isNullOrBlank()) {
            updateHeader(
                greeting = "Hola, $userName 👋",
                role = userArea,
            )
        }
    }

    private fun setupWindowInsets() {
        val headerContent = binding.headerLayout.headerContent
        val initialHeaderTopPadding = headerContent.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(headerContent) { view, insets ->
            val statusBarTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            view.setPadding(
                view.paddingLeft,
                initialHeaderTopPadding + statusBarTop,
                view.paddingRight,
                view.paddingBottom,
            )
            insets
        }

        val footerContainer = binding.footerLayout.footerItemsContainer
        val initialFooterBottomPadding = footerContainer.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(footerContainer) { view, insets ->
            val navBarBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            view.setPadding(
                view.paddingLeft,
                view.paddingTop,
                view.paddingRight,
                initialFooterBottomPadding + navBarBottom,
            )
            insets
        }
    }

    private fun setupFooterNavigation() {
        val footer = binding.footerLayout
        val tabDestinations = listOf(
            Triple(footer.tabInicio, footer.tvTabInicio, R.id.navigation_home),
            Triple(footer.tabTurnos, footer.tvTabTurnos, R.id.navigation_turnos),
            Triple(footer.tabSolicitar, footer.tvTabSolicitar, R.id.navigation_solicitar),
            Triple(footer.tabTramites, footer.tvTabTramites, R.id.navigation_tramites),
            Triple(footer.tabAsistente, footer.tvTabAsistente, R.id.navigation_asistente),
        )

        tabDestinations.forEach { (tabView, _, destinationId) ->
            tabView.setOnClickListener {
                if (destinationId == R.id.navigation_home) {
                    if (
                        navController.currentDestination?.id != R.id.navigation_home &&
                        !navController.popBackStack(R.id.navigation_home, inclusive = false)
                    ) {
                        navController.navigate(
                            R.id.navigation_home,
                            null,
                            NavOptions.Builder()
                                .setPopUpTo(navController.graph.id, inclusive = false)
                                .setLaunchSingleTop(true)
                                .build(),
                        )
                    }
                } else if (navController.currentDestination?.id != destinationId) {
                    val navOptions = NavOptions.Builder()
                        .setLaunchSingleTop(true)
                        .setRestoreState(true)
                        .setPopUpTo(
                            navController.graph.findStartDestination().id,
                            inclusive = false,
                            saveState = true,
                        )
                        .build()
                    navController.navigate(destinationId, null, navOptions)
                }
            }
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            tabDestinations.forEach { (_, labelView, destinationId) ->
                updateTabLabelStyle(labelView, isSelected = destination.id == destinationId)
            }
        }
    }

    private fun updateTabLabelStyle(labelView: TextView, isSelected: Boolean) {
        val colorRes = if (isSelected) R.color.nav_text_active else R.color.nav_text_inactive
        labelView.setTextColor(ContextCompat.getColor(this, colorRes))
        labelView.setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
    }

    fun updateHeader(greeting: String, role: String) {
        binding.headerLayout.textViewSaludo.text = greeting
        binding.headerLayout.textViewCargo.text = role
    }

    fun logout() {
        sessionManager.clearSession()
        navigateToLogin()
    }

    private fun navigateToLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    companion object {
        private const val INACTIVITY_TIMEOUT_MS = 15 * 60 * 1000L
        private const val COUNTDOWN_INTERVAL_MS = 1000L
        private const val SESSION_EXPIRATION_DIALOG_MS = 5000L
    }
}
