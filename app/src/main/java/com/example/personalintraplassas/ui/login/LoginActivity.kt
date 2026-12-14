package com.example.personalintraplassas.ui.login

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.example.personalintraplassas.MainActivity
import com.example.personalintraplassas.R
import com.example.personalintraplassas.data.local.SessionManager
import com.example.personalintraplassas.data.remote.PortalType
import com.example.personalintraplassas.data.remote.RetrofitClient
import com.example.personalintraplassas.data.repository.AuthRepository
import com.example.personalintraplassas.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var viewModel: LoginViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sessionManager = SessionManager(this)
        if (sessionManager.isLoggedIn()) {
            navigateToMain()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        setupWindowInsets()

        val repository = AuthRepository(
            apiService = RetrofitClient.getAuthApiService(this),
            sessionManager = sessionManager,
        )
        viewModel = ViewModelProvider(this, LoginViewModelFactory(repository))[LoginViewModel::class.java]

        setupListeners()
        observeUiState()
    }

    private fun setupWindowInsets() {
        val headerContent = binding.loginHeaderContent
        val initialTopPadding = headerContent.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(headerContent) { view, insets ->
            val statusBarTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            view.setPadding(
                view.paddingLeft,
                initialTopPadding + statusBarTop,
                view.paddingRight,
                view.paddingBottom,
            )
            insets
        }

        val container = binding.loginContainer
        val initialBottomPadding = container.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(container) { view, insets ->
            val bottomInset = insets.getInsets(
                WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.ime(),
            ).bottom
            view.setPadding(
                view.paddingLeft,
                view.paddingTop,
                view.paddingRight,
                initialBottomPadding + bottomInset,
            )
            insets
        }
    }

    private fun setupListeners() {
        binding.tvPortalColaborador.setOnClickListener {
            viewModel.selectPortal(PortalType.COLABORADOR)
        }
        binding.tvPortalJefe.setOnClickListener {
            viewModel.selectPortal(PortalType.JEFE)
        }
        binding.etUsuario.doAfterTextChanged {
            binding.tilUsuario.error = null
            viewModel.clearError()
        }
        binding.etPassword.doAfterTextChanged {
            binding.tilPassword.error = null
            viewModel.clearError()
        }
        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }
        binding.btnLogin.setOnClickListener {
            attemptLogin()
        }
    }

    private fun attemptLogin() {
        val usuario = binding.etUsuario.text?.toString().orEmpty().trim()
        val password = binding.etPassword.text?.toString().orEmpty()

        var hasError = false
        if (usuario.isEmpty()) {
            binding.tilUsuario.error = getString(R.string.login_error_empty_user)
            hasError = true
        }
        if (password.isEmpty()) {
            binding.tilPassword.error = getString(R.string.login_error_empty_password)
            hasError = true
        }
        if (hasError) return

        viewModel.login(usuario = usuario, password = password)
    }

    private fun observeUiState() {
        viewModel.selectedPortal.observe(this) { portal ->
            updatePortalSwitchUi(portal)
        }

        viewModel.uiState.observe(this) { state ->
            when (state) {
                is LoginUiState.Idle -> {
                    setLoading(isLoading = false)
                    binding.tvError.visibility = View.GONE
                }
                is LoginUiState.Loading -> {
                    setLoading(isLoading = true)
                    binding.tvError.visibility = View.GONE
                }
                is LoginUiState.Success -> {
                    setLoading(isLoading = false)
                    navigateToMain()
                }
                is LoginUiState.Error -> {
                    setLoading(isLoading = false)
                    binding.tvError.text = state.message
                    binding.tvError.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun updatePortalSwitchUi(portal: PortalType) {
        val isJefe = portal == PortalType.JEFE
        val activeColor = ContextCompat.getColor(this, R.color.header_background)
        val inactiveColor = ContextCompat.getColor(this, R.color.nav_text_inactive)

        binding.tvPortalColaborador.setTextColor(if (isJefe) inactiveColor else activeColor)
        binding.tvPortalColaborador.setTypeface(null, if (isJefe) Typeface.NORMAL else Typeface.BOLD)

        binding.tvPortalJefe.setTextColor(if (isJefe) activeColor else inactiveColor)
        binding.tvPortalJefe.setTypeface(null, if (isJefe) Typeface.BOLD else Typeface.NORMAL)

        binding.tvLoginBannerSubtitle.setText(
            if (isJefe) R.string.login_subtitle_banner_jefe else R.string.login_subtitle_banner,
        )

        binding.portalSwitchThumb.post {
            val targetX = if (isJefe) binding.tvPortalColaborador.width.toFloat() else 0f
            binding.portalSwitchThumb.animate()
                .translationX(targetX)
                .setDuration(220L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.btnLogin.isEnabled = !isLoading
        binding.btnLogin.text = if (isLoading) "" else getString(R.string.login_button)
        binding.progressLogin.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.etUsuario.isEnabled = !isLoading
        binding.etPassword.isEnabled = !isLoading
        binding.tvPortalColaborador.isEnabled = !isLoading
        binding.tvPortalJefe.isEnabled = !isLoading
    }

    private fun navigateToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
