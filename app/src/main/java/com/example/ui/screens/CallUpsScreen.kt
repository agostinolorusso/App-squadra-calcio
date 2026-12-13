package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CallUpStatus
import com.example.data.model.Club
import com.example.data.model.ClubEvent
import com.example.data.model.PermissionKeys
import com.example.data.model.Player
import com.example.data.model.PlayerPosition
import com.example.ui.components.ClubImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateTime
import com.example.ui.theme.PitchDanger
import com.example.ui.theme.PitchSuccess
import com.example.ui.theme.PitchWarning
import com.example.ui.viewmodel.ClubBundle

@Composable
fun CallUpsScreen(
    bundle: ClubBundle,
    preselectedEventId: String?,
    isBusy: Boolean,
    onSaveCallUps: (ClubEvent, List<String>, Map<String, String>, Map<String, String>) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val canManage = bundle.currentMember?.hasPermission(PermissionKeys.MANAGE_CALLUPS) == true
    val matches = remember(bundle.events) {
        bundle.events.filter { it.isMatchLike }.sortedBy { it.dateTimeMillis }
    }

    var selectedEventId by remember(preselectedEventId, matches) {
        mutableStateOf(
            preselectedEventId?.takeIf { id -> matches.any { it.id == id } }
                ?: matches.firstOrNull { !it.completed }?.id
                ?: matches.firstOrNull()?.id
        )
    }
    val activeEvent = matches.firstOrNull { it.id == selectedEventId }

    val selectedIds = remember(activeEvent?.id) { mutableStateMapOf<String, Boolean>() }
    val statusMap = remember(activeEvent?.id) { mutableStateMapOf<String, CallUpStatus>() }
    val noteMap = remember(activeEvent?.id) { mutableStateMapOf<String, String>() }
    var noteEditingPlayer by remember { mutableStateOf<Player?>(null) }

    LaunchedEffect(activeEvent?.id, activeEvent?.updatedAt) {
        selectedIds.clear()
        statusMap.clear()
        noteMap.clear()
        activeEvent?.let { evt ->
            evt.calledUpIds.forEach { pid ->
                selectedIds[pid] = true
                statusMap[pid] = CallUpStatus.fromRaw(evt.callUpResponses[pid])
                noteMap[pid] = evt.callUpNotes[pid].orEmpty()
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Convocazioni",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!canManage) {
                Spacer(Modifier.height(8.dp))
                ReadOnlyNoticeBanner()
            }
        }

        if (matches.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Checklist,
                    title = "Nessuna partita disponibile",
                    subtitle = "Crea prima una partita o un torneo nel Calendario per gestire le convocazioni."
                )
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(matches, key = { it.id }) { m ->
                        val label = m.opponent.ifBlank { m.title }
                        FilterChip(
                            selected = m.id == activeEvent?.id,
                            onClick = { selectedEventId = m.id },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (activeEvent != null) {
                val calledCount = bundle.players.count { selectedIds[it.id] == true }
                val confirmedCount = bundle.players.count {
                    selectedIds[it.id] == true && statusMap[it.id] == CallUpStatus.CONFIRMED
                }
                val unavailableCount = bundle.players.count {
                    selectedIds[it.id] == true && statusMap[it.id] == CallUpStatus.UNAVAILABLE
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (activeEvent.opponent.isNotBlank()) "vs ${activeEvent.opponent}" else activeEvent.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = listOfNotNull(
                                formatDateTime(activeEvent.dateTimeMillis),
                                activeEvent.venue.takeIf { it.isNotBlank() }
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill("$calledCount Convocati", MaterialTheme.colorScheme.primary)
                            StatusPill("$confirmedCount Confermati", PitchSuccess)
                            if (unavailableCount > 0) {
                                StatusPill("$unavailableCount Indisponibili", PitchDanger)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (canManage) {
                                Button(
                                    onClick = {
                                        val ids = bundle.players.filter { selectedIds[it.id] == true }.map { it.id }
                                        val res = ids.associateWith { (statusMap[it] ?: CallUpStatus.PENDING).name }
                                        val nts = ids.associateWith { noteMap[it].orEmpty() }.filterValues { it.isNotBlank() }
                                        onSaveCallUps(activeEvent, ids, res, nts)
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).testTag("save_callups_button")
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Salva")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val text = formatCallUpShareText(
                                        club = bundle.club,
                                        event = activeEvent,
                                        players = bundle.players,
                                        selectedIds = selectedIds,
                                        statusMap = statusMap
                                    )
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Convocazioni ${bundle.club?.name.orEmpty()}")
                                        putExtra(Intent.EXTRA_TEXT, text)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Condividi Convocazioni"))
                                },
                                modifier = Modifier.weight(1f).testTag("share_callups_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Condividi")
                            }
                            OutlinedButton(
                                onClick = {
                                    val text = formatCallUpShareText(
                                        club = bundle.club,
                                        event = activeEvent,
                                        players = bundle.players,
                                        selectedIds = selectedIds,
                                        statusMap = statusMap
                                    )
                                    clipboard.setText(AnnotatedString(text))
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copia", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (bundle.players.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Checklist,
                            title = "Rosa vuota",
                            subtitle = "Aggiungi giocatori nella sezione Rosa per poterli convocare."
                        )
                    }
                } else {
                    items(bundle.players, key = { it.id }) { player ->
                        val isCalled = selectedIds[player.id] == true
                        val status = statusMap[player.id] ?: CallUpStatus.PENDING
                        val note = noteMap[player.id].orEmpty()

                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (isCalled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Checkbox(
                                    checked = isCalled,
                                    enabled = canManage,
                                    onCheckedChange = { checked ->
                                        selectedIds[player.id] = checked
                                        if (checked && statusMap[player.id] == null) {
                                            statusMap[player.id] = CallUpStatus.PENDING
                                        }
                                    }
                                )
                                ClubImage(
                                    imageUrl = player.photoUrl,
                                    contentDescription = player.fullName,
                                    fallbackText = "${player.firstName.take(1)}${player.lastName.take(1)}",
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "#${player.jerseyNumber} ${player.fullName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = player.positionEnum.labelIt + if (note.isNotBlank()) " · $note" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isCalled && canManage) {
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CallUpStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = status == st,
                                            onClick = {
                                                statusMap[player.id] = st
                                                if (st == CallUpStatus.UNAVAILABLE) {
                                                    noteEditingPlayer = player
                                                }
                                            },
                                            label = { Text(st.labelIt, style = MaterialTheme.typography.labelMedium) }
                                        )
                                    }
                                }
                            } else if (isCalled) {
                                Spacer(Modifier.height(6.dp))
                                val pillColor = when (status) {
                                    CallUpStatus.CONFIRMED -> PitchSuccess
                                    CallUpStatus.UNAVAILABLE -> PitchDanger
                                    CallUpStatus.PENDING -> PitchWarning
                                }
                                StatusPill(status.labelIt, pillColor)
                            }
                        }
                    }
                }
            }
        }
    }

    noteEditingPlayer?.let { p ->
        var noteText by remember { mutableStateOf(noteMap[p.id].orEmpty()) }
        AlertDialog(
            onDismissRequest = { noteEditingPlayer = null },
            title = { Text("Motivo indisponibilità") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Nota per ${p.fullName}") },
                    placeholder = { Text("es. Infortunio, lavoro, squalifica") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    noteMap[p.id] = noteText.trim()
                    noteEditingPlayer = null
                }) { Text("Conferma") }
            },
            dismissButton = {
                TextButton(onClick = { noteEditingPlayer = null }) { Text("Salva vuoto") }
            }
        )
    }
}

