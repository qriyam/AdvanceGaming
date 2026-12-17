package com.advancegaming.app.feature.auth

import android.content.Context
import android.util.Log
import android.util.Patterns
import androidx.annotation.StringRes
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.R
import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.data.auth.FirebaseNotConfiguredException
import com.advancegaming.app.data.auth.GoogleSignInHelper
import com.advancegaming.app.data.prefs.UserPrefsRepository
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import dagger.hilt.android.lifecycle.HiltViewModel
import com.advancegaming.app.data.auth.PasswordResetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class Country(val code: String, @StringRes val label: Int) {
    Bangladesh("BD", R.string.country_bd),
    Malaysia("MY", R.string.country_my),
}

data class AuthUiState(
    val isLoading: Boolean = false,
    @StringRes val error: Int? = null,
    val errorMessage: String? = null,
    @StringRes val message: Int? = null,
    val success: Boolean = false,
)

object AuthValidator {
    @StringRes fun email(v: String): Int? =
        if (Patterns.EMAIL_ADDRESS.matcher(v.trim()).matches()) null else R.string.err_email
    @StringRes fun password(v: String): Int? = if (v.length >= 8) null else R.string.err_password_short
    @StringRes fun name(v: String): Int? = if (v.trim().length >= 2) null else R.string.err_name
    @StringRes fun joiningCode(v: String): Int? = if (v.trim().length >= 3) null else R.string.err_joining_code
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repo: AuthRepository,
    private val google: GoogleSignInHelper,
    private val prefs: UserPrefsRepository,
    val passwordResetRepo: PasswordResetRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(email: String, password: String) {
        val err = AuthValidator.email(email) ?: (if (password.isEmpty()) R.string.err_password_empty else null)
        if (err != null) return fail(err)
        run { repo.signIn(email.trim(), password) }
    }

    fun signUp(
        name: String,
        email: String,
        password: String,
        confirm: String,
        country: Country?,
        joiningCode: String,
        termsAccepted: Boolean
    ) {
        val cleanCode = joiningCode.trim().uppercase()
        val err = AuthValidator.name(name)
            ?: AuthValidator.email(email)
            ?: AuthValidator.password(password)
            ?: (if (password != confirm) R.string.err_mismatch else null)
            ?: (if (country == null) R.string.err_country else null)
            ?: AuthValidator.joiningCode(cleanCode)
            ?: (if (!termsAccepted) R.string.err_terms else null)
        if (err != null) return fail(err)
        run {
            repo.signUp(name.trim(), email.trim(), password, cleanCode).also {
                if (it.isSuccess && country != null) prefs.setPendingCountry(country.code)
            }
        }
    }

    fun googleSignIn(context: Context) {
        if (!google.isConfigured) return fail(R.string.err_google_not_configured)
        run {
            val tokenRes = google.getIdToken(context)
            if (tokenRes.isFailure) {
                Result.failure(tokenRes.exceptionOrNull() ?: Exception("Google Sign-In failed"))
            } else {
                val idToken = tokenRes.getOrThrow()
                repo.signInWithGoogle(idToken)
            }
        }
    }

    fun resetPassword(email: String) {
        AuthValidator.email(email)?.let { return fail(it) }
        if (_state.value.isLoading) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, message = null) }
            repo.sendPasswordReset(email.trim())
            // নিরাপত্তা: ইমেইল আছে কি না তা প্রকাশ না করে সবসময় একই বার্তা
            _state.update { it.copy(isLoading = false, message = R.string.msg_reset_sent) }
        }
    }

    private fun fail(@StringRes msg: Int) = _state.update { it.copy(error = msg, message = null) }

    private fun run(block: suspend () -> Result<Unit>) {
        if (_state.value.isLoading) return   // duplicate tap আটকায়
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, errorMessage = null, message = null, success = false) }
            val result = block()
            _state.update {
                result.fold(
                    onSuccess = { _ -> it.copy(isLoading = false, success = true) },
                    onFailure = { e ->
                        Log.e("AuthViewModel", "Authentication error: ${e.message}", e)
                        it.copy(
                            isLoading = false,
                            error = friendly(e),
                            errorMessage = if (e !is GetCredentialCancellationException) (e.localizedMessage ?: e.message) else null,
                        )
                    },
                )
            }
        }
    }

    // Technical message/stack trace ব্যবহারকারীকে দেখানো হয় না। null = নীরব (ব্যবহারকারী নিজে cancel করেছেন)
    @StringRes private fun friendly(e: Throwable): Int? = when (e) {
        is GetCredentialCancellationException -> null
        is FirebaseNotConfiguredException -> R.string.err_firebase_not_configured
        is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException -> R.string.err_credentials
        is FirebaseAuthUserCollisionException -> R.string.err_exists
        is FirebaseAuthException -> R.string.err_auth
        else -> R.string.err_generic
    }
}
