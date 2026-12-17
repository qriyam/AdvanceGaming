package com.advancegaming.admin.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.advancegaming.admin.repository.AdminRepository
import com.advancegaming.admin.repository.CreatorApplicationData
import com.advancegaming.admin.repository.DashboardStats
import com.advancegaming.admin.repository.MatchData
import com.advancegaming.admin.repository.NotificationData
import com.advancegaming.admin.repository.UserData
import com.advancegaming.admin.repository.SupportTicketData
import com.advancegaming.admin.repository.WalletTransactionData
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class AdminViewModel : ViewModel() {

    private val repository = AdminRepository()
    private val auth = FirebaseAuth.getInstance()

    // ==================== AUTH STATES ====================

    sealed class LoginState {
        object Loading : LoginState()
        object Success : LoginState()
        data class ModeratorSuccess(val permissions: List<String>) : LoginState()
        object NotAdmin : LoginState()
        data class Error(val message: String) : LoginState()
    }

    private val _loginState = MutableLiveData<LoginState?>()
    val loginState: LiveData<LoginState?> = _loginState

    private val _authState = MutableLiveData<Boolean>()
    val authState: LiveData<Boolean> = _authState

    init {
        auth.addAuthStateListener { firebaseAuth ->
            _authState.postValue(firebaseAuth.currentUser != null)
        }
    }

    fun isLoggedIn(): Boolean = repository.isLoggedIn()

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _loginState.value = LoginState.Loading
            val result = repository.login(email, password)
            if (result.isFailure) {
                _loginState.value = LoginState.Error(
                    result.exceptionOrNull()?.message ?: "লগইন ব্যর্থ হয়েছে"
                )
                return@launch
            }

            // Check admin claim first
            val hasAdminClaim = repository.checkAdminClaim()
            if (hasAdminClaim) {
                _loginState.value = LoginState.Success
                return@launch
            }

            // Fallback: check adminEmails in Firestore
            val isAdminEmail = repository.checkAdminEmail(email)
            if (isAdminEmail) {
                _loginState.value = LoginState.Success
                return@launch
            }

            // Third check: is moderator in Firestore
            val modPermissions = repository.checkModeratorAccess(auth.currentUser?.uid ?: "")
            if (modPermissions != null) {
                _loginState.value = LoginState.ModeratorSuccess(modPermissions)
            } else {
                repository.logout()
                _loginState.value = LoginState.NotAdmin
            }
        }
    }

    fun logout() {
        repository.logout()
    }

    // ==================== DASHBOARD ====================

    private val _dashboardStats = MutableLiveData<DashboardStats>()
    val dashboardStats: LiveData<DashboardStats> = _dashboardStats

    private val _dashboardLoading = MutableLiveData<Boolean>()
    val dashboardLoading: LiveData<Boolean> = _dashboardLoading

    fun loadDashboardStats() {
        viewModelScope.launch {
            _dashboardLoading.value = true
            val result = repository.getDashboardStats()
            result.onSuccess { _dashboardStats.value = it }
            _dashboardLoading.value = false
        }
    }

    // ==================== USERS ====================

    private val _users = MutableLiveData<List<UserData>>()
    val users: LiveData<List<UserData>> = _users

    private val _usersLoading = MutableLiveData<Boolean>()
    val usersLoading: LiveData<Boolean> = _usersLoading

    private val _userActionResult = MutableLiveData<String?>()
    val userActionResult: LiveData<String?> = _userActionResult

    fun loadUsers() {
        viewModelScope.launch {
            _usersLoading.value = true
            val result = repository.getAllUsers()
            result.onSuccess { _users.value = it }
            result.onFailure { _userActionResult.value = "ইউজার লোড ব্যর্থ: ${it.message}" }
            _usersLoading.value = false
        }
    }

    fun banUser(uid: String, ban: Boolean) {
        viewModelScope.launch {
            val result = repository.banUser(uid, ban)
            if (result.isSuccess) {
                _userActionResult.value = if (ban) "ইউজার ব্যান করা হয়েছে" else "ইউজার আনব্যান করা হয়েছে"
                loadUsers()
            } else {
                _userActionResult.value = "ব্যর্থ: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun setModerator(uid: String, isMod: Boolean, permissions: List<String> = emptyList()) {
        viewModelScope.launch {
            val result = repository.setModerator(uid, isMod, permissions)
            if (result.isSuccess) {
                _userActionResult.value = if (isMod) "মডারেটর বানানো হয়েছে" else "মডারেটর সরানো হয়েছে"
                loadUsers()
            } else {
                _userActionResult.value = "ব্যর্থ: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun clearUserActionResult() {
        _userActionResult.value = null
    }

    // ==================== MATCHES ====================

    private val _matches = MutableLiveData<List<MatchData>>()
    val matches: LiveData<List<MatchData>> = _matches

    private val _matchesLoading = MutableLiveData<Boolean>()
    val matchesLoading: LiveData<Boolean> = _matchesLoading

    private val _matchActionResult = MutableLiveData<String?>()
    val matchActionResult: LiveData<String?> = _matchActionResult

    fun loadMatches() {
        viewModelScope.launch {
            _matchesLoading.value = true
            val result = repository.getAllMatches()
            result.onSuccess { _matches.value = it }
            result.onFailure { _matchActionResult.value = "ম্যাচ লোড ব্যর্থ: ${it.message}" }
            _matchesLoading.value = false
        }
    }

    fun createMatch(match: MatchData) {
        viewModelScope.launch {
            val result = repository.createMatch(match)
            if (result.isSuccess) {
                _matchActionResult.value = "ম্যাচ তৈরি হয়েছে"
                loadMatches()
            } else {
                _matchActionResult.value = "ব্যর্থ: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun updateMatch(matchId: String, updates: Map<String, Any>) {
        viewModelScope.launch {
            val result = repository.updateMatch(matchId, updates)
            if (result.isSuccess) {
                _matchActionResult.value = "ম্যাচ আপডেট হয়েছে"
                loadMatches()
            } else {
                _matchActionResult.value = "ব্যর্থ: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun deleteMatch(matchId: String) {
        viewModelScope.launch {
            val result = repository.deleteMatch(matchId)
            if (result.isSuccess) {
                _matchActionResult.value = "ম্যাচ ডিলেট হয়েছে"
                loadMatches()
            } else {
                _matchActionResult.value = "ব্যর্থ: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun cancelAndRefundMatch(match: MatchData) {
        viewModelScope.launch {
            val result = repository.cancelAndRefundMatch(match)
            if (result.isSuccess) {
                _matchActionResult.value = "ম্যাচ বাতিল ও রিফান্ড সম্পন্ন হয়েছে"
                loadMatches()
            } else {
                _matchActionResult.value = "ব্যর্থ: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun setMatchWinner(matchId: String, winnerId: String, winnerName: String) {
        viewModelScope.launch {
            val result = repository.setMatchWinner(matchId, winnerId, winnerName)
            if (result.isSuccess) {
                _matchActionResult.value = "বিজয়ী নির্ধারণ হয়েছে"
                loadMatches()
            } else {
                _matchActionResult.value = "ব্যর্থ: ${result.exceptionOrNull()?.message}"
            }
        }
    }

    fun clearMatchActionResult() {
        _matchActionResult.value = null
    }

    // ==================== NOTIFICATIONS ====================

    private val _notifications = MutableLiveData<List<NotificationData>>()
    val notifications: LiveData<List<NotificationData>> = _notifications

    private val _notifLoading = MutableLiveData<Boolean>()
    val notifLoading: LiveData<Boolean> = _notifLoading

    private val _notifResult = MutableLiveData<String?>()
    val notifResult: LiveData<String?> = _notifResult

    fun sendNotification(title: String, body: String, topic: String = "users") {
        viewModelScope.launch {
            _notifLoading.value = true
            val result = repository.sendNotification(title, body, topic)
            if (result.isSuccess) {
                _notifResult.value = "নোটিফিকেশন পাঠানো হয়েছে"
                loadNotifications()
            } else {
                _notifResult.value = "ব্যর্থ: ${result.exceptionOrNull()?.message}"
            }
            _notifLoading.value = false
        }
    }

    fun loadNotifications() {
        viewModelScope.launch {
            val result = repository.getNotificationHistory()
            result.onSuccess { _notifications.value = it }
        }
    }

    fun clearNotifResult() {
        _notifResult.value = null
    }

    // ==================== WALLET & TRANSACTIONS ====================

    private val _pendingTransactions = MutableLiveData<List<WalletTransactionData>>()
    val pendingTransactions: LiveData<List<WalletTransactionData>> = _pendingTransactions

    private val _txActionResult = MutableLiveData<String?>()
    val txActionResult: LiveData<String?> = _txActionResult

    fun loadPendingTransactions() {
        viewModelScope.launch {
            val res = repository.getPendingTransactions()
            res.onSuccess { _pendingTransactions.value = it }
        }
    }

    fun approveTransaction(tx: WalletTransactionData) {
        viewModelScope.launch {
            val res = repository.approveTransaction(tx)
            if (res.isSuccess) {
                _txActionResult.value = "লেনদেন অনুমোদন করা হয়েছে"
                loadPendingTransactions()
                loadDashboardStats()
            } else {
                _txActionResult.value = "ব্যর্থ: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    fun rejectTransaction(tx: WalletTransactionData, reason: String = "বাতিল করা হয়েছে") {
        viewModelScope.launch {
            val res = repository.rejectTransaction(tx, reason)
            if (res.isSuccess) {
                _txActionResult.value = "লেনদেন বাতিল করা হয়েছে"
                loadPendingTransactions()
                loadDashboardStats()
            } else {
                _txActionResult.value = "ব্যর্থ: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    fun clearTxActionResult() {
        _txActionResult.value = null
    }

    // ==================== CREATOR APPLICATIONS ====================

    private val _pendingCreatorApps = MutableLiveData<List<CreatorApplicationData>>()
    val pendingCreatorApps: LiveData<List<CreatorApplicationData>> = _pendingCreatorApps

    private val _creatorActionResult = MutableLiveData<String?>()
    val creatorActionResult: LiveData<String?> = _creatorActionResult

    fun loadPendingCreatorApplications() {
        viewModelScope.launch {
            val res = repository.getPendingCreatorApplications()
            res.onSuccess { _pendingCreatorApps.value = it }
        }
    }

    fun approveCreatorApplication(app: CreatorApplicationData) {
        viewModelScope.launch {
            val res = repository.approveCreatorApplication(app)
            if (res.isSuccess) {
                _creatorActionResult.value = "ক্রিয়েটর আবেদন অনুমোদিত হয়েছে (কোড: ${app.requestedCode})"
                loadPendingCreatorApplications()
            } else {
                _creatorActionResult.value = "ব্যর্থ: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    fun rejectCreatorApplication(appId: String) {
        viewModelScope.launch {
            val res = repository.rejectCreatorApplication(appId)
            if (res.isSuccess) {
                _creatorActionResult.value = "ক্রিয়েটর আবেদন বাতিল করা হয়েছে"
                loadPendingCreatorApplications()
            } else {
                _creatorActionResult.value = "ব্যর্থ: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    fun clearCreatorActionResult() {
        _creatorActionResult.value = null
    }

    // ==================== SUPPORT TICKETS ====================

    private val _supportTickets = MutableLiveData<List<SupportTicketData>>()
    val supportTickets: LiveData<List<SupportTicketData>> = _supportTickets

    private val _supportActionResult = MutableLiveData<String?>()
    val supportActionResult: LiveData<String?> = _supportActionResult

    private var supportListenerRegistration: com.google.firebase.firestore.ListenerRegistration? = null

    fun loadSupportTickets() {
        viewModelScope.launch {
            val res = repository.getOpenSupportTickets()
            res.onSuccess { _supportTickets.value = it }
        }
    }

    fun startListeningSupportTickets() {
        supportListenerRegistration?.remove()
        supportListenerRegistration = repository.listenToSupportTickets { list ->
            _supportTickets.postValue(list)
        }
    }

    fun stopListeningSupportTickets() {
        supportListenerRegistration?.remove()
        supportListenerRegistration = null
    }

    fun replyToSupportTicket(ticket: SupportTicketData, replyMessage: String) {
        viewModelScope.launch {
            val res = repository.replyToSupportTicket(ticket, replyMessage)
            if (res.isSuccess) {
                _supportActionResult.value = "ইউজারকে সফলভাবে উত্তর ও নোটিফিকেশন পাঠানো হয়েছে"
            } else {
                _supportActionResult.value = "রিপ্লাই ব্যর্থ: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    fun resolveSupportTicket(ticket: SupportTicketData) {
        viewModelScope.launch {
            val res = repository.resolveSupportTicket(ticket)
            if (res.isSuccess) {
                _supportActionResult.value = "সাপোর্ট সমস্যার সমাধান হয়েছে এবং ইউজারের কাছে নোটিফিকেশন পাঠানো হয়েছে"
            } else {
                _supportActionResult.value = "ব্যর্থ: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    fun clearSupportActionResult() {
        _supportActionResult.value = null
    }

    // ==================== MATCH PARTICIPANTS FOR WINNER ====================

    suspend fun getMatchParticipants(matchId: String): List<com.advancegaming.admin.repository.ParticipantItem> {
        val res = repository.getMatchParticipants(matchId)
        return res.getOrDefault(emptyList())
    }

    fun fetchMatchParticipants(matchId: String, onResult: (List<com.advancegaming.admin.repository.ParticipantItem>) -> Unit) {
        viewModelScope.launch {
            onResult(getMatchParticipants(matchId))
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopListeningSupportTickets()
    }
}
