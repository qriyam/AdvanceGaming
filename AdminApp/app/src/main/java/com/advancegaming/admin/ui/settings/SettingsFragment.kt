package com.advancegaming.admin.ui.settings

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.advancegaming.admin.databinding.FragmentSettingsBinding
import com.advancegaming.admin.viewmodel.AdminViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AdminViewModel by activityViewModels()
    private val firestore = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Show Current Admin Email
        val currentEmail = FirebaseAuth.getInstance().currentUser?.email ?: "Unknown Admin"
        binding.tvAdminEmail.text = currentEmail

        // Load saved theme preference
        val prefs = requireContext().getSharedPreferences("admin_prefs", Context.MODE_PRIVATE)
        val currentTheme = prefs.getInt("theme_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

        when (currentTheme) {
            AppCompatDelegate.MODE_NIGHT_NO -> binding.rbThemeLight.isChecked = true
            AppCompatDelegate.MODE_NIGHT_YES -> binding.rbThemeDark.isChecked = true
            else -> binding.rbThemeSystem.isChecked = true
        }

        binding.rgThemeMode.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                binding.rbThemeLight.id -> AppCompatDelegate.MODE_NIGHT_NO
                binding.rbThemeDark.id -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
            prefs.edit().putInt("theme_mode", mode).apply()
            AppCompatDelegate.setDefaultNightMode(mode)
        }

        binding.btnLogout.setOnClickListener {
            viewModel.logout()
        }

        // Load app settings from Firestore
        loadAppSettings()

        // Save App Settings
        binding.btnSaveAppSettings.setOnClickListener {
            saveAppSettings()
        }

        // Save Notification Settings
        binding.btnSaveNotifSettings.setOnClickListener {
            saveNotifSettings()
        }

        // Save Legal Content
        binding.btnSaveLegalContent.setOnClickListener {
            saveLegalContent()
        }

        // Save Home Banner
        binding.btnSaveBanner.setOnClickListener {
            saveBanner()
        }
    }

    private fun loadAppSettings() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val doc = firestore.collection("adminSettings").document("appConfig").get().await()
                if (doc.exists()) {
                    binding.switchMaintenance.isChecked = doc.getBoolean("maintenanceMode") ?: false
                    binding.switchRegistration.isChecked = doc.getBoolean("registrationEnabled") ?: true
                    binding.switchForceUpdate.isChecked = doc.getBoolean("forceUpdate") ?: false
                    binding.etMinVersion.setText(doc.getString("minVersion") ?: "1.0.0")
                    binding.switchJoiningCodeRequired.isChecked = doc.getBoolean("joiningCodeRequired") ?: true
                    binding.etBkashNumber.setText(doc.getString("bkashNumber") ?: "")
                    binding.etNagadNumber.setText(doc.getString("nagadNumber") ?: "")
                    binding.etBrevoApiKey.setText(doc.getString("brevoApiKey") ?: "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")
                    binding.etBrevoSenderEmail.setText(doc.getString("brevoSenderEmail") ?: "mr.ariyanahmad@gmail.com")

                    // Notification settings
                    binding.switchNotifMatches.isChecked = doc.getBoolean("notifMatches") ?: true
                    binding.switchNotifResults.isChecked = doc.getBoolean("notifResults") ?: true
                    binding.switchNotifPrizes.isChecked = doc.getBoolean("notifPrizes") ?: true
                    binding.switchNotifAnnouncements.isChecked = doc.getBoolean("notifAnnouncements") ?: true

                    // Legal content
                    val privacyText = doc.getString("privacyContent") ?: doc.getString("privacyPolicyText") ?: doc.getString("privacyPolicyUrl") ?: ""
                    val termsText = doc.getString("termsContent") ?: doc.getString("termsText") ?: doc.getString("termsUrl") ?: ""
                    binding.etPrivacyPolicyUrl.setText(privacyText)
                    binding.etTermsUrl.setText(termsText)
                    binding.etSupportContact.setText(doc.getString("supportContact") ?: "")
                }

                // Load home banner
                val bannerSnap = firestore.collection("banners").limit(1).get().await()
                if (!bannerSnap.isEmpty) {
                    val bDoc = bannerSnap.documents[0]
                    binding.etBannerTitle.setText(bDoc.getString("title") ?: "")
                    binding.etBannerSubtitle.setText(bDoc.getString("subtitle") ?: "")
                    binding.etBannerImageUrl.setText(bDoc.getString("imageUrl") ?: "")
                    binding.etBannerBadge.setText(bDoc.getString("badge") ?: "")
                }
            } catch (e: Exception) {
                // If network/firestore error or document doesn't exist yet, leave defaults
            }
        }
    }

    private fun saveBanner() {
        val title = binding.etBannerTitle.text?.toString()?.trim().orEmpty()
        val subtitle = binding.etBannerSubtitle.text?.toString()?.trim().orEmpty()
        val imageUrl = binding.etBannerImageUrl.text?.toString()?.trim().orEmpty()
        val badge = binding.etBannerBadge.text?.toString()?.trim()?.ifBlank { "ইভেন্ট" } ?: "ইভেন্ট"

        if (title.isEmpty()) {
            Toast.makeText(requireContext(), "ব্যানার শিরোনাম লিখুন", Toast.LENGTH_SHORT).show()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val bannerData = mapOf(
                    "title" to title,
                    "subtitle" to subtitle,
                    "imageUrl" to imageUrl,
                    "badge" to badge,
                    "active" to true,
                    "updatedAt" to System.currentTimeMillis()
                )
                firestore.collection("banners").document("main_home_banner").set(bannerData, SetOptions.merge()).await()
                Toast.makeText(requireContext(), "হোম পেজ ব্যানার সফলভাবে সেভ হয়েছে!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "ব্যানার সেভ ব্যর্থ: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveAppSettings() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val data = mapOf(
                    "maintenanceMode" to binding.switchMaintenance.isChecked,
                    "registrationEnabled" to binding.switchRegistration.isChecked,
                    "forceUpdate" to binding.switchForceUpdate.isChecked,
                    "minVersion" to (binding.etMinVersion.text?.toString()?.trim() ?: "1.0.0"),
                    "joiningCodeRequired" to binding.switchJoiningCodeRequired.isChecked,
                    "bkashNumber" to (binding.etBkashNumber.text?.toString()?.trim() ?: ""),
                    "nagadNumber" to (binding.etNagadNumber.text?.toString()?.trim() ?: ""),
                    "brevoApiKey" to (binding.etBrevoApiKey.text?.toString()?.trim() ?: ""),
                    "brevoSenderEmail" to (binding.etBrevoSenderEmail.text?.toString()?.trim() ?: ""),
                    "updatedAt" to System.currentTimeMillis()
                )
                firestore.collection("adminSettings").document("appConfig").set(data, SetOptions.merge()).await()
                Toast.makeText(requireContext(), "অ্যাপ কন্ট্রোল সেটিংস সেভ হয়েছে", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "সেভ ব্যর্থ: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveNotifSettings() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val data = mapOf(
                    "notifMatches" to binding.switchNotifMatches.isChecked,
                    "notifResults" to binding.switchNotifResults.isChecked,
                    "notifPrizes" to binding.switchNotifPrizes.isChecked,
                    "notifAnnouncements" to binding.switchNotifAnnouncements.isChecked,
                    "updatedAt" to System.currentTimeMillis()
                )
                firestore.collection("adminSettings").document("appConfig").set(data, SetOptions.merge()).await()
                Toast.makeText(requireContext(), "নোটিফিকেশন সেটিংস সেভ হয়েছে", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "সেভ ব্যর্থ: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveLegalContent() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val privacyText = binding.etPrivacyPolicyUrl.text?.toString()?.trim() ?: ""
                val termsText = binding.etTermsUrl.text?.toString()?.trim() ?: ""
                val data = mapOf(
                    "privacyPolicyText" to privacyText,
                    "privacyContent" to privacyText,
                    "termsText" to termsText,
                    "termsContent" to termsText,
                    "supportContact" to (binding.etSupportContact.text?.toString()?.trim() ?: ""),
                    "updatedAt" to System.currentTimeMillis()
                )
                firestore.collection("adminSettings").document("appConfig").set(data, SetOptions.merge()).await()
                Toast.makeText(requireContext(), "লিগ্যাল ও পলিসি টেক্সট সেভ হয়েছে", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "সেভ ব্যর্থ: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
