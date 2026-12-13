package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.ClubSound
import com.example.data.model.FinanceEntry
import com.example.data.model.FinanceStatus
import com.example.data.model.FinanceType
import com.example.data.model.KitCategory
import com.example.data.model.KitItem
import com.example.data.model.PermissionKeys
import com.example.data.model.Player
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.AnimatedEntrance
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalClubSound
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatShortDate
import com.example.ui.theme.PitchDanger
import com.example.ui.theme.PitchInfo
import com.example.ui.theme.PitchSuccess
import com.example.ui.theme.PitchWarning
import com.example.ui.viewmodel.ClubBundle
import java.util.Locale

@Composable
fun FinanceKitScreen(
    bundle: ClubBundle,
    isBusy: Boolean,
    onSaveFinance: (FinanceEntry, () -> Unit) -> Unit,
    onDeleteFinance: (FinanceEntry) -> Unit,
    onSaveKitItem: (KitItem, () -> Unit) -> Unit,
    onDeleteKitItem: (KitItem) -> Unit
) {
    val canManageFinances = bundle.currentMember?.hasPermission(PermissionKeys.MANAGE_FINANCES) == true
    val canManageKit = bundle.currentMember?.hasPermission(PermissionKeys.MANAGE_SQUAD) == true ||
        canManageFinances ||
        bundle.currentMember?.hasPermission(PermissionKeys.MANAGE_CALENDAR) == true

    val soundEngine = LocalClubSound.current
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var financeFilter by remember { mutableStateOf<String>("ALL") }
    var kitFilter by remember { mutableStateOf<KitCategory?>(null) }

    var editingFinance by remember { mutableStateOf<FinanceEntry?>(null) }
    var editingKit by remember { mutableStateOf<KitItem?>(null) }

    val totalPaidIncomeCents = remember(bundle.finances) {
        bundle.finances.filter {
            it.statusEnum == FinanceStatus.PAID &&
                (it.typeEnum == FinanceType.INCOME || it.typeEnum == FinanceType.PLAYER_FEE)
        }.sumOf { it.amountCents }
    }
    val totalPaidExpenseCents = remember(bundle.finances) {
        bundle.finances.filter {
            it.statusEnum == FinanceStatus.PAID && it.typeEnum == FinanceType.EXPENSE
        }.sumOf { it.amountCents }
    }
    val totalPendingFeesCents = remember(bundle.finances) {
        bundle.finances.filter {
            it.statusEnum == FinanceStatus.PENDING &&
                (it.typeEnum == FinanceType.INCOME || it.typeEnum == FinanceType.PLAYER_FEE)
        }.sumOf { it.amountCents }
    }
    val balanceEuros = ((totalPaidIncomeCents - totalPaidExpenseCents) / 100L).toInt()
    val incomeEuros = (totalPaidIncomeCents / 100L).toInt()
    val expenseEuros = (totalPaidExpenseCents / 100L).toInt()
    val pendingEuros = (totalPendingFeesCents / 100L).toInt()

    val filteredFinances = remember(bundle.finances, financeFilter) {
        when (financeFilter) {
            "INCOME" -> bundle.finances.filter { it.typeEnum == FinanceType.INCOME }
            "EXPENSE" -> bundle.finances.filter { it.typeEnum == FinanceType.EXPENSE }
            "FEES" -> bundle.finances.filter { it.typeEnum == FinanceType.PLAYER_FEE }
            "PENDING" -> bundle.finances.filter { it.statusEnum == FinanceStatus.PENDING }
            else -> bundle.finances
        }
    }

    val filteredInventory = remember(bundle.inventory, kitFilter) {
        if (kitFilter == null) bundle.inventory
        else bundle.inventory.filter { it.categoryEnum == kitFilter }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            val canAdd = if (activeTab == 0) canManageFinances else canManageKit
            if (canAdd) {
                FloatingActionButton(
                    onClick = {
                        soundEngine.play(ClubSound.TAP)
                        if (activeTab == 0) {
                            editingFinance = FinanceEntry(
                                clubId = bundle.club?.id.orEmpty(),
                                dateMillis = System.currentTimeMillis()
                            )
                        } else {
                            editingKit = KitItem(clubId = bundle.club?.id.orEmpty())
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("finance_kit_add_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Aggiungi")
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
                SectionHeader(
                    title = "Tesoreria & Magazzino",
                    subtitle = "Bilancio, quote atleti, divise e attrezzatura campo"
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
                        text = { Text("Tesoreria & Quote") },
                        modifier = Modifier.testTag("tab_treasury")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = {
                            soundEngine.play(ClubSound.TAP)
                            activeTab = 1
                        },
                        text = { Text("Magazzino & Kit") },
                        modifier = Modifier.testTag("tab_inventory")
                    )
                }
            }

            if (activeTab == 0) {
                if (!canManageFinances) {
                    item {
                        ReadOnlyNoticeBanner("Sola lettura: il permesso Tesoreria è riservato a Proprietario, Amministratore e Dirigente.")
                    }
                }

                item {
                    AnimatedEntrance(delayMillis = 40) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val wide = maxWidth >= 680.dp
                            if (wide) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    FinanceMetricCard("Saldo Cassa", balanceEuros, if (balanceEuros >= 0) PitchSuccess else PitchDanger, Modifier.weight(1f))
                                    FinanceMetricCard("Entrate", incomeEuros, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                    FinanceMetricCard("Uscite", expenseEuros, PitchDanger, Modifier.weight(1f))
                                    FinanceMetricCard("Da Incassare", pendingEuros, PitchWarning, Modifier.weight(1f))
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        FinanceMetricCard("Saldo Cassa", balanceEuros, if (balanceEuros >= 0) PitchSuccess else PitchDanger, Modifier.weight(1f))
                                        FinanceMetricCard("Entrate", incomeEuros, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        FinanceMetricCard("Uscite", expenseEuros, PitchDanger, Modifier.weight(1f))
                                        FinanceMetricCard("Da Incassare", pendingEuros, PitchWarning, Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Cashflow ratio visual bar
                item {
                    val totalFlow = (totalPaidIncomeCents + totalPaidExpenseCents).coerceAtLeast(1L)
                    val targetRatio = (totalPaidIncomeCents.toFloat() / totalFlow.toFloat()).coerceIn(0f, 1f)
                    val animatedRatio by animateFloatAsState(
                        targetValue = if (totalPaidIncomeCents == 0L && totalPaidExpenseCents == 0L) 0.5f else targetRatio,
                        animationSpec = tween(700, easing = FastOutSlowInEasing),
                        label = "cashflow_ratio"
                    )
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Flusso Entrate / Uscite", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "${(animatedRatio * 100).toInt()}% Entrate",
                                style = MaterialTheme.typography.labelMedium,
                                color = PitchSuccess
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(PitchDanger.copy(alpha = 0.7f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedRatio)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(PitchSuccess)
                            )
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val chips = listOf(
                            "ALL" to "Tutti (${bundle.finances.size})",
                            "FEES" to "Quote Giocatori",
                            "INCOME" to "Entrate",
                            "EXPENSE" to "Uscite",
                            "PENDING" to "In sospeso"
                        )
                        items(chips) { (key, label) ->
                            FilterChip(
                                selected = financeFilter == key,
                                onClick = { financeFilter = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (filteredFinances.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = "Nessun movimento registrato",
                            subtitle = "Registra quote iscrizione dei giocatori, sponsorizzazioni, spese arbitrali e affitto campo.",
                            actionLabel = if (canManageFinances) "Nuovo Movimento" else null,
                            onAction = if (canManageFinances) ({
                                editingFinance = FinanceEntry(
                                    clubId = bundle.club?.id.orEmpty(),
                                    dateMillis = System.currentTimeMillis()
                                )
                            }) else null
                        )
                    }
                } else {
                    items(filteredFinances, key = { it.id }) { entry ->
                        val typeColor = when (entry.typeEnum) {
                            FinanceType.INCOME -> PitchSuccess
                            FinanceType.PLAYER_FEE -> PitchInfo
                            FinanceType.EXPENSE -> PitchDanger
                        }
                        val statusColor = if (entry.statusEnum == FinanceStatus.PAID) PitchSuccess else PitchWarning
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = if (canManageFinances) ({ editingFinance = entry }) else null
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(entry.typeEnum.labelIt, typeColor)
                                    StatusPill(entry.statusEnum.labelIt, statusColor)
                                }
                                Text(
                                    text = formatEuros(entry.amountCents),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (entry.typeEnum == FinanceType.EXPENSE) PitchDanger else PitchSuccess,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val subtitleParts = listOfNotNull(
                                entry.category.takeIf { it.isNotBlank() },
                                entry.playerName.takeIf { it.isNotBlank() },
                                if (entry.dateMillis > 0L) formatShortDate(entry.dateMillis) else null
                            )
                            if (subtitleParts.isNotEmpty()) {
                                Text(
                                    text = subtitleParts.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (canManageFinances && entry.statusEnum == FinanceStatus.PENDING) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        soundEngine.play(ClubSound.SUCCESS)
                                        onSaveFinance(entry.copy(status = FinanceStatus.PAID.name)) {}
                                    }
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Segna Saldato")
                                }
                            }
                        }
                    }
                }
            } else {
                // TAB 1: INVENTORY & KIT ROOM
                if (!canManageKit) {
                    item {
                        ReadOnlyNoticeBanner()
                    }
                }

                item {
                    val totalUnits = bundle.inventory.sumOf { it.quantity }
                    val lowStock = bundle.inventory.count { it.quantity <= 2 }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassCard(modifier = Modifier.weight(1f)) {
                            Text("Pezzi Totali", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            AnimatedCounterText(
                                targetValue = totalUnits,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        GlassCard(modifier = Modifier.weight(1f)) {
                            Text("Scorta Bassa (<=2)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            AnimatedCounterText(
                                targetValue = lowStock,
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (lowStock > 0) PitchWarning else PitchSuccess
                            )
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = kitFilter == null,
                                onClick = { kitFilter = null },
                                label = { Text("Tutti (${bundle.inventory.size})") }
                            )
                        }
                        items(KitCategory.entries) { cat ->
                            FilterChip(
                                selected = kitFilter == cat,
                                onClick = { kitFilter = if (kitFilter == cat) null else cat },
                                label = { Text(cat.labelIt) }
                            )
                        }
                    }
                }

                if (filteredInventory.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Checkroom,
                            title = "Magazzino vuoto",
                            subtitle = "Monitora mute gara, palloni, pettorine, borse mediche e attrezzatura d'allenamento.",
                            actionLabel = if (canManageKit) "Aggiungi Articolo" else null,
                            onAction = if (canManageKit) ({
                                editingKit = KitItem(clubId = bundle.club?.id.orEmpty())
                            }) else null
                        )
                    }
                } else {
                    items(filteredInventory, key = { it.id }) { item ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = if (canManageKit) ({ editingKit = item }) else null,
                            borderColor = if (item.quantity <= 2) PitchWarning.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    StatusPill(
                                        label = item.categoryEnum.labelIt,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val details = listOfNotNull(
                                        item.sizesSummary.takeIf { it.isNotBlank() }?.let { "Taglie: $it" },
                                        item.conditionNote.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ")
                                    if (details.isNotBlank()) {
                                        Text(
                                            text = details,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (canManageKit) {
                                        IconButton(
                                            onClick = {
                                                if (item.quantity > 0) {
                                                    soundEngine.play(ClubSound.TAP)
                                                    onSaveKitItem(item.copy(quantity = item.quantity - 1)) {}
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Diminuisci quantità")
                                        }
                                    }
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = "${item.quantity}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                    if (canManageKit) {
                                        IconButton(
                                            onClick = {
                                                soundEngine.play(ClubSound.TAP)
                                                onSaveKitItem(item.copy(quantity = item.quantity + 1)) {}
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Aumenta quantità")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    editingFinance?.let { entry ->
        FinanceEditorDialog(
            initial = entry,
            players = bundle.players,
            isBusy = isBusy,
            onDismiss = { editingFinance = null },
            onSave = { updated ->
                onSaveFinance(updated) {
                    soundEngine.play(ClubSound.SUCCESS)
                    editingFinance = null
                }
            },
            onDelete = {
                editingFinance = null
                onDeleteFinance(entry)
            }
        )
    }

    editingKit?.let { item ->
        KitItemEditorDialog(
            initial = item,
            isBusy = isBusy,
            onDismiss = { editingKit = null },
            onSave = { updated ->
                onSaveKitItem(updated) {
                    soundEngine.play(ClubSound.SUCCESS)
                    editingKit = null
                }
            },
            onDelete = {
                editingKit = null
                onDeleteKitItem(item)
            }
        )
    }
}

@Composable
private fun FinanceMetricCard(
    label: String,
    valueEuros: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        AnimatedCounterText(
            targetValue = valueEuros,
            prefix = "€ ",
            style = MaterialTheme.typography.titleLarge,
            color = accent
        )
    }
}

@Composable
private fun FinanceEditorDialog(
    initial: FinanceEntry,
    players: List<Player>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (FinanceEntry) -> Unit,
    onDelete: () -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var type by remember { mutableStateOf(initial.typeEnum) }
    var status by remember { mutableStateOf(initial.statusEnum) }
    var amountText by remember {
        mutableStateOf(
            if (initial.amountCents > 0L) String.format(Locale.US, "%.2f", initial.amountCents / 100.0)
            else ""
        )
    }
    var category by remember { mutableStateOf(initial.category.ifBlank { "Generale" }) }
    var selectedPlayerId by remember { mutableStateOf(initial.playerId) }
    var selectedPlayerName by remember { mutableStateOf(initial.playerName) }
    var notes by remember { mutableStateOf(initial.notes) }
    var showPlayerPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nuovo Movimento" else "Modifica Movimento") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FinanceType.entries) { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.labelIt) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Descrizione *") },
                    placeholder = { Text("es. Quota annuale / Affitto campo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("finance_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { raw -> amountText = raw.filter { it.isDigit() || it == '.' || it == ',' } },
                        label = { Text("Importo (€) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("finance_amount_input")
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Categoria") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FinanceStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.labelIt) }
                        )
                    }
                }
                if (type == FinanceType.PLAYER_FEE && players.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showPlayerPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(selectedPlayerName.ifBlank { "Collega a un Giocatore (opzionale)" })
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Note") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (initial.id.isNotBlank()) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Elimina", tint = PitchDanger)
                    }
                }
                val cents = ((amountText.replace(",", ".").toDoubleOrNull() ?: 0.0) * 100.0).toLong().coerceAtLeast(0L)
                Button(
                    onClick = {
                        onSave(
                            initial.copy(
                                title = title.trim(),
                                type = type.name,
                                category = category.trim(),
                                amountCents = cents,
                                status = status.name,
                                dateMillis = if (initial.dateMillis > 0L) initial.dateMillis else System.currentTimeMillis(),
                                playerId = if (type == FinanceType.PLAYER_FEE) selectedPlayerId else "",
                                playerName = if (type == FinanceType.PLAYER_FEE) selectedPlayerName else "",
                                notes = notes.trim()
                            )
                        )
                    },
                    enabled = !isBusy && title.isNotBlank() && cents > 0L,
                    modifier = Modifier.testTag("save_finance_button")
                ) { Text("Salva") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla") }
        }
    )

    if (showPlayerPicker) {
        AlertDialog(
            onDismissRequest = { showPlayerPicker = false },
            title = { Text("Seleziona Giocatore") },
            text = {
                LazyColumn(modifier = Modifier.height(220.dp)) {
                    items(players) { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedPlayerId = p.id
                                    selectedPlayerName = p.fullName
                                    showPlayerPicker = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = selectedPlayerId == p.id,
                                onCheckedChange = {
                                    selectedPlayerId = p.id
                                    selectedPlayerName = p.fullName
                                    showPlayerPicker = false
                                }
                            )
                            Text("#${p.jerseyNumber} ${p.fullName}")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlayerPicker = false }) { Text("Chiudi") }
            }
        )
    }
}

@Composable
private fun KitItemEditorDialog(
    initial: KitItem,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (KitItem) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.categoryEnum) }
    var quantity by remember { mutableStateOf(initial.quantity.toString()) }
    var sizes by remember { mutableStateOf(initial.sizesSummary) }
    var condition by remember { mutableStateOf(initial.conditionNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nuovo Articolo Magazzino" else "Modifica Articolo") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(KitCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelIt) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome articolo *") },
                    placeholder = { Text("es. Muta Home 2026 / Palloni match") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("kit_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it.filter(Char::isDigit).take(4) },
                        label = { Text("Quantità") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sizes,
                        onValueChange = { sizes = it },
                        label = { Text("Taglie") },
                        placeholder = { Text("S-M-L-XL") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                }
                OutlinedTextField(
                    value = condition,
                    onValueChange = { condition = it },
                    label = { Text("Stato / Note") },
                    placeholder = { Text("es. 2 da sostituire, borsa #1") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (initial.id.isNotBlank()) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Elimina", tint = PitchDanger)
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                category = category.name,
                                quantity = (quantity.toIntOrNull() ?: 0).coerceIn(0, 10000),
                                sizesSummary = sizes.trim(),
                                conditionNote = condition.trim()
                            )
                        )
                    },
                    enabled = !isBusy && name.isNotBlank(),
                    modifier = Modifier.testTag("save_kit_button")
                ) { Text("Salva") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla") }
        }
    )
}

private fun formatEuros(cents: Long): String {
    val eur = cents / 100.0
    return String.format(Locale.ITALIAN, "€ %.2f", eur)
}
