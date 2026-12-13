package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.ClubSound
import com.example.data.ImageUtils
import com.example.data.model.Club
import com.example.data.model.ClubRole
import com.example.data.model.Invite
import com.example.data.model.PermissionKeys
import com.example.data.model.UserMembership
import com.example.ui.components.AccentColorPicker
import com.example.ui.components.ClubImage
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalClubSound
import com.example.ui.components.RoleBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.PitchDanger
import com.example.ui.viewmodel.ClubBundle
import kotlinx.coroutines.launch

@Composable
fun SettingsClubScreen(
    bundle: ClubBundle,
    memberships: List<UserMembership>,
    userDisplayName: String,
    userEmail: String,
    userPhotoUrl: String?,
    darkThemeEnabled: Boolean,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    currentAccentId: String,
    invitePreview: Invite?,
    isBusy: Boolean,
    isGuestMode: Boolean = false,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectAccent: (String) -> Unit,
    onUpdateClub: (name: String, city: String, stadium: String, season: String, accentId: String, logoUrl: String?, onDone: () -> Unit) -> Unit,
    onSelectClub: (String) -> Unit,
    onLookupInvite: (String) -> Unit,
    onAcceptInvite: (Invite, () -> Unit) -> Unit,
    onClearInvitePreview: () -> Unit,
    onCreateNewClub: (name: String, city: String, stadium: String, season: String, accentId: String, logoUrl: String?, onDone: () -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    val club = bundle.club
    val soundEngine = LocalClubSound.current
    val canEditClub = bundle.currentMember?.roleEnum == ClubRole.OWNER ||
        bundle.currentMember?.hasPermission(PermissionKeys.MANAGE_MEMBERS) == true

    var showEditClubDialog by remember { mutableStateOf(false) }
    var showJoinInviteDialog by remember { mutableStateOf(false) }
    var showCreateClubDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Società & Impostazioni",
                subtitle = "Aspetto, profilo club e account"
            )
        }

        // Club Info Card
        if (club != null) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ClubImage(
                            imageUrl = club.logoUrl,
                            contentDescription = club.name,
                            useDefaultCrestDrawable = true,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = club.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = listOfNotNull(
                                    club.seasonName.takeIf { it.isNotBlank() },
                                    club.city.takeIf { it.isNotBlank() },
                                    club.stadium.takeIf { it.isNotBlank() }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (canEditClub) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { showEditClubDialog = true },
                            modifier = Modifier.testTag("settings_edit_club_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Modifica Dati e Logo Società")
                        }
                    }
                }
            }
        }

        // Theme & Accent Personalization
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Aspetto e Colore d'Accento", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Column {
                            Text("Modalità Scura (Dark Mode)", style = MaterialTheme.typography.bodyLarge)
                            Text("Impostazione principale ad alto contrasto", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = darkThemeEnabled,
                        onCheckedChange = onToggleDarkTheme,
                        modifier = Modifier.testTag("settings_dark_mode_switch")
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text("Colore d'accento personalizzabile", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(10.dp))
                AccentColorPicker(
                    selectedId = currentAccentId,
                    onSelect = { preset -> onSelectAccent(preset.id) }
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Column {
                            Text("Effetti Sonori (Fischio & Gol)", style = MaterialTheme.typography.bodyLarge)
                            Text("Suoni interattivi per azioni e matchday", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = { enabled ->
                            onToggleSound(enabled)
                            if (enabled) soundEngine.play(ClubSound.WHISTLE, force = true)
                        },
                        modifier = Modifier.testTag("settings_sound_switch")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Column {
                            Text("Feedback Aptico", style = MaterialTheme.typography.bodyLarge)
                            Text("Vibrazione tattile su card e lavagna", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = hapticsEnabled,
                        onCheckedChange = onToggleHaptics,
                        modifier = Modifier.testTag("settings_haptics_switch")
                    )
                }
            }
        }

        // Multi-Club Switcher & Join/Create
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Le tue Società (${memberships.size})", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    memberships.forEach { m ->
                        val active = m.clubId == club?.id
                        GlassCard(
                            onClick = { if (!active) onSelectClub(m.clubId) },
                            borderColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ClubImage(
                                    imageUrl = m.clubLogoUrl,
                                    contentDescription = m.clubName,
                                    useDefaultCrestDrawable = true,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.clubName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(ClubRole.fromRaw(m.role).labelIt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (active) StatusPill("Attiva", MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (isGuestMode) {
                    Text(
                        text = "In modalità ospite gestisci una società locale sul dispositivo. Accedi con Google per unirti a società esistenti o sincronizzare più club.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onClearInvitePreview()
                                showJoinInviteDialog = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_join_invite_button")
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Usa Invito")
                        }
                        OutlinedButton(
                            onClick = { showCreateClubDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_create_club_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nuova Società")
                        }
                    }
                }
            }
        }

        // User Account & Sign Out
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ClubImage(
                        imageUrl = userPhotoUrl,
                        contentDescription = userDisplayName,
                        fallbackText = userDisplayName,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(userDisplayName, style = MaterialTheme.typography.titleMedium)
                        Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    bundle.currentMember?.let { RoleBadge(it.roleEnum) }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isGuestMode) MaterialTheme.colorScheme.primaryContainer else PitchDanger.copy(alpha = 0.16f),
                        contentColor = if (isGuestMode) MaterialTheme.colorScheme.primary else PitchDanger
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGuestMode) "Esci / Accedi con Google" else "Esci dall'Account",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (showEditClubDialog && club != null) {
        ClubFormDialog(
            title = "Modifica Società",
            initialClub = club,
            initialAccent = currentAccentId,
            isBusy = isBusy,
            onDismiss = { showEditClubDialog = false },
            onSave = { name, city, stadium, season, accent, logo ->
                onUpdateClub(name, city, stadium, season, accent, logo) {
                    showEditClubDialog = false
                }
            }
        )
    }

    if (showCreateClubDialog) {
        ClubFormDialog(
            title = "Crea Nuova Società",
            initialClub = null,
            initialAccent = currentAccentId,
            isBusy = isBusy,
            onDismiss = { showCreateClubDialog = false },
            onSave = { name, city, stadium, season, accent, logo ->
                onCreateNewClub(name, city, stadium, season, accent, logo) {
                    showCreateClubDialog = false
                }
            }
        )
    }

    if (showJoinInviteDialog) {
        JoinInviteDialog(
            invitePreview = invitePreview,
            isBusy = isBusy,
            onDismiss = {
                onClearInvitePreview()
                showJoinInviteDialog = false
            },
            onLookup = onLookupInvite,
            onAccept = { inv ->
                onAcceptInvite(inv) {
                    showJoinInviteDialog = false
                }
            }
        )
    }
}

@Composable
private fun ClubFormDialog(
    title: String,
    initialClub: Club?,
    initialAccent: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, city: String, stadium: String, season: String, accent: String, logo: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initialClub?.name ?: "") }
    var city by remember { mutableStateOf(initialClub?.city ?: "") }
    var stadium by remember { mutableStateOf(initialClub?.stadium ?: "") }
    var seasonName by remember { mutableStateOf(initialClub?.seasonName ?: "2026/2027") }
    var accentId by remember { mutableStateOf(initialClub?.accentColorId ?: initialAccent) }
    var logoUrl by remember { mutableStateOf(initialClub?.logoUrl ?: "") }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = ImageUtils.encodeUriToDataUri(context, uri)
                if (encoded != null) logoUrl = encoded
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .clickable {
                                logoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        ClubImage(
                            imageUrl = logoUrl.ifBlank { null },
                            contentDescription = "Logo società",
                            useDefaultCrestDrawable = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            logoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cambia Logo")
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome società *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("Città") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stadium,
                    onValueChange = { stadium = it },
                    label = { Text("Campo / Stadio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = seasonName,
                    onValueChange = { seasonName = it },
                    label = { Text("Stagione") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Colore d'accento", style = MaterialTheme.typography.labelLarge)
                AccentColorPicker(
                    selectedId = accentId,
                    onSelect = { accentId = it.id }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), city.trim(), stadium.trim(), seasonName.trim(), accentId, logoUrl.ifBlank { null }) },
                enabled = !isBusy && name.trim().length >= 2
            ) { Text("Salva") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Annulla") }
        }
    )
}

@Composable
private fun JoinInviteDialog(
    invitePreview: Invite?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onLookup: (String) -> Unit,
    onAccept: (Invite) -> Unit
) {
    var rawCode by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Unisciti a una Società") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = rawCode,
                    onValueChange = { rawCode = extractInviteCode(it) },
                    label = { Text("Codice o link di invito") },
                    placeholder = { Text("es. FCM8K2P9") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onLookup(extractInviteCode(rawCode)) },
                    enabled = !isBusy && extractInviteCode(rawCode).length >= 4,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Verifica Codice")
                }
                if (invitePreview != null) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = MaterialTheme.colorScheme.primary
                    ) {
                        Text(invitePreview.clubName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        RoleBadge(ClubRole.fromRaw(invitePreview.role))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Invitato da ${invitePreview.invitedByName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (invitePreview != null) {
                Button(
                    onClick = { onAccept(invitePreview) },
                    enabled = !isBusy
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Entra")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Chiudi") }
        }
    )
}
