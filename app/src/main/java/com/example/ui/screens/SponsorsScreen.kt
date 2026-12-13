package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Phone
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ImageUtils
import com.example.data.model.PermissionKeys
import com.example.data.model.Sponsor
import com.example.data.model.SponsorTier
import com.example.ui.components.ClubImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.PitchDanger
import com.example.ui.theme.PitchInfo
import com.example.ui.theme.PitchWarning
import com.example.ui.viewmodel.ClubBundle
import kotlinx.coroutines.launch

@Composable
fun SponsorsScreen(
    bundle: ClubBundle,
    isBusy: Boolean,
    onSaveSponsor: (Sponsor, () -> Unit) -> Unit,
    onDeleteSponsor: (Sponsor) -> Unit
) {
    val canManage = bundle.currentMember?.hasPermission(PermissionKeys.MANAGE_SPONSORS) == true
    val context = LocalContext.current

    var selectedTier by rememberSaveable { mutableStateOf<String?>(null) }
    var editingSponsor by remember { mutableStateOf<Sponsor?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deletingSponsor by remember { mutableStateOf<Sponsor?>(null) }

    val filtered = bundle.sponsors.filter {
        selectedTier == null || it.tier == selectedTier
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = {
                        editingSponsor = null
                        showForm = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_sponsor_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Aggiungi sponsor")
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
                    title = "Sponsor & Partner",
                    subtitle = "${bundle.sponsors.size} partnership attive"
                )
            }

            if (!canManage) {
                item {
                    ReadOnlyNoticeBanner("Sola lettura: non hai i permessi per modificare gli sponsor della società.")
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTier == null,
                            onClick = { selectedTier = null },
                            label = { Text("Tutti (${bundle.sponsors.size})") }
                        )
                    }
                    items(SponsorTier.entries) { tier ->
                        FilterChip(
                            selected = selectedTier == tier.name,
                            onClick = {
                                selectedTier = if (selectedTier == tier.name) null else tier.name
                            },
                            label = { Text(tier.labelIt) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Handshake,
                        title = "Nessuno sponsor registrato",
                        subtitle = "Aggiungi i partner della società con logo, tipologia e contatti diretti.",
                        actionLabel = if (canManage) "Aggiungi Sponsor" else null,
                        onAction = if (canManage) {
                            {
                                editingSponsor = null
                                showForm = true
                            }
                        } else null
                    )
                }
            } else {
                item {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val twoCols = maxWidth >= 680.dp
                        if (twoCols) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                filtered.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        pair.forEach { sp ->
                                            SponsorCard(
                                                sponsor = sp,
                                                canManage = canManage,
                                                onEdit = {
                                                    editingSponsor = sp
                                                    showForm = true
                                                },
                                                onDelete = { deletingSponsor = sp },
                                                onEmail = { email ->
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))
                                                    }
                                                },
                                                onPhone = { phone ->
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                                    }
                                                },
                                                onWeb = { url ->
                                                    val normalized = if (url.startsWith("http")) url else "https://$url"
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                filtered.forEach { sp ->
                                    SponsorCard(
                                        sponsor = sp,
                                        canManage = canManage,
                                        onEdit = {
                                            editingSponsor = sp
                                            showForm = true
                                        },
                                        onDelete = { deletingSponsor = sp },
                                        onEmail = { email ->
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))
                                            }
                                        },
                                        onPhone = { phone ->
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                            }
                                        },
                                        onWeb = { url ->
                                            val normalized = if (url.startsWith("http")) url else "https://$url"
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        SponsorFormDialog(
            initial = editingSponsor,
            isBusy = isBusy,
            onDismiss = { showForm = false },
            onSave = { sp ->
                onSaveSponsor(sp) { showForm = false }
            }
        )
    }

    deletingSponsor?.let { sp ->
        AlertDialog(
            onDismissRequest = { deletingSponsor = null },
            title = { Text("Elimina sponsor") },
            text = { Text("Rimuovere \"${sp.name}\" dalla lista sponsor?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSponsor(sp)
                        deletingSponsor = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PitchDanger)
                ) { Text("Elimina") }
            },
            dismissButton = {
                TextButton(onClick = { deletingSponsor = null }) { Text("Annulla") }
            }
        )
    }
}

