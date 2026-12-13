package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.ClubSound
import com.example.data.ImageUtils
import com.example.data.model.FitnessStatus
import com.example.data.model.PermissionKeys
import com.example.data.model.Player
import com.example.data.model.PlayerPosition
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.ClubImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalClubSound
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.PitchDanger
import com.example.ui.theme.PitchInfo
import com.example.ui.theme.PitchSuccess
import com.example.ui.theme.PitchWarning
import com.example.ui.viewmodel.ClubBundle
import kotlinx.coroutines.launch

@Composable
fun SquadScreen(
    bundle: ClubBundle,
    isBusy: Boolean,
    onSavePlayer: (Player, () -> Unit) -> Unit,
    onDeletePlayer: (Player) -> Unit
) {
    val canManage = bundle.currentMember?.hasPermission(PermissionKeys.MANAGE_SQUAD) == true
    val soundEngine = LocalClubSound.current
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedPosition by remember { mutableStateOf<PlayerPosition?>(null) }
    var editingPlayer by remember { mutableStateOf<Player?>(null) }
    var detailPlayer by remember { mutableStateOf<Player?>(null) }

    val filteredPlayers = remember(bundle.players, searchQuery, selectedPosition) {
        bundle.players.filter { p ->
            val matchesPos = selectedPosition == null || p.positionEnum == selectedPosition
            val matchesQuery = searchQuery.isBlank() ||
                p.fullName.contains(searchQuery, ignoreCase = true) ||
                p.jerseyNumber.toString() == searchQuery.trim()
            matchesPos && matchesQuery
        }
    }

    val injuredOrDoubtful = remember(bundle.players) {
        bundle.players.filter { it.fitnessEnum != FitnessStatus.FIT }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canManage && activeTab == 0) {
                FloatingActionButton(
                    onClick = { editingPlayer = Player(clubId = bundle.club?.id.orEmpty()) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_player_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Aggiungi giocatore")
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
                    text = "Rosa Giocatori (${bundle.players.size})",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(10.dp))
                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                ) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = {
                            soundEngine.play(ClubSound.TAP)
                            activeTab = 0
                        },
                        text = { Text("Rosa (${bundle.players.size})") },
                        modifier = Modifier.testTag("squad_tab_roster")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = {
                            soundEngine.play(ClubSound.TAP)
                            activeTab = 1
                        },
                        text = { Text("Infermeria (${injuredOrDoubtful.size})") },
                        modifier = Modifier.testTag("squad_tab_medical")
                    )
                }
                if (!canManage) {
                    Spacer(Modifier.height(8.dp))
                    ReadOnlyNoticeBanner()
                }
            }

            if (activeTab == 0) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cerca per nome o numero di maglia...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("squad_search_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedPosition == null,
                                onClick = { selectedPosition = null },
                                label = { Text("Tutti (${bundle.players.size})") }
                            )
                        }
                        items(PlayerPosition.entries) { pos ->
                            val count = bundle.players.count { it.positionEnum == pos }
                            FilterChip(
                                selected = selectedPosition == pos,
                                onClick = { selectedPosition = if (selectedPosition == pos) null else pos },
                                label = { Text("${pos.labelIt} ($count)") }
                            )
                        }
                    }
                }

                if (filteredPlayers.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Groups,
                            title = "Nessun giocatore trovato",
                            subtitle = if (canManage) "Aggiungi i giocatori della rosa con foto, ruolo, numero e statistiche." else "Nessun giocatore corrisponde ai filtri.",
                            actionLabel = if (canManage) "Nuovo Giocatore" else null,
                            onAction = if (canManage) ({ editingPlayer = Player(clubId = bundle.club?.id.orEmpty()) }) else null
                        )
                    }
                } else {
                    items(filteredPlayers, key = { it.id }) { player ->
                        PlayerCard(
                            player = player,
                            onClick = { detailPlayer = player }
                        )
                    }
                }
            } else {
                // INFERMERIA & STATO ATLETICO
                item {
                    val fitCount = bundle.players.count { it.fitnessEnum == FitnessStatus.FIT }
                    val doubtfulCount = bundle.players.count { it.fitnessEnum == FitnessStatus.DOUBTFUL }
                    val outCount = bundle.players.count {
                        it.fitnessEnum == FitnessStatus.INJURED || it.fitnessEnum == FitnessStatus.SUSPENDED
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassCard(modifier = Modifier.weight(1f)) {
                            Text("Idonei", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            AnimatedCounterText(fitCount, MaterialTheme.typography.headlineMedium, PitchSuccess)
                        }
                        GlassCard(modifier = Modifier.weight(1f)) {
                            Text("In Dubbio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            AnimatedCounterText(doubtfulCount, MaterialTheme.typography.headlineMedium, PitchWarning)
                        }
                        GlassCard(modifier = Modifier.weight(1f)) {
                            Text("Indisponibili", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            AnimatedCounterText(outCount, MaterialTheme.typography.headlineMedium, PitchDanger)
                        }
                    }
                }

                if (injuredOrDoubtful.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.LocalHospital,
                            title = "Infermeria vuota!",
                            subtitle = "Tutti i giocatori in rosa risultano idonei. Tocca una scheda atleta per segnalare infortuni o squalifiche."
                        )
                    }
                } else {
                    items(injuredOrDoubtful, key = { "med_${it.id}" }) { player ->
                        val statusColor = fitnessColor(player.fitnessEnum)
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { editingPlayer = player },
                            borderColor = statusColor.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "#${player.jerseyNumber} ${player.fullName}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    val detail = listOfNotNull(
                                        player.injuryNote.takeIf { it.isNotBlank() },
                                        player.expectedReturn.takeIf { it.isNotBlank() }?.let { "Rientro: $it" }
                                    ).joinToString(" · ")
                                    if (detail.isNotBlank()) {
                                        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                StatusPill(player.fitnessEnum.labelIt, statusColor)
                            }
                            if (canManage) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        onSavePlayer(
                                            player.copy(
                                                fitnessStatus = FitnessStatus.FIT.name,
                                                injuryNote = "",
                                                expectedReturn = ""
                                            )
                                        ) { soundEngine.play(ClubSound.SUCCESS) }
                                    }
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Segna Idoneo")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    detailPlayer?.let { p ->
        PlayerDetailDialog(
            player = p,
            canManage = canManage,
            onDismiss = { detailPlayer = null },
            onEdit = {
                detailPlayer = null
                editingPlayer = p
            },
            onDelete = {
                detailPlayer = null
                onDeletePlayer(p)
            }
        )
    }

    editingPlayer?.let { p ->
        PlayerEditorDialog(
            initial = p,
            isBusy = isBusy,
            onDismiss = { editingPlayer = null },
            onSave = { updated ->
                onSavePlayer(updated) {
                    soundEngine.play(ClubSound.SUCCESS)
                    editingPlayer = null
                }
            }
        )
    }
}

