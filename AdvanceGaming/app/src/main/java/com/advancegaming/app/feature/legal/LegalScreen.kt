package com.advancegaming.app.feature.legal

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.advancegaming.app.R
import com.advancegaming.app.core.designsystem.*
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

private data class Section(@StringRes val head: Int, @StringRes val body: Int)

@StringRes
fun legalTitle(doc: String?): Int = when (doc) {
    "terms" -> R.string.terms_of_service
    "rules" -> R.string.tournament_rules
    else -> R.string.privacy_policy
}

private fun sections(doc: String?): List<Section> = when (doc) {
    "terms" -> listOf(
        Section(R.string.legal_terms_h1, R.string.legal_terms_b1), Section(R.string.legal_terms_h2, R.string.legal_terms_b2),
        Section(R.string.legal_terms_h3, R.string.legal_terms_b3), Section(R.string.legal_terms_h4, R.string.legal_terms_b4),
    )
    "rules" -> listOf(
        Section(R.string.legal_rules_h1, R.string.legal_rules_b1), Section(R.string.legal_rules_h2, R.string.legal_rules_b2),
        Section(R.string.legal_rules_h3, R.string.legal_rules_b3), Section(R.string.legal_rules_h4, R.string.legal_rules_b4),
    )
    else -> listOf(
        Section(R.string.legal_privacy_h1, R.string.legal_privacy_b1), Section(R.string.legal_privacy_h2, R.string.legal_privacy_b2),
        Section(R.string.legal_privacy_h3, R.string.legal_privacy_b3), Section(R.string.legal_privacy_h4, R.string.legal_privacy_b4),
    )
}

@Composable
fun LegalScreen(doc: String?) {
    var customText by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(doc) {
        isLoading = true
        runCatching {
            val snap = FirebaseFirestore.getInstance().collection("adminSettings").document("appConfig").get().await()
            val text = when (doc) {
                "terms" -> snap.getString("termsContent")?.ifBlank { snap.getString("termsText") }
                "rules" -> snap.getString("rulesContent")?.ifBlank { snap.getString("rulesText") }
                else -> snap.getString("privacyContent")?.ifBlank { snap.getString("privacyPolicyText") }
            }
            if (!text.isNullOrBlank()) {
                customText = text
            }
        }
        isLoading = false
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        AgCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                AgBadge(stringResource(R.string.legal_draft_tag), AgColors.Warning)
                Text(
                    stringResource(R.string.legal_draft),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Text(stringResource(legalTitle(doc)), style = MaterialTheme.typography.headlineMedium)

        if (!customText.isNullOrBlank()) {
            AgCard {
                Text(
                    text = customText!!,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        } else {
            sections(doc).forEach { s ->
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(stringResource(s.head), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(s.body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
