package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.ImageUtils
import com.example.data.model.ClubRole
import com.example.data.model.Invite
import com.example.data.model.PermissionKeys
import com.example.ui.components.AccentColorPicker
import com.example.ui.components.ClubImage
import com.example.ui.components.GlassCard
import com.example.ui.components.RoleBadge
import kotlinx.coroutines.launch

@Composable
fun OnboardingWorkspaceScreen(
    userDisplayName: String,
    userEmail: String,
    initialInviteCode: String?,
    invitePreview: Invite?,
    isBusy: Boolean,
    onLookupInvite: (String) -> Unit,
    onAcceptInvite: (Invite) -> Unit,
    onCreateClub: (name: String, city: String, stadium: String, season: String, accentId: String, logoUrl: String?) -> Unit,
    onSignOut: () -> Unit,
    onAccentPreview: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(if (!initialInviteCode.isNullOrBlank()) 1 else 0) }
    var clubName by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var stadium by remember { mutableStateOf("") }
    var seasonName by remember { mutableStateOf("2026/2027") }
    var accentId by remember { mutableStateOf("emerald") }
    var logoDataUri by remember { mutableStateOf<String?>(null) }

    var inviteCodeInput by remember { mutableStateOf(initialInviteCode.orEmpty()) }

    LaunchedEffect(initialInviteCode) {
        if (!initialInviteCode.isNullOrBlank()) {
            selectedTab = 1
            inviteCodeInput = initialInviteCode
            onLookupInvite(initialInviteCode)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                scope.launch {
                    logoDataUri = ImageUtils.encodeUriToDataUri(context, uri)
                }
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 560.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Benvenuto, ${userDisplayName.substringBefore(" ")}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("onboarding_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Esci",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.clip(MaterialTheme.shapes.small)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Crea Società") },
                    modifier = Modifier.testTag("tab_create_club")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Usa Codice Invito") },
                    modifier = Modifier.testTag("tab_join_invite")
                )
            }

            Spacer(Modifier.height(20.dp))

            if (selectedTab == 0) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Configura la tua società",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Sarai registrato come Proprietario con controllo completo su collaboratori, permessi e moduli.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("pick_club_logo_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            ClubImage(
                                imageUrl = logoDataUri,
                                contentDescription = "Logo club",
                                useDefaultCrestDrawable = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(if (logoDataUri == null) "Carica Logo" else "Cambia Logo")
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = clubName,
                        onValueChange = { clubName = it },
                        label = { Text("Nome società *") },
                        placeholder = { Text("es. ASD Atletico Milano") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("club_name_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("Città") },
                            placeholder = { Text("Milano") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = seasonName,
                            onValueChange = { seasonName = it },
                            label = { Text("Stagione") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = stadium,
                        onValueChange = { stadium = it },
                        label = { Text("Campo / Centro sportivo") },
                        placeholder = { Text("es. Centro Sportivo Comunale") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Colore d'accento",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    AccentColorPicker(
                        selectedId = accentId,
                        onSelect = { preset ->
                            accentId = preset.id
                            onAccentPreview(preset.id)
                        }
                    )

                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = {
                            onCreateClub(clubName, city, stadium, seasonName, accentId, logoDataUri)
                        },
                        enabled = !isBusy && clubName.trim().length >= 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("create_club_submit_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.Shield, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Crea Società e Inizia", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Entra con codice o link d'invito",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Inserisci il codice a 8 caratteri o incolla il link ricevuto dal Proprietario o Amministratore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = inviteCodeInput,
                        onValueChange = { raw ->
                            val extracted = extractInviteCode(raw)
                            inviteCodeInput = extracted
                        },
                        label = { Text("Codice o link di invito") },
                        placeholder = { Text("es. FCM8K2P9 o fcm://invite/...") },
                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invite_code_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onLookupInvite(extractInviteCode(inviteCodeInput)) },
                        enabled = !isBusy && extractInviteCode(inviteCodeInput).length >= 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("verify_invite_button")
                    ) {
                        Text("Verifica Invito")
                    }
                }

                if (invitePreview != null) {
                    Spacer(Modifier.height(16.dp))
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ClubImage(
                                imageUrl = invitePreview.clubLogoUrl,
                                contentDescription = invitePreview.clubName,
                                useDefaultCrestDrawable = true,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = invitePreview.clubName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Invitato da ${invitePreview.invitedByName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RoleBadge(ClubRole.fromRaw(invitePreview.role))
                        }

                        Spacer(Modifier.height(12.dp))
                        val enabledPerms = invitePreview.permissions.filterValues { it }.keys
                            .map { PermissionKeys.labelFor(it) }
                        Text(
                            text = "Permessi assegnati (${enabledPerms.size}): ${enabledPerms.joinToString(", ").ifBlank { "Accesso base" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { onAcceptInvite(invitePreview) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("accept_invite_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Accetta Invito ed Entra", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

fun extractInviteCode(raw: String): String {
    val trimmed = raw.trim()
    val fromQuery = Regex("[?&]code=([A-Za-z0-9_\\-]+)").find(trimmed)?.groupValues?.getOrNull(1)
    if (!fromQuery.isNullOrBlank()) return fromQuery.uppercase()
    val fromPath = Regex("invite/([A-Za-z0-9_\\-]+)").find(trimmed)?.groupValues?.getOrNull(1)
    if (!fromPath.isNullOrBlank()) return fromPath.uppercase()
    return trimmed.uppercase()
}
