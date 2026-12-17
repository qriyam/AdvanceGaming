package com.advancegaming.app.feature.splash

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.advancegaming.app.BuildConfig
import com.advancegaming.app.R
import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.data.prefs.UserPrefsRepository
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

enum class SessionState { Checking, Onboarding, LoggedIn, LoggedOut }
enum class GateState { Checking, Passed, Maintenance, ForceUpdate }

@HiltViewModel
class SplashViewModel @Inject constructor(
    auth: AuthRepository,
    prefs: UserPrefsRepository,
) : ViewModel() {

    private val firestore get() = FirebaseFirestore.getInstance()

    private val _gateState = MutableStateFlow(GateState.Checking)
    val gateState: StateFlow<GateState> = _gateState.asStateFlow()

    var updateUrl by mutableStateOf("https://advancegaming.app")
        private set

    init {
        checkAppGate()
    }

    fun checkAppGate() {
        viewModelScope.launch {
            _gateState.value = GateState.Checking
            try {
                val doc = firestore.collection("adminSettings").document("appConfig").get().await()
                if (doc.exists()) {
                    val maintenance = doc.getBoolean("maintenanceMode") ?: false
                    if (maintenance) {
                        _gateState.value = GateState.Maintenance
                        return@launch
                    }

                    val forceUpdate = doc.getBoolean("forceUpdate") ?: false
                    val minVersion = doc.getString("minVersion") ?: "1.0.0"
                    val customUpdateUrl = doc.getString("updateUrl") ?: "https://advancegaming.app"
                    updateUrl = customUpdateUrl

                    if (forceUpdate && isVersionOlder(BuildConfig.VERSION_NAME, minVersion)) {
                        _gateState.value = GateState.ForceUpdate
                        return@launch
                    }
                }
                _gateState.value = GateState.Passed
            } catch (e: Exception) {
                // Network fail or config missing -> allow normal entry
                _gateState.value = GateState.Passed
            }
        }
    }

    private fun isVersionOlder(current: String, min: String): Boolean {
        return try {
            val curParts = current.split(".").map { it.toIntOrNull() ?: 0 }
            val minParts = min.split(".").map { it.toIntOrNull() ?: 0 }
            val length = maxOf(curParts.size, minParts.size)
            for (i in 0 until length) {
                val c = curParts.getOrElse(i) { 0 }
                val m = minParts.getOrElse(i) { 0 }
                if (c < m) return true
                if (c > m) return false
            }
            false
        } catch (e: Exception) {
            false
        }
    }

    val session = combine(
        auth.authState.catch { emit(null) },
        prefs.onboardingDone.catch { emit(false) },
    ) { user, onboarded ->
        when {
            user != null -> SessionState.LoggedIn
            !onboarded -> SessionState.Onboarding
            else -> SessionState.LoggedOut
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Checking)
}

@Composable
fun SplashScreen(
    onLoggedIn: () -> Unit,
    onLoggedOut: () -> Unit,
    onOnboarding: () -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val gateState by viewModel.gateState.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(gateState, session) {
        if (gateState == GateState.Passed) {
            when (session) {
                SessionState.LoggedIn -> onLoggedIn()
                SessionState.LoggedOut -> onLoggedOut()
                SessionState.Onboarding -> onOnboarding()
                SessionState.Checking -> Unit
            }
        }
    }

    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(700), label = "splash")

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A)),
        contentAlignment = Alignment.Center
    ) {
        when (gateState) {
            GateState.Checking, GateState.Passed -> {
                Column(Modifier.alpha(alpha), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(R.drawable.logo_advance_mark),
                        contentDescription = stringResource(R.string.logo_cd),
                        modifier = Modifier.size(144.dp),
                    )
                    Spacer(Modifier.height(20.dp))
                    Text(stringResource(R.string.app_name), color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.tagline), color = Color(0xFF94A3B8), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(32.dp))
                    CircularProgressIndicator(color = Color(0xFF2563EB), strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                }
            }

            GateState.Maintenance -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(72.dp))
                    Text("সার্ভার রক্ষণাবেক্ষণ চলছে", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "আমরা অ্যাপটিকে আরও উন্নত করতে কিছু জরুরি সার্ভার কাজ করছি। সাময়িক অসুবিধার জন্য আন্তরিকভাবে দুঃখিত। অনুগ্রহ করে কিছুক্ষণ পর আবার চেষ্টা করুন।",
                        color = Color(0xFF94A3B8),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.checkAppGate() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("পুনরায় চেষ্টা করুন (Retry)", fontWeight = FontWeight.Bold)
                    }
                }
            }

            GateState.ForceUpdate -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(72.dp))
                    Text("নতুন আপডেট প্রয়োজন", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "আপনার অ্যাপের বর্তমান ভার্সনটি পুরনো হয়ে গেছে। টুর্নামেন্টে অংশ নিতে ও নতুন ফিচার উপভোগ করতে এখনই লেটেস্ট ভার্সন ডাউনলোড করুন।",
                        color = Color(0xFF94A3B8),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(viewModel.updateUrl))
                            runCatching { context.startActivity(intent) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("অ্যাপ আপডেট করুন (Update)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
