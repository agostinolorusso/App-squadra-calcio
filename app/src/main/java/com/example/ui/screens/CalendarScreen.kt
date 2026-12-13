package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.ClubSound
import com.example.data.model.ClubEvent
import com.example.data.model.EventType
import com.example.data.model.MatchScorer
import com.example.data.model.PermissionKeys
import com.example.data.model.Player
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalClubSound
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateTime
import com.example.ui.components.formatShortDate
import com.example.ui.components.formatTimeOnly
import com.example.ui.theme.PitchDanger
import com.example.ui.theme.PitchInfo
import com.example.ui.theme.PitchSuccess
import com.example.ui.theme.PitchWarning
import com.example.ui.viewmodel.ClubBundle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun CalendarScreen(
    bundle: ClubBundle,
    isBusy: Boolean,
    onSaveEvent: (ClubEvent, (String) -> Unit) -> Unit,
    onDeleteEvent: (ClubEvent) -> Unit,
    onSyncMatchStats: (ClubEvent) -> Unit,
    onOpenCallUps: (String) -> Unit
) {
    val canManage = bundle.currentMember?.hasPermission(PermissionKeys.MANAGE_CALENDAR) == true
    val canManageCallUps = bundle.currentMember?.hasPermission(PermissionKeys.MANAGE_CALLUPS) == true

    var currentMonthOffset by remember { mutableIntStateOf(0) }
    var selectedDayKey by remember { mutableStateOf<String?>(null) }
    var selectedTypeFilter by remember { mutableStateOf<EventType?>(null) }
    var editingEvent by remember { mutableStateOf<ClubEvent?>(null) }
    var liveMatchEvent by remember { mutableStateOf<ClubEvent?>(null) }
    val soundEngine = LocalClubSound.current

    val monthCal = remember(currentMonthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, currentMonthOffset)
        }
    }
    val monthTitle = remember(currentMonthOffset) {
        SimpleDateFormat("MMMM yyyy", Locale.ITALIAN).format(monthCal.time)
            .replaceFirstChar { it.uppercase() }
    }

    val eventsByDayKey = remember(bundle.events) {
        bundle.events.groupBy { dayKeyOf(it.dateTimeMillis) }
    }

    val displayedEvents = remember(bundle.events, selectedDayKey, selectedTypeFilter) {
        bundle.events.filter { evt ->
            val typeOk = selectedTypeFilter == null || evt.typeEnum == selectedTypeFilter
            val dayOk = selectedDayKey == null || dayKeyOf(evt.dateTimeMillis) == selectedDayKey
            typeOk && dayOk
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = {
                        val defaultTime = System.currentTimeMillis() + 86_400_000L
                        editingEvent = ClubEvent(
                            clubId = bundle.club?.id.orEmpty(),
                            dateTimeMillis = defaultTime,
                            venue = bundle.club?.stadium.orEmpty()
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_event_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Nuovo evento")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Calendario & Partite",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (!canManage) {
                    Spacer(Modifier.height(8.dp))
                    ReadOnlyNoticeBanner()
                }
            }

            // Interactive Monthly Calendar Grid
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { currentMonthOffset-- }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Mese precedente")
                        }
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = { currentMonthOffset++ }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Mese successivo")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val weekDays = listOf("L", "M", "M", "G", "V", "S", "D")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        weekDays.forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))

                    val firstDayOfWeek = ((monthCal.get(Calendar.DAY_OF_WEEK) + 5) % 7) // 0=Mon..6=Sun
                    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    val totalCells = ((firstDayOfWeek + daysInMonth + 6) / 7) * 7
                    val rows = totalCells / 7

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (c in 0 until 7) {
                                    val cellIdx = r * 7 + c
                                    val dayNum = cellIdx - firstDayOfWeek + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val cellKey = String.format(
                                            Locale.US,
                                            "%04d-%02d-%02d",
                                            monthCal.get(Calendar.YEAR),
                                            monthCal.get(Calendar.MONTH) + 1,
                                            dayNum
                                        )
                                        val dayEvents = eventsByDayKey[cellKey].orEmpty()
                                        val isSelected = selectedDayKey == cellKey
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                            border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clickable {
                                                    selectedDayKey = if (isSelected) null else cellKey
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = "$dayNum",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = if (dayEvents.isNotEmpty()) FontWeight.Bold else FontWeight.Normal
                                                )
                                                if (dayEvents.isNotEmpty()) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        dayEvents.take(3).forEach { e ->
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(5.dp)
                                                                    .clip(CircleShape)
                                                                    .background(eventColor(e.typeEnum))
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    if (selectedDayKey != null) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { selectedDayKey = null }) {
                            Text("Mostra tutto il mese")
                        }
                    }
                }
            }

            // Type Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTypeFilter == null,
                            onClick = { selectedTypeFilter = null },
                            label = { Text("Tutti (${bundle.events.size})") }
                        )
                    }
                    items(EventType.entries) { type ->
                        val count = bundle.events.count { it.typeEnum == type }
                        FilterChip(
                            selected = selectedTypeFilter == type,
                            onClick = { selectedTypeFilter = if (selectedTypeFilter == type) null else type },
                            label = { Text("${type.labelIt} ($count)") }
                        )
                    }
                }
            }

            if (displayedEvents.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "Nessun impegno in calendario",
                        subtitle = "Pianifica partite, allenamenti, tornei o eventi societari.",
                        actionLabel = if (canManage) "Aggiungi Evento" else null,
                        onAction = if (canManage) ({
                            editingEvent = ClubEvent(
                                clubId = bundle.club?.id.orEmpty(),
                                dateTimeMillis = System.currentTimeMillis() + 86_400_000L,
                                venue = bundle.club?.stadium.orEmpty()
                            )
                        }) else null
                    )
                }
            } else {
                items(displayedEvents, key = { it.id }) { event ->
                    EventCard(
                        event = event,
                        canManageCallUps = canManageCallUps,
                        onOpenCallUps = { onOpenCallUps(event.id) },
                        onOpenLive = {
                            soundEngine.play(ClubSound.TAP)
                            liveMatchEvent = event
                        },
                        onClick = { editingEvent = event }
                    )
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    editingEvent?.let { evt ->
        EventEditorDialog(
            initial = evt,
            players = bundle.players,
            canManage = canManage,
            canManageCallUps = canManageCallUps,
            isBusy = isBusy,
            onDismiss = { editingEvent = null },
            onSave = { updated ->
                onSaveEvent(updated) {
                    soundEngine.play(ClubSound.SUCCESS)
                    editingEvent = null
                }
            },
            onDelete = {
                editingEvent = null
                onDeleteEvent(evt)
            },
            onSyncStats = {
                editingEvent = null
                onSyncMatchStats(evt)
            },
            onOpenCallUps = {
                editingEvent = null
                onOpenCallUps(evt.id)
            }
        )
    }

    liveMatchEvent?.let { evt ->
        MatchdayLiveDialog(
            event = evt,
            clubName = bundle.club?.name ?: "Club",
            players = bundle.players,
            canManage = canManage,
            isBusy = isBusy,
            onDismiss = { liveMatchEvent = null },
            onSave = { updated ->
                onSaveEvent(updated) {
                    liveMatchEvent = null
                }
            }
        )
    }
}

@Composable
private fun EventCard(
    event: ClubEvent,
    canManageCallUps: Boolean,
    onOpenCallUps: () -> Unit,
    onOpenLive: () -> Unit,
    onClick: () -> Unit
) {
    val accent = eventColor(event.typeEnum)
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("event_card_${event.id}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(label = event.typeEnum.labelIt, color = accent)
            Text(
                text = formatDateTime(event.dateTimeMillis),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (event.isMatchLike && event.opponent.isNotBlank()) "${event.title} · vs ${event.opponent}" else event.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (event.venue.isNotBlank()) {
                    Text(
                        text = event.venue,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (event.isMatchLike && event.completed) {
                Text(
                    text = "${event.homeGoals} - ${event.awayGoals}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (event.isMatchLike) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Convocati: ${event.calledUpIds.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onOpenLive,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.testTag("open_matchday_live_${event.id}")
                    ) {
                        Icon(Icons.Rounded.Sports, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Live & Pagelle")
                    }
                    if (canManageCallUps || event.calledUpIds.isNotEmpty()) {
                        TextButton(onClick = onOpenCallUps, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Convocazioni")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventEditorDialog(
    initial: ClubEvent,
    players: List<Player>,
    canManage: Boolean,
    canManageCallUps: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (ClubEvent) -> Unit,
    onDelete: () -> Unit,
    onSyncStats: () -> Unit,
    onOpenCallUps: () -> Unit
) {
    var type by remember { mutableStateOf(initial.typeEnum) }
    var title by remember { mutableStateOf(initial.title.ifBlank { if (initial.id.isBlank()) "Giornata di Campionato" else "" }) }
    var opponent by remember { mutableStateOf(initial.opponent) }
    var dateTimeMillis by remember { mutableLongStateOf(initial.dateTimeMillis.takeIf { it > 0L } ?: System.currentTimeMillis()) }
    var venue by remember { mutableStateOf(initial.venue) }
    var homeMatch by remember { mutableStateOf(initial.homeMatch) }
    var completed by remember { mutableStateOf(initial.completed) }
    var homeGoals by remember { mutableStateOf(initial.homeGoals.toString()) }
    var awayGoals by remember { mutableStateOf(initial.awayGoals.toString()) }
    var notes by remember { mutableStateOf(initial.notes) }
    val scorers = remember { mutableStateListOf<MatchScorer>().apply { addAll(initial.scorers) } }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showScorerPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    !canManage -> initial.title
                    initial.id.isBlank() -> "Nuovo Evento"
                    else -> "Dettagli Evento"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (canManage) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(EventType.entries) { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t.labelIt) }
                            )
                        }
                    }
                } else {
                    StatusPill(label = type.labelIt, color = eventColor(type))
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (canManage) title = it },
                    readOnly = !canManage,
                    label = { Text("Titolo *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("event_title_input")
                )

                if (type == EventType.MATCH || type == EventType.TOURNAMENT) {
                    OutlinedTextField(
                        value = opponent,
                        onValueChange = { if (canManage) opponent = it },
                        readOnly = !canManage,
                        label = { Text("Avversario") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("event_opponent_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { if (canManage) showDatePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(formatShortDate(dateTimeMillis))
                    }
                    OutlinedButton(
                        onClick = { if (canManage) showTimePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(formatTimeOnly(dateTimeMillis))
                    }
                }

                OutlinedTextField(
                    value = venue,
                    onValueChange = { if (canManage) venue = it },
                    readOnly = !canManage,
                    label = { Text("Campo / Luogo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (type == EventType.MATCH || type == EventType.TOURNAMENT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Partita in Casa", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = homeMatch, onCheckedChange = { if (canManage) homeMatch = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Partita Conclusa (Risultato)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = completed, onCheckedChange = { if (canManage) completed = it })
                    }

                    if (completed) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = homeGoals,
                                onValueChange = { if (canManage) homeGoals = it.filter(Char::isDigit).take(2) },
                                readOnly = !canManage,
                                label = { Text("Gol Casa") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = awayGoals,
                                onValueChange = { if (canManage) awayGoals = it.filter(Char::isDigit).take(2) },
                                readOnly = !canManage,
                                label = { Text("Gol Trasferta") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Marcatori (${scorers.size})", style = MaterialTheme.typography.labelLarge)
                            if (canManage && players.isNotEmpty()) {
                                TextButton(onClick = { showScorerPicker = true }) {
                                    Text("+ Aggiungi Marcatore")
                                }
                            }
                        }
                        scorers.forEachIndexed { idx, s ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${s.playerName} (${s.goals}G, ${s.assists}A)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (canManage) {
                                    IconButton(onClick = { scorers.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Rimuovi marcatore", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        if (initial.id.isNotBlank() && canManage && !initial.statsSynced) {
                            OutlinedButton(
                                onClick = onSyncStats,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Aggiorna Statistiche Giocatori")
                            }
                        } else if (initial.statsSynced) {
                            Text(
                                text = "Statistiche giocatori già sincronizzate per questa partita.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PitchSuccess
                            )
                        }
                    }

                    if (initial.id.isNotBlank() && canManageCallUps) {
                        OutlinedButton(onClick = onOpenCallUps, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Apri Convocazioni (${initial.calledUpIds.size})")
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (canManage) notes = it },
                    readOnly = !canManage,
                    label = { Text("Note") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (canManage) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (initial.id.isNotBlank()) {
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_event_button")) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Elimina", tint = PitchDanger)
                        }
                    }
                    Button(
                        onClick = {
                            onSave(
                                initial.copy(
                                    type = type.name,
                                    title = title.trim(),
                                    opponent = opponent.trim(),
                                    dateTimeMillis = dateTimeMillis,
                                    venue = venue.trim(),
                                    homeMatch = homeMatch,
                                    completed = completed,
                                    homeGoals = homeGoals.toIntOrNull() ?: 0,
                                    awayGoals = awayGoals.toIntOrNull() ?: 0,
                                    scorers = scorers.toList(),
                                    notes = notes.trim()
                                )
                            )
                        },
                        enabled = !isBusy && title.isNotBlank(),
                        modifier = Modifier.testTag("save_event_button")
                    ) {
                        Text("Salva")
                    }
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Chiudi") }
            }
        },
        dismissButton = {
            if (canManage) TextButton(onClick = onDismiss) { Text("Annulla") }
        }
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dateTimeMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val picked = state.selectedDateMillis
                    if (picked != null) {
                        val oldCal = Calendar.getInstance().apply { timeInMillis = dateTimeMillis }
                        val newCal = Calendar.getInstance().apply { timeInMillis = picked }
                        newCal.set(Calendar.HOUR_OF_DAY, oldCal.get(Calendar.HOUR_OF_DAY))
                        newCal.set(Calendar.MINUTE, oldCal.get(Calendar.MINUTE))
                        dateTimeMillis = newCal.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Annulla") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showTimePicker) {
        val cal = Calendar.getInstance().apply { timeInMillis = dateTimeMillis }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Seleziona Orario") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    cal.set(Calendar.HOUR_OF_DAY, timeState.hour)
                    cal.set(Calendar.MINUTE, timeState.minute)
                    dateTimeMillis = cal.timeInMillis
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Annulla") }
            }
        )
    }

    if (showScorerPicker) {
        var selectedPlayer by remember { mutableStateOf(players.firstOrNull()) }
        var scorerGoals by remember { mutableStateOf("1") }
        var scorerAssists by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showScorerPicker = false },
            title = { Text("Aggiungi Marcatore / Assist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyColumn(modifier = Modifier.height(180.dp)) {
                        items(players) { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPlayer = p }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = selectedPlayer?.id == p.id, onCheckedChange = { selectedPlayer = p })
                                Text("#${p.jerseyNumber} ${p.fullName}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = scorerGoals,
                            onValueChange = { scorerGoals = it.filter(Char::isDigit).take(2) },
                            label = { Text("Gol") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = scorerAssists,
                            onValueChange = { scorerAssists = it.filter(Char::isDigit).take(2) },
                            label = { Text("Assist") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = selectedPlayer
                    if (p != null) {
                        scorers.add(
                            MatchScorer(
                                playerId = p.id,
                                playerName = p.fullName,
                                goals = scorerGoals.toIntOrNull() ?: 1,
                                assists = scorerAssists.toIntOrNull() ?: 0
                            )
                        )
                    }
                    showScorerPicker = false
                }) { Text("Aggiungi") }
            },
            dismissButton = {
                TextButton(onClick = { showScorerPicker = false }) { Text("Annulla") }
            }
        )
    }
}

private fun eventColor(type: EventType): Color = when (type) {
    EventType.MATCH -> PitchSuccess
    EventType.TRAINING -> PitchInfo
    EventType.TOURNAMENT -> PitchWarning
    EventType.CLUB_EVENT -> Color(0xFFA78BFA)
}

private fun dayKeyOf(millis: Long): String {
    if (millis <= 0L) return ""
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
}
