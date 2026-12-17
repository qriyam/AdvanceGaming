package com.advancegaming.app.feature.tournaments

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import com.advancegaming.app.R
import com.advancegaming.app.core.designsystem.*
import com.advancegaming.app.core.utils.TimeFormat
import com.advancegaming.app.domain.model.EntryType
import com.advancegaming.app.domain.model.Tournament

@Composable
fun TournamentCard(t: Tournament, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AgCard(modifier = modifier, onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            IconTile(t.format.icon())
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    AgBadge(stringResource(t.format.labelRes()), AgColors.Accent)
                    AgBadge(stringResource(t.status.labelRes()), t.status.color())
                }
                Text(t.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                InfoLine(Icons.Filled.CalendarMonth, TimeFormat.dateTime(t.startTime, t.region))
                InfoLine(Icons.Filled.Public, stringResource(t.region.labelRes()))
            }
        }
        Spacer(Modifier.height(Spacing.md))
        SlotProgress(t.registeredParticipants, t.maxParticipants)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.slots_format, t.registeredParticipants, t.maxParticipants),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (t.isSample) SampleDataTag()
                Text(
                    stringResource(if (t.entryType == EntryType.Free) R.string.entry_free else R.string.entry_paid),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (t.entryType == EntryType.Free) AgColors.Success else AgColors.Warning,
                )
            }
        }
    }
}
