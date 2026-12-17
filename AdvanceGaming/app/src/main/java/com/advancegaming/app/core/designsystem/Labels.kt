package com.advancegaming.app.core.designsystem

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import com.advancegaming.app.R
import com.advancegaming.app.domain.model.Region
import com.advancegaming.app.domain.model.TournamentFormat
import com.advancegaming.app.domain.model.TournamentStatus

@StringRes fun TournamentFormat.labelRes(): Int = when (this) {
    TournamentFormat.Solo -> R.string.format_solo
    TournamentFormat.Duo -> R.string.format_duo
    TournamentFormat.Squad -> R.string.format_squad
}

@StringRes fun TournamentStatus.labelRes(): Int = when (this) {
    TournamentStatus.Published -> R.string.status_published
    TournamentStatus.RegistrationOpen -> R.string.status_open
    TournamentStatus.Full -> R.string.status_full
    TournamentStatus.RegistrationClosed -> R.string.status_closed
    TournamentStatus.Live -> R.string.status_live
    TournamentStatus.Completed -> R.string.status_completed
    TournamentStatus.Cancelled -> R.string.status_cancelled
}

fun TournamentStatus.color(): Color = when (this) {
    TournamentStatus.RegistrationOpen -> AgColors.Success
    TournamentStatus.Full -> AgColors.Warning
    TournamentStatus.Live, TournamentStatus.Published -> AgColors.Accent
    TournamentStatus.RegistrationClosed, TournamentStatus.Cancelled -> AgColors.Error
    TournamentStatus.Completed -> AgColors.TextSecondary
}

@StringRes fun Region.labelRes(): Int = if (this == Region.BD) R.string.country_bd else R.string.country_my

@StringRes fun com.advancegaming.app.domain.model.MatchStatus.labelRes(): Int = when (this) {
    com.advancegaming.app.domain.model.MatchStatus.Scheduled -> R.string.match_status_scheduled
    com.advancegaming.app.domain.model.MatchStatus.Live -> R.string.match_status_live
    com.advancegaming.app.domain.model.MatchStatus.Completed -> R.string.match_status_completed
}

fun com.advancegaming.app.domain.model.MatchStatus.color(): Color = when (this) {
    com.advancegaming.app.domain.model.MatchStatus.Scheduled -> AgColors.Accent
    com.advancegaming.app.domain.model.MatchStatus.Live -> AgColors.Success
    com.advancegaming.app.domain.model.MatchStatus.Completed -> AgColors.TextSecondary
}

@StringRes fun com.advancegaming.app.domain.model.PrizeStatus.labelRes(): Int = when (this) {
    com.advancegaming.app.domain.model.PrizeStatus.Awarded -> R.string.prize_status_awarded
    com.advancegaming.app.domain.model.PrizeStatus.RequestPending -> R.string.prize_status_pending
    com.advancegaming.app.domain.model.PrizeStatus.Paid -> R.string.prize_status_paid
}

fun com.advancegaming.app.domain.model.PrizeStatus.color(): Color = when (this) {
    com.advancegaming.app.domain.model.PrizeStatus.Awarded -> AgColors.Accent
    com.advancegaming.app.domain.model.PrizeStatus.RequestPending -> AgColors.Warning
    com.advancegaming.app.domain.model.PrizeStatus.Paid -> AgColors.Success
}

@StringRes fun com.advancegaming.app.domain.model.PayoutStatus.labelRes(): Int = when (this) {
    com.advancegaming.app.domain.model.PayoutStatus.Pending -> R.string.payout_status_pending
    com.advancegaming.app.domain.model.PayoutStatus.UnderReview -> R.string.payout_status_review
    com.advancegaming.app.domain.model.PayoutStatus.Approved -> R.string.payout_status_approved
    com.advancegaming.app.domain.model.PayoutStatus.Processing -> R.string.payout_status_processing
    com.advancegaming.app.domain.model.PayoutStatus.Paid -> R.string.payout_status_paid
    com.advancegaming.app.domain.model.PayoutStatus.Rejected -> R.string.payout_status_rejected
}

fun com.advancegaming.app.domain.model.PayoutStatus.color(): Color = when (this) {
    com.advancegaming.app.domain.model.PayoutStatus.Pending, com.advancegaming.app.domain.model.PayoutStatus.UnderReview -> AgColors.Warning
    com.advancegaming.app.domain.model.PayoutStatus.Approved, com.advancegaming.app.domain.model.PayoutStatus.Processing -> AgColors.Accent
    com.advancegaming.app.domain.model.PayoutStatus.Paid -> AgColors.Success
    com.advancegaming.app.domain.model.PayoutStatus.Rejected -> AgColors.Error
}

fun TournamentFormat.icon(): ImageVector = when (this) {
    TournamentFormat.Solo -> Icons.Filled.Person
    TournamentFormat.Duo -> Icons.Filled.People
    TournamentFormat.Squad -> Icons.Filled.Groups
}
