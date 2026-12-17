package com.advancegaming.app.data.session

import com.advancegaming.app.data.auth.AuthRepository
import com.advancegaming.app.data.sample.SampleNotificationRepository
import com.advancegaming.app.data.sample.SamplePayoutRepository
import com.advancegaming.app.data.sample.SampleProfileRepository
import com.advancegaming.app.data.sample.SampleTeamRepository
import com.advancegaming.app.data.tournaments.SampleRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionManager @Inject constructor(
    private val auth: AuthRepository,
    private val sampleRepo: SampleRepository,
    private val teamRepo: SampleTeamRepository,
    private val profileRepo: SampleProfileRepository,
    private val notificationRepo: SampleNotificationRepository,
    private val payoutRepo: SamplePayoutRepository,
) {
    suspend fun logout() {
        auth.signOut()
        clearLocalState()
    }

    suspend fun onAccountDeleted() {
        clearLocalState()
    }

    fun clearLocalState() {
        sampleRepo.reset()
        teamRepo.reset()
        profileRepo.reset()
        notificationRepo.reset()
        payoutRepo.reset()
    }
}
