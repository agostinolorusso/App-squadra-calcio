package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ClubMember
import com.example.data.model.ClubRole
import com.example.data.model.Invite
import com.example.data.model.PermissionKeys
import com.example.ui.components.ClubImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.RoleBadge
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
fun TeamCollaboratorsScreen(
    bundle: ClubBundle,
    currentUserId: String,
    isBusy: Boolean,
    onCreateInvite: (invitedEmail: String, role: ClubRole, permissions: Map<String, Boolean>, onCodeReady: (String) -> Unit) -> Unit,
    onRevokeInvite: (Invite) -> Unit,
    onUpdateMemberPermissions: (target: ClubMember, newRole: ClubRole, newPerms: Map<String, Boolean>, onDone: () -> Unit) -> Unit,
    onRemoveMember: (ClubMember) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val club = bundle.club
    val currentMember = bundle.currentMember
    val isOwner = currentMember?.roleEnum == ClubRole.OWNER || (club != null && club.ownerId == currentUserId)
    val canManageMembers = isOwner || (currentMember?.hasPermission(PermissionKeys.MANAGE_MEMBERS) == true)
    val canViewAudit = isOwner || (currentMember?.hasPermission(PermissionKeys.VIEW_AUDIT) == true)

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var showInviteDialog by remember { mutableStateOf(false) }
    var generatedCode by remember { mutableStateOf<String?>(null) }
    var editingMember by remember { mutableStateOf<ClubMember?>(null) }
    var removingMember by remember { mutableStateOf<ClubMember?>(null) }
    var revokingInvite by remember { mutableStateOf<Invite?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canManageMembers) {
                FloatingActionButton(
                    onClick = { showInviteDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("invite_collaborator_fab")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = "Invita collaboratore")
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
                    title = "Collaboratori & Permessi",
                    subtitle = "${bundle.members.size} account attivi in società"
                )
            }

            if (!canManageMembers) {
                item {
                    ReadOnlyNoticeBanner("Solo il Proprietario o i collaboratori autorizzati possono invitare membri o modificare ruoli e permessi.")
                }
            }

            item {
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
                        onClick = { activeTab = 0 },
                        text = { Text("Team (${bundle.members.size})") },
                        modifier = Modifier.testTag("team_tab_members")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Inviti (${bundle.invites.count { it.status == "PENDING" }})") },
                        modifier = Modifier.testTag("team_tab_invites")
                    )
                    Tab(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        text = { Text("Registro") },
                        modifier = Modifier.testTag("team_tab_audit")
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    items(bundle.members, key = { it.userId }) { member ->
                        val isMe = member.userId == currentUserId
                        val isTargetOwner = member.roleEnum == ClubRole.OWNER || member.userId == club?.ownerId
                        val activePermCount = if (isTargetOwner) PermissionKeys.allKeys.size else member.permissions.count { it.value }

                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("member_card_${member.userId}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ClubImage(
                                    imageUrl = member.photoUrl,
                                    contentDescription = member.displayName,
                                    fallbackText = member.displayName,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = member.displayName + if (isMe) " (Tu)" else "",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = member.email.ifBlank { "Account Google verificato" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                RoleBadge(member.roleEnum)
                            }
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isTargetOwner) {
                                    StatusPill("Controllo totale (9/9 permessi)", MaterialTheme.colorScheme.primary)
                                } else {
                                    val enabledKeys = PermissionKeys.allKeys.filter { member.permissions[it] == true }
                                    if (enabledKeys.isEmpty()) {
                                        StatusPill("Solo lettura base", MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        enabledKeys.take(4).forEach { key ->
                                            StatusPill(PermissionKeys.labelFor(key), PitchInfo)
                                        }
                                        if (enabledKeys.size > 4) {
                                            StatusPill("+${enabledKeys.size - 4} altri ($activePermCount/9)", MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            if (canManageMembers && !isTargetOwner) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { editingMember = member },
                                        modifier = Modifier.testTag("edit_member_${member.userId}")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Ruolo e Permessi")
                                    }
                                    if (!isMe) {
                                        Spacer(Modifier.width(8.dp))
                                        IconButton(
                                            onClick = { removingMember = member },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("remove_member_${member.userId}")
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Rimuovi collaboratore", tint = PitchDanger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (bundle.invites.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Link,
                                title = "Nessun invito generato",
                                subtitle = "Invita allenatori, dirigenti, social media manager o collaboratori tramite email o link.",
                                actionLabel = if (canManageMembers) "Crea Invito" else null,
                                onAction = if (canManageMembers) {
                                    { showInviteDialog = true }
                                } else null
                            )
                        }
                    } else {
                        items(bundle.invites, key = { it.id }) { invite ->
                            val statusColor = when (invite.status) {
                                "PENDING" -> PitchWarning
                                "ACCEPTED" -> PitchSuccess
                                else -> PitchDanger
                            }
                            val statusLabel = when (invite.status) {
                                "PENDING" -> "In attesa"
                                "ACCEPTED" -> "Accettato"
                                else -> "Revocato"
                            }
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invite_card_${invite.id}")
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
                                        Text(
                                            text = invite.id,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        StatusPill(statusLabel, statusColor)
                                    }
                                    RoleBadge(ClubRole.fromRaw(invite.role))
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (invite.invitedEmail.isNotBlank()) "Email autorizzata: ${invite.invitedEmail}"
                                    else "Link aperto (chiunque con questo link può accedere)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Creato da ${invite.invitedByName} · ${formatDateTime(invite.createdAt?.toDate()?.time ?: 0L)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (invite.status == "PENDING" && canManageMembers) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                copyToClipboard(context, "fcm://invite/${invite.id}")
                                                onShowMessage("Link d'invito copiato negli appunti")
                                            },
                                            modifier = Modifier.testTag("copy_invite_${invite.id}")
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Copia Link")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                shareInviteLink(context, club?.name ?: "Football Club", invite.id, invite.role)
                                            },
                                            modifier = Modifier.testTag("share_invite_${invite.id}")
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Condividi")
                                        }
                                        OutlinedButton(
                                            onClick = { revokingInvite = invite },
                                            border = BorderStroke(1.dp, PitchDanger.copy(alpha = 0.5f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PitchDanger),
                                            modifier = Modifier.testTag("revoke_invite_${invite.id}")
                                        ) {
                                            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Revoca")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (!canViewAudit) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Lock,
                                title = "Registro attività riservato",
                                subtitle = "Solo il Proprietario, Amministratore o i ruoli abilitati possono consultare lo storico modifiche."
                            )
                        }
                    } else if (bundle.auditLogs.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.History,
                                title = "Nessuna modifica registrata",
                                subtitle = "Tutte le azioni di gestione effettuate dai collaboratori appariranno qui."
                            )
                        }
                    } else {
                        items(bundle.auditLogs, key = { it.id }) { log ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = log.actorName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    RoleBadge(ClubRole.fromRaw(log.actorRole))
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = log.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${log.action} · ${formatDateTime(log.createdAt?.toDate()?.time ?: 0L)}",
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

    if (showInviteDialog) {
        CreateInviteDialog(
            isBusy = isBusy,
            onDismiss = { showInviteDialog = false },
            onCreate = { email, role, perms ->
                onCreateInvite(email, role, perms) { code ->
                    showInviteDialog = false
                    generatedCode = code
                }
            }
        )
    }

    generatedCode?.let { code ->
        val deepLink = "fcm://invite/$code"
        AlertDialog(
            onDismissRequest = { generatedCode = null },
            title = { Text("Invito Pronto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Condividi questo codice o link con il collaboratore. Potrà incollarlo nell'app o toccare il link direttamente.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "Codice: $code",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = deepLink,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        shareInviteLink(context, club?.name ?: "Football Club", code, "Collaboratore")
                        generatedCode = null
                    },
                    modifier = Modifier.testTag("dialog_share_invite_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Condividi Link")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        copyToClipboard(context, deepLink)
                        onShowMessage("Link copiato negli appunti")
                        generatedCode = null
                    }
                ) { Text("Copia & Chiudi") }
            }
        )
    }

    editingMember?.let { target ->
        EditMemberPermissionsDialog(
            member = target,
            isBusy = isBusy,
            onDismiss = { editingMember = null },
            onSave = { role, perms ->
                onUpdateMemberPermissions(target, role, perms) {
                    editingMember = null
                }
            }
        )
    }

    removingMember?.let { target ->
        AlertDialog(
            onDismissRequest = { removingMember = null },
            title = { Text("Rimuovi collaboratore") },
            text = { Text("Vuoi revocare l'accesso di ${target.displayName} (${target.roleEnum.labelIt}) da questa società?") },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveMember(target)
                        removingMember = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PitchDanger)
                ) { Text("Rimuovi") }
            },
            dismissButton = {
                TextButton(onClick = { removingMember = null }) { Text("Annulla") }
            }
        )
    }

    revokingInvite?.let { inv ->
        AlertDialog(
            onDismissRequest = { revokingInvite = null },
            title = { Text("Revoca invito") },
            text = { Text("L'invito ${inv.id} non sarà più utilizzabile. Procedere?") },
            confirmButton = {
                Button(
                    onClick = {
                        onRevokeInvite(inv)
                        revokingInvite = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PitchDanger)
                ) { Text("Revoca") }
            },
            dismissButton = {
                TextButton(onClick = { revokingInvite = null }) { Text("Annulla") }
            }
        )
    }
}