@Composable
private fun PlayerCard(player: Player, onClick: () -> Unit) {
    val posColor = when (player.positionEnum) {
        PlayerPosition.GK -> PitchWarning
        PlayerPosition.DEF -> PitchInfo
        PlayerPosition.MID -> PitchSuccess
        PlayerPosition.FWD -> PitchDanger
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("player_card_${player.id}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                ClubImage(
                    imageUrl = player.photoUrl,
                    contentDescription = player.fullName,
                    fallbackText = "${player.firstName.take(1)}${player.lastName.take(1)}",
                    fallbackIcon = Icons.Rounded.Person,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background)
                ) {
                    Text(
                        text = "${player.jerseyNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(label = player.positionEnum.labelIt, color = posColor)
                    if (player.fitnessEnum != FitnessStatus.FIT) {
                        StatusPill(label = player.fitnessEnum.labelIt, color = fitnessColor(player.fitnessEnum))
                    } else {
                        Text(
                            text = "OVR ${player.rating}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${player.goals}G · ${player.assists}A",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${player.appearances} pres.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PlayerDetailDialog(
    player: Player,
    canManage: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ClubImage(
                    imageUrl = player.photoUrl,
                    contentDescription = player.fullName,
                    fallbackText = "${player.firstName.take(1)}${player.lastName.take(1)}",
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                )
                Column {
                    Text("#${player.jerseyNumber} ${player.fullName}", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = listOfNotNull(player.positionEnum.labelIt, player.birthDate.takeIf { it.isNotBlank() }).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatBox("Presenze", player.appearances, Modifier.weight(1f))
                    MiniStatBox("Gol", player.goals, Modifier.weight(1f))
                    MiniStatBox("Assist", player.assists, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatBox("Ammonizioni", player.yellowCards, Modifier.weight(1f))
                    MiniStatBox("Espulsioni", player.redCards, Modifier.weight(1f))
                    MiniStatBox("OVR", player.rating, Modifier.weight(1f))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(player.fitnessEnum.labelIt, fitnessColor(player.fitnessEnum))
                    Text(
                        text = "Piede: ${player.preferredFoot.ifBlank { "Destro" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (player.injuryNote.isNotBlank()) {
                    Text(
                        text = "Infermeria: ${player.injuryNote}" +
                            if (player.expectedReturn.isNotBlank()) " (Rientro: ${player.expectedReturn})" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = fitnessColor(player.fitnessEnum)
                    )
                }
                if (player.notes.isNotBlank()) {
                    Text(
                        text = "Note personali",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = player.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (canManage) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_player_button")) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Elimina", tint = PitchDanger)
                    }
                    Button(onClick = onEdit, modifier = Modifier.testTag("edit_player_button")) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Modifica")
                    }
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Chiudi") }
            }
        },
        dismissButton = {
            if (canManage) {
                TextButton(onClick = onDismiss) { Text("Chiudi") }
            }
        }
    )
}

@Composable
private fun MiniStatBox(label: String, value: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$value", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PlayerEditorDialog(
    initial: Player,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (Player) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var firstName by remember { mutableStateOf(initial.firstName) }
    var lastName by remember { mutableStateOf(initial.lastName) }
    var photoUrl by remember { mutableStateOf(initial.photoUrl) }
    var jersey by remember { mutableStateOf(initial.jerseyNumber.toString()) }
    var position by remember { mutableStateOf(initial.positionEnum) }
    var birthDate by remember { mutableStateOf(initial.birthDate) }
    var appearances by remember { mutableStateOf(initial.appearances.toString()) }
    var goals by remember { mutableStateOf(initial.goals.toString()) }
    var assists by remember { mutableStateOf(initial.assists.toString()) }
    var yellowCards by remember { mutableStateOf(initial.yellowCards.toString()) }
    var redCards by remember { mutableStateOf(initial.redCards.toString()) }
    var fitnessStatus by remember { mutableStateOf(initial.fitnessEnum) }
    var injuryNote by remember { mutableStateOf(initial.injuryNote) }
    var expectedReturn by remember { mutableStateOf(initial.expectedReturn) }
    var preferredFoot by remember { mutableStateOf(initial.preferredFoot.ifBlank { "Destro" }) }
    var ratingText by remember { mutableStateOf(initial.rating.toString()) }
    var notes by remember { mutableStateOf(initial.notes) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch { photoUrl = ImageUtils.encodeUriToDataUri(context, uri) }
            }
        }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nuovo Giocatore" else "Modifica Giocatore") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ClubImage(
                        imageUrl = photoUrl,
                        contentDescription = "Foto",
                        fallbackIcon = Icons.Rounded.Person,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                    )
                    OutlinedButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoUrl.isNullOrBlank()) "Carica Foto" else "Cambia Foto")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        label = { Text("Nome *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("player_firstname_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it },
                        label = { Text("Cognome *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("player_lastname_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = jersey,
                        onValueChange = { jersey = it.filter(Char::isDigit).take(2) },
                        label = { Text("N° Maglia") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("player_jersey_input")
                    )
                    OutlinedTextField(
                        value = birthDate,
                        onValueChange = { birthDate = it },
                        label = { Text("Data nascita") },
                        placeholder = { Text("gg/mm/aaaa") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                }

                Text("Ruolo", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PlayerPosition.entries) { pos ->
                        FilterChip(
                            selected = position == pos,
                            onClick = { position = pos },
                            label = { Text(pos.labelIt) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = appearances,
                        onValueChange = { appearances = it.filter(Char::isDigit).take(4) },
                        label = { Text("Presenze") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = goals,
                        onValueChange = { goals = it.filter(Char::isDigit).take(4) },
                        label = { Text("Gol") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = assists,
                        onValueChange = { assists = it.filter(Char::isDigit).take(4) },
                        label = { Text("Assist") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yellowCards,
                        onValueChange = { yellowCards = it.filter(Char::isDigit).take(3) },
                        label = { Text("Gialli") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = redCards,
                        onValueChange = { redCards = it.filter(Char::isDigit).take(3) },
                        label = { Text("Rossi") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Stato Atletico & Infermeria", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FitnessStatus.entries) { fs ->
                        FilterChip(
                            selected = fitnessStatus == fs,
                            onClick = { fitnessStatus = fs },
                            label = { Text(fs.labelIt) }
                        )
                    }
                }
                if (fitnessStatus != FitnessStatus.FIT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = injuryNote,
                            onValueChange = { injuryNote = it },
                            label = { Text("Dettaglio infortunio") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = expectedReturn,
                            onValueChange = { expectedReturn = it },
                            label = { Text("Rientro") },
                            placeholder = { Text("es. 25/05") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = ratingText,
                        onValueChange = { ratingText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Valutazione OVR") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    LazyRow(
                        modifier = Modifier.weight(1.5f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(listOf("Destro", "Sinistro", "Ambi")) { foot ->
                            FilterChip(
                                selected = preferredFoot == foot,
                                onClick = { preferredFoot = foot },
                                label = { Text(foot) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Note personali") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            firstName = firstName.trim(),
                            lastName = lastName.trim(),
                            photoUrl = photoUrl,
                            jerseyNumber = (jersey.toIntOrNull() ?: 1).coerceIn(1, 99),
                            position = position.name,
                            birthDate = birthDate.trim(),
                            appearances = appearances.toIntOrNull() ?: 0,
                            goals = goals.toIntOrNull() ?: 0,
                            assists = assists.toIntOrNull() ?: 0,
                            yellowCards = yellowCards.toIntOrNull() ?: 0,
                            redCards = redCards.toIntOrNull() ?: 0,
                            fitnessStatus = fitnessStatus.name,
                            injuryNote = injuryNote.trim(),
                            expectedReturn = expectedReturn.trim(),
                            preferredFoot = preferredFoot,
                            rating = (ratingText.toIntOrNull() ?: 75).coerceIn(1, 99),
                            notes = notes.trim()
                        )
                    )
                },
                enabled = !isBusy && firstName.isNotBlank() && lastName.isNotBlank(),
                modifier = Modifier.testTag("save_player_button")
            ) {
                Text("Salva")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla") }
        }
    )
}

private fun fitnessColor(status: FitnessStatus) = when (status) {
    FitnessStatus.FIT -> PitchSuccess
    FitnessStatus.DOUBTFUL -> PitchWarning
    FitnessStatus.INJURED, FitnessStatus.SUSPENDED -> PitchDanger
}
