package com.advancegaming.admin

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.advancegaming.admin.databinding.ActivityLoginBinding
import com.advancegaming.admin.viewmodel.AdminViewModel
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: AdminViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Check if already logged in
        if (viewModel.isLoggedIn()) {
            navigateToMain()
            return
        }

        setupClickListeners()
        observeViewModel()
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (email.isEmpty()) {
                binding.tilEmail.error = "ইমেইল দিন"
                return@setOnClickListener
            }
            if (password.isEmpty()) {
                binding.tilPassword.error = "পাসওয়ার্ড দিন"
                return@setOnClickListener
            }

            binding.tilEmail.error = null
            binding.tilPassword.error = null
            viewModel.login(email, password)
        }
    }

    private fun observeViewModel() {
        viewModel.loginState.observe(this) { state ->
            when (state) {
                is AdminViewModel.LoginState.Loading -> {
                    binding.btnLogin.isEnabled = false
                    binding.btnLogin.text = "লগইন হচ্ছে..."
                    binding.progressBar.visibility = android.view.View.VISIBLE
                }
                is AdminViewModel.LoginState.Success -> {
                    binding.progressBar.visibility = android.view.View.GONE
                    val prefs = getSharedPreferences("admin_prefs", MODE_PRIVATE)
                    prefs.edit()
                        .putString("user_role", "admin")
                        .remove("mod_permissions")
                        .apply()
                    navigateToMain()
                }
                is AdminViewModel.LoginState.ModeratorSuccess -> {
                    binding.progressBar.visibility = android.view.View.GONE
                    val prefs = getSharedPreferences("admin_prefs", MODE_PRIVATE)
                    prefs.edit()
                        .putString("user_role", "moderator")
                        .putStringSet("mod_permissions", state.permissions.toSet())
                        .apply()
                    Toast.makeText(this, "মডারেটর হিসেবে লগইন সফল", Toast.LENGTH_SHORT).show()
                    navigateToMain()
                }
                is AdminViewModel.LoginState.Error -> {
                    binding.btnLogin.isEnabled = true
                    binding.btnLogin.text = "লগইন করুন"
                    binding.progressBar.visibility = android.view.View.GONE
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                }
                is AdminViewModel.LoginState.NotAdmin -> {
                    binding.btnLogin.isEnabled = true
                    binding.btnLogin.text = "লগইন করুন"
                    binding.progressBar.visibility = android.view.View.GONE
                    Toast.makeText(this, "আপনি Admin নন! অ্যাক্সেস নিষিদ্ধ।", Toast.LENGTH_LONG).show()
                }
                null -> {
                    binding.btnLogin.isEnabled = true
                    binding.btnLogin.text = "লগইন করুন"
                    binding.progressBar.visibility = android.view.View.GONE
                }
            }
        }
    }

    private fun navigateToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