private fun formatCallUpShareText(
    club: Club?,
    event: ClubEvent,
    players: List<Player>,
    selectedIds: Map<String, Boolean>,
    statusMap: Map<String, CallUpStatus>
): String {
    val called = players.filter { selectedIds[it.id] == true }
    val sb = StringBuilder()
    sb.appendLine("⚽ ${club?.name ?: "Football Club"} - CONVOCAZIONI")
    sb.appendLine("🆚 ${event.opponent.ifBlank { event.title }}")
    sb.appendLine("📅 ${formatDateTime(event.dateTimeMillis)}")
    if (event.venue.isNotBlank()) sb.appendLine("📍 ${event.venue}")
    sb.appendLine()
    PlayerPosition.entries.forEach { pos ->
        val inPos = called.filter { it.positionEnum == pos }
        if (inPos.isNotEmpty()) {
            sb.appendLine("${pos.labelIt.uppercase()}:")
            inPos.forEach { p ->
                val st = statusMap[p.id] ?: CallUpStatus.PENDING
                val mark = when (st) {
                    CallUpStatus.CONFIRMED -> "✅"
                    CallUpStatus.UNAVAILABLE -> "❌"
                    CallUpStatus.PENDING -> "⏳"
                }
                sb.appendLine("  $mark #${p.jerseyNumber} ${p.fullName}")
            }
            sb.appendLine()
        }
    }
    return sb.toString().trim()
}
