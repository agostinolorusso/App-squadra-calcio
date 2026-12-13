package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ClubRole
import com.example.data.model.CommCategory
import com.example.data.model.Communication
import com.example.data.model.PermissionKeys
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateTime
import com.example.ui.theme.PitchDanger
import com.example.ui.theme.PitchInfo
import com.example.ui.theme.PitchSuccess
import com.example.ui.theme.PitchWarning
import com.example.ui.viewmodel.ClubBundle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunicationsScreen(
    bundle: ClubBundle,
    currentUserId: String,
    isBusy: Boolean,
    onSaveCommunication: (Communication, () -> Unit) -> Unit,
    onMarkRead: (Communication) -> Unit,
    onMarkAllRead: (List<Communication>) -> Unit,
    onDeleteCommunication: (Communication) -> Unit
) {
    val canManage = bundle.currentMember?.hasPermission(PermissionKeys.MANAGE_COMMUNICATIONS) == true
    val myRole = bundle.currentMember?.role

    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var onlyUnread by rememberSaveable { mutableStateOf(false) }
    var showAllRoles by rememberSaveable { mutableStateOf(true) }
    var editingComm by remember { mutableStateOf<Communication?>(null) }
    var showFormDialog by remember { mutableStateOf(false) }
    var viewingComm by remember { mutableStateOf<Communication?>(null) }
    var deletingComm by remember { mutableStateOf<Communication?>(null) }

    val filtered = bundle.communications.filter { comm ->
        val catOk = selectedCategory == null || comm.category == selectedCategory
        val unreadOk = !onlyUnread || currentUserId !in comm.readByUids
        val roleOk = showAllRoles || comm.targetRoles.isEmpty() || (myRole != null && myRole in comm.targetRoles)
        catOk && unreadOk && roleOk
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = {
                        editingComm = null
                        showFormDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_communication_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Nuova comunicazione")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "Bacheca Comunicazioni",
                    subtitle = "${bundle.unreadCommunicationsCount} non lette su ${bundle.communications.size}",
                    actionLabel = if (bundle.unreadCommunicationsCount > 0) "Segna lette" else null,
                    onAction = if (bundle.unreadCommunicationsCount > 0) {
                        { onMarkAllRead(bundle.communications) }
                    } else null
                )
            }

            if (!canManage) {
                item {
                    ReadOnlyNoticeBanner("Puoi leggere e confermare le comunicazioni. La pubblicazione è riservata ad amministratori e staff abilitato.")
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Tutte") },
                            modifier = Modifier.testTag("comm_filter_all")
                        )
                    }
                    items(CommCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.name,
                            onClick = {
                                selectedCategory = if (selectedCategory == cat.name) null else cat.name
                            },
                            label = { Text(cat.labelIt) },
                            modifier = Modifier.testTag("comm_filter_${cat.name.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = onlyUnread,
                        onClick = { onlyUnread = !onlyUnread },
                        label = { Text("Solo non lette (${bundle.unreadCommunicationsCount})") },
                        modifier = Modifier.testTag("comm_filter_unread")
                    )
                    FilterChip(
                        selected = !showAllRoles,
                        onClick = { showAllRoles = !showAllRoles },
                        label = { Text("Per il mio ruolo") },
                        modifier = Modifier.testTag("comm_filter_myrole")
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Campaign,
                        title = "Nessuna comunicazione trovata",
                        subtitle = if (canManage) "Pubblica un nuovo avviso per informare i collaboratori della società."
                        else "Non ci sono comunicazioni per i filtri selezionati.",
                        actionLabel = if (canManage) "Pubblica Comunicazione" else null,
                        onAction = if (canManage) {
                            {
                                editingComm = null
                                showFormDialog = true
                            }
                        } else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { comm ->
                    val unread = currentUserId !in comm.readByUids
                    val isTargeted = comm.targetRoles.isEmpty() || (myRole != null && myRole in comm.targetRoles)
                    val catColor = categoryColor(comm.categoryEnum)
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comm_card_${comm.id}"),
                        borderColor = if (unread && isTargeted) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outline,
                        onClick = {
                            if (unread) onMarkRead(comm)
                            viewingComm = comm
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill(label = comm.categoryEnum.labelIt, color = catColor)
                                if (comm.pinned) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "In evidenza",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (unread && isTargeted) {
                                    StatusPill(label = "NUOVO", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            if (canManage) {
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingComm = comm
                                            showFormDialog = true
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Modifica comunicazione", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { deletingComm = comm },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Elimina comunicazione", tint = PitchDanger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = comm.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = comm.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (comm.targetRoles.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                comm.targetRoles.forEach { roleName ->
                                    StatusPill(
                                        label = ClubRole.fromRaw(roleName).labelIt,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${comm.authorName} · ${formatDateTime(comm.createdAt?.toDate()?.time ?: 0L)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (unread) Icons.Rounded.CheckCircle else Icons.Rounded.DoneAll,
                                    contentDescription = "Stato lettura",
                                    tint = if (unread) MaterialTheme.colorScheme.onSurfaceVariant else PitchSuccess,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${comm.readByUids.size} letture",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    viewingComm?.let { comm ->
        AlertDialog(
            onDismissRequest = { viewingComm = null },
            title = { Text(comm.title) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatusPill(label = comm.categoryEnum.labelIt, color = categoryColor(comm.categoryEnum))
                    Text(
                        text = comm.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Autore: ${comm.authorName}\nPubblicato: ${formatDateTime(comm.createdAt?.toDate()?.time ?: 0L)}\nLetto da ${comm.readByUids.size} collaboratori",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingComm = null }) { Text("Chiudi") }
            }
        )
    }

    if (showFormDialog) {
        CommunicationFormDialog(
            initial = editingComm,
            isBusy = isBusy,
            onDismiss = { showFormDialog = false },
            onSave = { comm ->
                onSaveCommunication(comm) { showFormDialog = false }
            }
        )
    }

    deletingComm?.let { comm ->
        AlertDialog(
            onDismissRequest = { deletingComm = null },
            title = { Text("Elimina comunicazione") },
            text = { Text("Vuoi eliminare \"${comm.title}\" dalla bacheca societaria?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCommunication(comm)
                        deletingComm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PitchDanger)
                ) { Text("Elimina") }
            },
            dismissButton = {
                TextButton(onClick = { deletingComm = null }) { Text("Annulla") }
            }
        )
    }
}

@Composable
private fun CommunicationFormDialog(
    initial: Communication?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (Communication) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var body by remember { mutableStateOf(initial?.body ?: "") }
    var category by remember { mutableStateOf(initial?.categoryEnum ?: CommCategory.OFFICIAL) }
    var pinned by remember { mutableStateOf(initial?.pinned ?: false) }
    val selectedRoles = remember {
        mutableStateListOf<String>().apply {
            addAll(initial?.targetRoles ?: emptyList())
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(if (initial == null) "Nuova Comunicazione" else "Modifica Comunicazione") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titolo *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("comm_title_input")
                )
                Text("Categoria", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CommCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelIt) }
                        )
                    }
                }
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Testo della comunicazione *") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("comm_body_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Fissa in cima alla bacheca", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
                Text(
                    text = "Destinatari (lascia vuoto per tutto lo staff)",
                    style = MaterialTheme.typography.labelLarge
                )
                ClubRole.entries.forEach { role ->
                    val checked = role.name in selectedRoles
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selectedRoles.remove(role.name) else selectedRoles.add(role.name)
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (it) selectedRoles.add(role.name) else selectedRoles.remove(role.name)
                            }
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(role.labelIt, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = initial ?: Communication()
                    onSave(
                        base.copy(
                            title = title.trim(),
                            body = body.trim(),
                            category = category.name,
                            pinned = pinned,
                            targetRoles = selectedRoles.toList()
                        )
                    )
                },
                enabled = !isBusy && title.isNotBlank() && body.isNotBlank(),
                modifier = Modifier.testTag("comm_save_button")
            ) { Text("Pubblica") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Annulla") }
        }
    )
}

private fun categoryColor(cat: CommCategory): Color = when (cat) {
    CommCategory.OFFICIAL -> PitchInfo
    CommCategory.ALERT -> PitchDanger
    CommCategory.TRAINING -> PitchSuccess
    CommCategory.MATCH -> PitchWarning
    CommCategory.CLUB -> Color(0xFFA78BFA)
}