@Composable
private fun SponsorCard(
    sponsor: Sponsor,
    canManage: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onEmail: (String) -> Unit,
    onPhone: (String) -> Unit,
    onWeb: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tierColor = when (sponsor.tierEnum) {
        SponsorTier.MAIN -> MaterialTheme.colorScheme.primary
        SponsorTier.TECHNICAL -> PitchInfo
        SponsorTier.GOLD -> PitchWarning
        SponsorTier.SUPPORTER -> Color(0xFFA78BFA)
    }
    GlassCard(modifier = modifier.testTag("sponsor_card_${sponsor.id}")) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ClubImage(
                imageUrl = sponsor.logoUrl,
                contentDescription = sponsor.name,
                fallbackText = sponsor.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                StatusPill(label = sponsor.tierEnum.labelIt, color = tierColor)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = sponsor.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (canManage) {
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Modifica sponsor", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Elimina sponsor", tint = PitchDanger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        if (sponsor.description.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = sponsor.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (sponsor.contactName.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Referente: ${sponsor.contactName}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (sponsor.contactEmail.isNotBlank() || sponsor.contactPhone.isNotBlank() || sponsor.websiteUrl.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (sponsor.contactEmail.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onEmail(sponsor.contactEmail) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = "Email sponsor", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Email", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (sponsor.contactPhone.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onPhone(sponsor.contactPhone) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Phone, contentDescription = "Chiama sponsor", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Chiama", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (sponsor.websiteUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onWeb(sponsor.websiteUrl) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = "Sito sponsor", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sito", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun SponsorFormDialog(
    initial: Sponsor?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (Sponsor) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var tier by remember { mutableStateOf(initial?.tierEnum ?: SponsorTier.SUPPORTER) }
    var logoUrl by remember { mutableStateOf(initial?.logoUrl ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var contactName by remember { mutableStateOf(initial?.contactName ?: "") }
    var contactEmail by remember { mutableStateOf(initial?.contactEmail ?: "") }
    var contactPhone by remember { mutableStateOf(initial?.contactPhone ?: "") }
    var websiteUrl by remember { mutableStateOf(initial?.websiteUrl ?: "") }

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
        title = { Text(if (initial == null) "Nuovo Sponsor" else "Modifica Sponsor") },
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
                            .size(60.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                logoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("sponsor_logo_picker")
                    ) {
                        ClubImage(
                            imageUrl = logoUrl.ifBlank { null },
                            contentDescription = "Logo sponsor",
                            fallbackIcon = Icons.Rounded.AddPhotoAlternate,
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
                        Text("Carica Logo")
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome Azienda / Sponsor *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sponsor_name_input")
                )
                Text("Livello Partnership", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SponsorTier.entries) { t ->
                        FilterChip(
                            selected = tier == t,
                            onClick = { tier = t },
                            label = { Text(t.labelIt) }
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrizione partnership") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactName,
                    onValueChange = { contactName = it },
                    label = { Text("Referente") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactEmail,
                    onValueChange = { contactEmail = it },
                    label = { Text("Email contatto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it },
                    label = { Text("Telefono") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = websiteUrl,
                    onValueChange = { websiteUrl = it },
                    label = { Text("Sito web") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = initial ?: Sponsor()
                    onSave(
                        base.copy(
                            name = name.trim(),
                            tier = tier.name,
                            logoUrl = logoUrl.trim().ifBlank { null },
                            description = description.trim(),
                            contactName = contactName.trim(),
                            contactEmail = contactEmail.trim(),
                            contactPhone = contactPhone.trim(),
                            websiteUrl = websiteUrl.trim()
                        )
                    )
                },
                enabled = !isBusy && name.isNotBlank(),
                modifier = Modifier.testTag("sponsor_save_button")
            ) { Text("Salva") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Annulla") }
        }
    )
}
