package com.advancegaming.app.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.advancegaming.app.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import javax.inject.Inject

class GoogleSignInHelper @Inject constructor() {
    val isConfigured: Boolean get() = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    private fun Context.findActivity(): Activity? {
        var ctx = this
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    /** Activity context লাগে (bottom sheet দেখানোর জন্য); কোথাও সংরক্ষণ করা হয় না। */
    suspend fun getIdToken(context: Context): Result<String> = runCatching {
        val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        Log.d("GoogleSignInHelper", "Initiating Google Sign-In with Client ID: $clientId")
        require(clientId.isNotBlank()) { "Google Web Client ID is blank" }

        val activity = context.findActivity() ?: (context as? Activity)
            ?: error("Context is not an Activity (Activity is required for CredentialManager)")

        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(clientId)
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .build()

        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(clientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .addCredentialOption(signInWithGoogleOption)
            .build()

        val credential = CredentialManager.create(activity).getCredential(activity, request).credential
        Log.d("GoogleSignInHelper", "Received credential type: ${credential.type}")

        val token = when (credential) {
            is GoogleIdTokenCredential -> credential.idToken
            is CustomCredential -> {
                runCatching {
                    GoogleIdTokenCredential.createFrom(credential.data).idToken
                }.getOrNull()
                    ?: credential.data.getString("id_token")
                    ?: credential.data.getString("com.google.android.libraries.identity.googleid.BUNDLE_KEY_ID_TOKEN")
                    ?: credential.data.keySet()?.firstNotNullOfOrNull { key ->
                        val value = credential.data.getString(key)
                        if (value != null && value.startsWith("eyJ") && value.count { it == '.' } >= 2) value else null
                    }
            }
            else -> null
        }

        if (!token.isNullOrBlank()) {
            Log.d("GoogleSignInHelper", "Successfully extracted Google ID token")
            token
        } else {
            error("Could not extract Google ID token from credential type: ${credential.type}")
        }
    }.onFailure {
        Log.e("GoogleSignInHelper", "getIdToken failed: ${it.message}", it)
    }
}
