package com.advancegaming.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.advancegaming.app.domain.model.NotifPref
import com.advancegaming.app.domain.model.NotificationPrefs
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "user_prefs")

/** শুধু non-sensitive UI preference। কোনো secret/token এখানে রাখা হয় না। */
@Singleton
class UserPrefsRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private val onboardingKey = booleanPreferencesKey("onboarding_done")
    private val countryKey = stringPreferencesKey("pending_country")
    private fun prefKey(p: NotifPref) = booleanPreferencesKey("notif_" + p.name.lowercase())
    private val themeKey = stringPreferencesKey("theme_mode")

    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[onboardingKey] ?: false }
    val pendingCountry: Flow<String?> = context.dataStore.data.map { it[countryKey] }

    val notificationPrefs: Flow<NotificationPrefs> = context.dataStore.data.map {
        NotificationPrefs(
            matches = it[prefKey(NotifPref.Matches)] ?: true,
            results = it[prefKey(NotifPref.Results)] ?: true,
            prizes = it[prefKey(NotifPref.Prizes)] ?: true,
            announcements = it[prefKey(NotifPref.Announcements)] ?: true,
        )
    }

    /** "system" | "light" | "dark" — সিস্টেম ডিফল্ট */
    val themeMode: Flow<String> = context.dataStore.data.map { it[themeKey] ?: "system" }
    suspend fun setThemeMode(mode: String) { context.dataStore.edit { it[themeKey] = mode } }

    suspend fun setOnboardingDone() { context.dataStore.edit { it[onboardingKey] = true } }

    /** Phase 2-এ Supabase profile তৈরির সময় পাঠানো হবে; সেখানে server-side যাচাই হবে। */
    suspend fun setPendingCountry(code: String) { context.dataStore.edit { it[countryKey] = code } }

    /** পরে server-এর notification_preferences টেবিলের সঙ্গে sync হবে। */
    suspend fun setNotificationPref(pref: NotifPref, value: Boolean) { context.dataStore.edit { it[prefKey(pref)] = value } }
}
