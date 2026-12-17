package com.advancegaming.admin

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.advancegaming.admin.databinding.ActivityMainBinding
import com.advancegaming.admin.viewmodel.AdminViewModel
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: AdminViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Apply saved theme preference on start
        val prefs = getSharedPreferences("admin_prefs", MODE_PRIVATE)
        val currentTheme = prefs.getInt("theme_mode", androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(currentTheme)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        val navView: BottomNavigationView = binding.navView
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment_activity_main) as NavHostFragment
        val navController = navHostFragment.navController

        val appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.navigation_dashboard,
                R.id.navigation_users,
                R.id.navigation_matches,
                R.id.navigation_notifications,
                R.id.navigation_settings
            )
        )
        setupActionBarWithNavController(navController, appBarConfiguration)
        navView.setupWithNavController(navController)

        // Apply RBAC: if user is moderator, restrict visible menu items
        val role = prefs.getString("user_role", "admin")
        if (role == "moderator") {
            val permissions = prefs.getStringSet("mod_permissions", emptySet()) ?: emptySet()
            if (!permissions.contains("users")) {
                navView.menu.findItem(R.id.navigation_users)?.isVisible = false
            }
            if (!permissions.contains("matches")) {
                navView.menu.findItem(R.id.navigation_matches)?.isVisible = false
            }
            if (!permissions.contains("notifications")) {
                navView.menu.findItem(R.id.navigation_notifications)?.isVisible = false
            }
            // Settings is admin only
            navView.menu.findItem(R.id.navigation_settings)?.isVisible = false
            supportActionBar?.subtitle = "মডারেটর প্যানেল"
        }

        // Observe auth state - if logged out, go to login
        viewModel.authState.observe(this) { isLoggedIn ->
            if (!isLoggedIn) {
                prefs.edit().remove("user_role").remove("mod_permissions").apply()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logout -> {
                viewModel.logout()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
