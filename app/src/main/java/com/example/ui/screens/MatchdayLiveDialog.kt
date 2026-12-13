package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.ClubSound
import com.example.data.model.ClubEvent
import com.example.data.model.MatchLiveEvent
import com.example.data.model.MatchScorer
import com.example.data.model.Player
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalClubSound
import com.example.ui.components.LocalHapticsEnabled
import com.example.ui.components.PulsingLiveDot
import com.example.ui.components.StatusPill
import com.example.ui.theme.PitchDanger
import com.example.ui.theme.PitchInfo
import com.example.ui.theme.PitchSuccess
import com.example.ui.theme.PitchWarning
import kotlinx.coroutines.delay
import java.util.Locale

private val LIVE_EVENT_TYPES = listOf(
    "GOAL" to "Gol Club",
    "OPP_GOAL" to "Gol Avversario",
    "ASSIST" to "Assist",
    "YELLOW" to "Ammonizione",
    "RED" to "Espulsione",
    "SUB" to "Sostituzione"
)

@Composable
fun MatchdayLiveDialog(
    event: ClubEvent,
    clubName: String,
    players: List<Player>,
    canManage: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (ClubEvent) -> Unit
) {
    val soundEngine = LocalClubSound.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current

    var subTab by remember { mutableIntStateOf(0) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(false) }
    var periodLabel by remember { mutableStateOf(if (event.completed) "Finale" else "1° Tempo") }

    var homeGoals by remember { mutableIntStateOf(event.homeGoals) }
    var awayGoals by remember { mutableIntStateOf(event.awayGoals) }
    var completed by remember { mutableStateOf(event.completed) }
    val liveEvents = remember { mutableStateListOf<MatchLiveEvent>().apply { addAll(event.liveEvents) } }
    val scorers = remember { mutableStateListOf<MatchScorer>().apply { addAll(event.scorers) } }
    val ratings = remember { mutableStateMapOf<String, Int>().apply { putAll(event.matchRatings) } }
    var mvpId by remember { mutableStateOf(event.manOfTheMatchId) }

    var showEventPicker by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    val currentMinute = ((elapsedSeconds / 60) + 1).coerceIn(1, 130)
    val clockText = String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isRunning) PulsingLiveDot(color = PitchDanger)
                    Text(
                        text = "Matchday Live",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        soundEngine.play(ClubSound.WHISTLE)
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                ) {
                    Icon(Icons.Rounded.Sports, contentDescription = "Fischio arbitro", tint = MaterialTheme.colorScheme.primary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Scoreboard Banner
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(periodLabel, if (isRunning) PitchDanger else MaterialTheme.colorScheme.primary)
                        Text(
                            text = clockText,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (event.homeMatch) clubName else event.opponent.ifBlank { "Avversario" },
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$homeGoals",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text("-", style = MaterialTheme.typography.headlineLarge)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (event.homeMatch) event.opponent.ifBlank { "Avversario" } else clubName,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$awayGoals",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    if (canManage) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    isRunning = !isRunning
                                    if (isRunning) {
                                        soundEngine.play(ClubSound.WHISTLE)
                                    } else {
                                        soundEngine.play(ClubSound.TAP)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isRunning) "Pausa" else "Avvia Crono")
                            }
                            Button(
                                onClick = { showEventPicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("matchday_add_live_event_button")
                            ) {
                                Text("+ Azione $currentMinute'")
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val periods = listOf("1° Tempo", "Intervallo", "2° Tempo", "Finale")
                            items(periods) { p ->
                                FilterChip(
                                    selected = periodLabel == p,
                                    onClick = {
                                        periodLabel = p
                                        if (p == "2° Tempo" && elapsedSeconds < 45 * 60) {
                                            elapsedSeconds = 45 * 60
                                        }
                                        if (p == "Finale") {
                                            isRunning = false
                                            completed = true
                                            soundEngine.play(ClubSound.WHISTLE)
                                        }
                                    },
                                    label = { Text(p) }
                                )
                            }
                        }
                    }
                }

                TabRow(
                    selectedTabIndex = subTab,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Tab(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        text = { Text("Cronaca (${liveEvents.size})") }
                    )
                    Tab(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        text = { Text("Pagelle & MVP") }
                    )
                }

                if (subTab == 0) {
                    if (liveEvents.isEmpty()) {
                        Text(
                            text = "Nessuna azione live registrata. Premi '+ Azione' per segnare gol, assist, cartellini o cambi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        liveEvents.sortedByDescending { it.minute }.forEach { le ->
                            val idx = liveEvents.indexOf(le)
                            val pillColor = when (le.type) {
                                "GOAL" -> PitchSuccess
                                "OPP_GOAL" -> PitchDanger
                                "ASSIST" -> PitchInfo
                                "YELLOW" -> PitchWarning
                                "RED" -> PitchDanger
                                else -> MaterialTheme.colorScheme.primary
                            }
                            val typeLabel = LIVE_EVENT_TYPES.firstOrNull { it.first == le.type }?.second ?: le.type
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "${le.minute}'",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        StatusPill(typeLabel, pillColor)
                                        Text(
                                            text = le.playerName.ifBlank { le.note },
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (canManage && idx >= 0) {
                                        IconButton(
                                            onClick = { liveEvents.removeAt(idx) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Rimuovi", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (players.isEmpty()) {
                        Text(
                            text = "Aggiungi giocatori in Rosa per compilare le pagelle.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        players.forEach { p ->
                            val currentRating = ratings[p.id] ?: 6
                            val isMvp = mvpId == p.id
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (isMvp) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = if (isMvp) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (canManage) {
                                            IconButton(
                                                onClick = {
                                                    soundEngine.play(ClubSound.SUCCESS)
                                                    mvpId = if (isMvp) "" else p.id
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isMvp) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                                    contentDescription = "MVP",
                                                    tint = if (isMvp) PitchWarning else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = "#${p.jerseyNumber} ${p.fullName}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isMvp) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isMvp) {
                                                Text("Migliore in Campo (MVP)", style = MaterialTheme.typography.labelSmall, color = PitchWarning)
                                            }
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (canManage) {
                                            TextButton(
                                                onClick = { ratings[p.id] = (currentRating - 1).coerceIn(1, 10) },
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                                                modifier = Modifier.size(32.dp)
                                            ) { Text("-") }
                                        }
                                        Text(
                                            text = "$currentRating",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (currentRating >= 7) PitchSuccess else if (currentRating <= 5) PitchDanger else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (canManage) {
                                            TextButton(
                                                onClick = { ratings[p.id] = (currentRating + 1).coerceIn(1, 10) },
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                                                modifier = Modifier.size(32.dp)
                                            ) { Text("+") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (canManage) {
                Button(
                    onClick = {
                        soundEngine.play(ClubSound.SUCCESS)
                        onSave(
                            event.copy(
                                completed = completed,
                                homeGoals = homeGoals,
                                awayGoals = awayGoals,
                                scorers = scorers.toList(),
                                liveEvents = liveEvents.toList(),
                                matchRatings = ratings.toMap(),
                                manOfTheMatchId = mvpId
                            )
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("save_matchday_live_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Salva Gara")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Chiudi") }
            }
        },
        dismissButton = {
            if (canManage) TextButton(onClick = onDismiss) { Text("Chiudi") }
        }
    )

    if (showEventPicker) {
        var selectedType by remember { mutableStateOf("GOAL") }
        var selectedPlayer by remember { mutableStateOf(players.firstOrNull()) }
        var minuteText by remember { mutableStateOf(currentMinute.toString()) }

        AlertDialog(
            onDismissRequest = { showEventPicker = false },
            title = { Text("Registra Azione Live") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LIVE_EVENT_TYPES) { (code, label) ->
                            FilterChip(
                                selected = selectedType == code,
                                onClick = { selectedType = code },
                                label = { Text(label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Minuto:", style = MaterialTheme.typography.labelLarge)
                        FilterChip(
                            selected = false,
                            onClick = {
                                val m = (minuteText.toIntOrNull() ?: 1) - 1
                                minuteText = m.coerceIn(1, 130).toString()
                            },
                            label = { Text("-1'") }
                        )
                        Text("${minuteText}'", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FilterChip(
                            selected = false,
                            onClick = {
                                val m = (minuteText.toIntOrNull() ?: 1) + 1
                                minuteText = m.coerceIn(1, 130).toString()
                            },
                            label = { Text("+1'") }
                        )
                    }
                    if (selectedType != "OPP_GOAL" && players.isNotEmpty()) {
                        LazyColumn(modifier = Modifier.height(170.dp)) {
                            items(players) { p ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedPlayer = p }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (selectedPlayer?.id == p.id) "✓ #${p.jerseyNumber} ${p.fullName}" else "#${p.jerseyNumber} ${p.fullName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selectedPlayer?.id == p.id) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedPlayer?.id == p.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val min = (minuteText.toIntOrNull() ?: currentMinute).coerceIn(1, 130)
                    val p = if (selectedType == "OPP_GOAL") null else selectedPlayer
                    liveEvents.add(
                        MatchLiveEvent(
                            minute = min,
                            type = selectedType,
                            playerId = p?.id.orEmpty(),
                            playerName = p?.fullName ?: if (selectedType == "OPP_GOAL") event.opponent.ifBlank { "Avversario" } else "",
                            note = ""
                        )
                    )
                    when (selectedType) {
                        "GOAL" -> {
                            soundEngine.play(ClubSound.GOAL)
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (event.homeMatch) homeGoals++ else awayGoals++
                            if (p != null) {
                                val existingIdx = scorers.indexOfFirst { it.playerId == p.id }
                                if (existingIdx >= 0) {
                                    val prev = scorers[existingIdx]
                                    scorers[existingIdx] = prev.copy(goals = prev.goals + 1)
                                } else {
                                    scorers.add(MatchScorer(p.id, p.fullName, goals = 1, assists = 0))
                                }
                            }
                        }
                        "ASSIST" -> {
                            soundEngine.play(ClubSound.TAP)
                            if (p != null) {
                                val existingIdx = scorers.indexOfFirst { it.playerId == p.id }
                                if (existingIdx >= 0) {
                                    val prev = scorers[existingIdx]
                                    scorers[existingIdx] = prev.copy(assists = prev.assists + 1)
                                } else {
                                    scorers.add(MatchScorer(p.id, p.fullName, goals = 0, assists = 1))
                                }
                            }
                        }
                        "OPP_GOAL" -> {
                            soundEngine.play(ClubSound.SWISH)
                            if (event.homeMatch) awayGoals++ else homeGoals++
                        }
                        "YELLOW", "RED" -> {
                            soundEngine.play(ClubSound.WHISTLE)
                        }
                        else -> soundEngine.play(ClubSound.TAP)
                    }
                    showEventPicker = false
                }) { Text("Conferma") }
            },
            dismissButton = {
                TextButton(onClick = { showEventPicker = false }) { Text("Annulla") }
            }
        )
    }
}