@Composable
private fun CreateInviteDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, ClubRole, Map<String, Boolean>) -> Unit
) {
    var byEmail by remember { mutableStateOf(true) }
    var invitedEmail by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(ClubRole.COACH) }
    val permissions = remember {
        mutableStateMapOf<String, Boolean>().apply {
            putAll(ClubRole.COACH.defaultPermissions())
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Invita Collaboratore") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Modalità di invito", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = byEmail,
                        onClick = { byEmail = true },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Via Email") },
                        modifier = Modifier.testTag("invite_mode_email")
                    )
                    FilterChip(
                        selected = !byEmail,
                        onClick = { byEmail = false },
                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Link Aperto") },
                        modifier = Modifier.testTag("invite_mode_link")
                    )
                }
                if (byEmail) {
                    OutlinedTextField(
                        value = invitedEmail,
                        onValueChange = { invitedEmail = it },
                        label = { Text("Email Google del collaboratore *") },
                        placeholder = { Text("es. mister@gmail.com") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invite_email_input")
                    )
                }
                Text("Ruolo", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClubRole.invitableRoles.forEach { role ->
                        val selected = selectedRole == role
                        GlassCard(
                            onClick = {
                                selectedRole = role
                                permissions.clear()
                                permissions.putAll(role.defaultPermissions())
                            },
                            borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(role.labelIt, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(role.shortDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (selected) {
                                    StatusPill("Selezionato", MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                Text("Permessi granulari", style = MaterialTheme.typography.labelLarge)
                PermissionKeys.allKeys.forEach { key ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = PermissionKeys.labelFor(key),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = permissions[key] == true,
                            onCheckedChange = { permissions[key] = it }
                        )
                    }
                }
            }
        },
        confirmButton = {
            val emailValid = !byEmail || (invitedEmail.contains("@") && invitedEmail.contains("."))
            Button(
                onClick = {
                    onCreate(
                        if (byEmail) invitedEmail.trim() else "",
                        selectedRole,
                        permissions.toMap()
                    )
                },
                enabled = !isBusy && emailValid,
                modifier = Modifier.testTag("invite_submit_button")
            ) { Text("Genera Invito") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Annulla") }
        }
    )
}

@Composable
private fun EditMemberPermissionsDialog(
    member: ClubMember,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (ClubRole, Map<String, Boolean>) -> Unit
) {
    var selectedRole by remember { mutableStateOf(member.roleEnum) }
    val permissions = remember {
        mutableStateMapOf<String, Boolean>().apply {
            PermissionKeys.allKeys.forEach { k ->
                put(k, member.permissions[k] == true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Permessi: ${member.displayName}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Ruolo assegnato", style = MaterialTheme.typography.labelLarge)
                ClubRole.invitableRoles.forEach { role ->
                    val selected = selectedRole == role
                    GlassCard(
                        onClick = {
                            selectedRole = role
                            permissions.clear()
                            permissions.putAll(role.defaultPermissions())
                        },
                        borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(role.labelIt, style = MaterialTheme.typography.titleSmall)
                            if (selected) StatusPill("Attivo", MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Text("Personalizzazione individuale", style = MaterialTheme.typography.labelLarge)
                PermissionKeys.allKeys.forEach { key ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = PermissionKeys.labelFor(key),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = permissions[key] == true,
                            onCheckedChange = { permissions[key] = it }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedRole, permissions.toMap()) },
                enabled = !isBusy,
                modifier = Modifier.testTag("save_member_permissions_button")
            ) { Text("Salva Permessi") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Annulla") }
        }
    )
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Invito Football Club Manager", text))
}

private fun shareInviteLink(context: Context, clubName: String, code: String, roleLabel: String) {
    val msg = buildString {
        appendLine("Sei stato invitato a collaborare in $clubName su Football Club Manager!")
        appendLine("Ruolo: ${ClubRole.fromRaw(roleLabel).labelIt}")
        appendLine("Codice invito: $code")
        append("Link diretto: fcm://invite/$code")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, msg)
    }
    context.startActivity(Intent.createChooser(intent, "Condividi invito"))
}
