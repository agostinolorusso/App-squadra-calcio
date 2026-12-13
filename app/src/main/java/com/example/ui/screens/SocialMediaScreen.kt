package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ImageUtils
import com.example.data.model.ClubMember
import com.example.data.model.PermissionKeys
import com.example.data.model.SocialPlatform
import com.example.data.model.SocialPost
import com.example.data.model.SocialStatus
import com.example.ui.components.ClubImage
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
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun SocialMediaScreen(
    bundle: ClubBundle,
    isBusy: Boolean,
    onSavePost: (SocialPost, () -> Unit) -> Unit,
    onUpdateStatus: (SocialPost, SocialStatus) -> Unit,
    onDeletePost: (SocialPost) -> Unit
) {
    val canManage = bundle.currentMember?.hasPermission(PermissionKeys.MANAGE_SOCIAL) == true
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedPlatform by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedStatus by rememberSaveable { mutableStateOf<String?>(null) }
    var editingPost by remember { mutableStateOf<SocialPost?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deletingPost by remember { mutableStateOf<SocialPost?>(null) }

    val posts = bundle.socialPosts.filter { post ->
        val platOk = selectedPlatform == null || post.platform == selectedPlatform
        val statusOk = selectedStatus == null || post.status == selectedStatus
        platOk && statusOk
    }

    val scheduledPosts = posts
        .filter { it.scheduledAtMillis > 0L || it.statusEnum == SocialStatus.APPROVED || it.statusEnum == SocialStatus.PUBLISHED }
        .sortedBy { if (it.scheduledAtMillis > 0L) it.scheduledAtMillis else Long.MAX_VALUE }

    val archivePosts = posts.filter { !it.mediaUrl.isNullOrBlank() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = {
                        editingPost = null
                        showForm = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_social_post_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Nuovo contenuto social")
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
                    title = "Gestione Social Media",
                    subtitle = "${bundle.socialPosts.size} contenuti in pipeline"
                )
            }

            if (!canManage) {
                item {
                    ReadOnlyNoticeBanner("Sola lettura: la pianificazione e approvazione dei contenuti è riservata al Social Media Manager e agli amministratori.")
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
                        text = { Text("Calendario") },
                        modifier = Modifier.testTag("social_tab_calendar")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Idee & Workflow") },
                        modifier = Modifier.testTag("social_tab_workflow")
                    )
                    Tab(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        text = { Text("Archivio Grafiche") },
                        modifier = Modifier.testTag("social_tab_archive")
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedPlatform == null,
                            onClick = { selectedPlatform = null },
                            label = { Text("Tutte le piattaforme") }
                        )
                    }
                    items(SocialPlatform.entries) { plat ->
                        FilterChip(
                            selected = selectedPlatform == plat.name,
                            onClick = {
                                selectedPlatform = if (selectedPlatform == plat.name) null else plat.name
                            },
                            label = { Text(plat.labelIt) }
                        )
                    }
                }
            }

            if (activeTab == 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedStatus == null,
                                onClick = { selectedStatus = null },
                                label = { Text("Tutti gli stati") }
                            )
                        }
                        items(SocialStatus.entries) { st ->
                            FilterChip(
                                selected = selectedStatus == st.name,
                                onClick = {
                                    selectedStatus = if (selectedStatus == st.name) null else st.name
                                },
                                label = { Text(st.labelIt) }
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    val list = if (scheduledPosts.isNotEmpty()) scheduledPosts else posts
                    if (list.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Share,
                                title = "Nessun post pianificato",
                                subtitle = "Organizza il calendario editoriale e assegna le grafiche al team.",
                                actionLabel = if (canManage) "Crea Contenuto" else null,
                                onAction = if (canManage) {
                                    {
                                        editingPost = null
                                        showForm = true
                                    }
                                } else null
                            )
                        }
                    } else {
                        items(list, key = { it.id }) { post ->
                            SocialPostCard(
                                post = post,
                                canManage = canManage,
                                onEdit = {
                                    editingPost = post
                                    showForm = true
                                },
                                onAdvanceStatus = { next -> onUpdateStatus(post, next) },
                                onDelete = { deletingPost = post }
                            )
                        }
                    }
                }
                1 -> {
                    if (posts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Share,
                                title = "Nessuna idea o contenuto",
                                subtitle = "Aggiungi una nuova idea di post, assegnala a un collaboratore e segui l'approvazione.",
                                actionLabel = if (canManage) "Nuova Idea" else null,
                                onAction = if (canManage) {
                                    {
                                        editingPost = null
                                        showForm = true
                                    }
                                } else null
                            )
                        }
                    } else {
                        items(posts, key = { it.id }) { post ->
                            SocialPostCard(
                                post = post,
                                canManage = canManage,
                                onEdit = {
                                    editingPost = post
                                    showForm = true
                                },
                                onAdvanceStatus = { next -> onUpdateStatus(post, next) },
                                onDelete = { deletingPost = post }
                            )
                        }
                    }
                }
                else -> {
                    if (archivePosts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.PhotoLibrary,
                                title = "Archivio grafiche vuoto",
                                subtitle = "Carica immagini o grafiche nei contenuti social per raccoglierle automaticamente qui.",
                                actionLabel = if (canManage) "Carica Grafica" else null,
                                onAction = if (canManage) {
                                    {
                                        editingPost = null
                                        showForm = true
                                    }
                                } else null
                            )
                        }
                    } else {
                        item {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val cols = if (maxWidth >= 680.dp) 3 else 2
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    archivePosts.chunked(cols).forEach { rowPosts ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            rowPosts.forEach { post ->
                                                GlassCard(
                                                    modifier = Modifier.weight(1f),
                                                    onClick = if (canManage) {
                                                        {
                                                            editingPost = post
                                                            showForm = true
                                                        }
                                                    } else null
                                                ) {
                                                    ClubImage(
                                                        imageUrl = post.mediaUrl,
                                                        contentDescription = post.title,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(1f)
                                                            .clip(MaterialTheme.shapes.small)
                                                    )
                                                    Spacer(Modifier.height(8.dp))
                                                    Text(
                                                        text = post.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = "${post.platformEnum.labelIt} · ${post.statusEnum.labelIt}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            repeat(cols - rowPosts.size) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        SocialPostFormDialog(
            initial = editingPost,
            members = bundle.members,
            isBusy = isBusy,
            onDismiss = { showForm = false },
            onSave = { post ->
                onSavePost(post) { showForm = false }
            }
        )
    }

    deletingPost?.let { post ->
        AlertDialog(
            onDismissRequest = { deletingPost = null },
            title = { Text("Elimina contenuto") },
            text = { Text("Eliminare \"${post.title}\" dal piano editoriale?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePost(post)
                        deletingPost = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PitchDanger)
                ) { Text("Elimina") }
            },
            dismissButton = {
                TextButton(onClick = { deletingPost = null }) { Text("Annulla") }
            }
        )
    }
}

@Composable
private fun SocialPostCard(
    post: SocialPost,
    canManage: Boolean,
    onEdit: () -> Unit,
    onAdvanceStatus: (SocialStatus) -> Unit,
    onDelete: () -> Unit
) {
    val stColor = socialStatusColor(post.statusEnum)
    val nextStatus = when (post.statusEnum) {
        SocialStatus.IDEA -> SocialStatus.TO_CREATE
        SocialStatus.TO_CREATE -> SocialStatus.IN_REVIEW
        SocialStatus.IN_REVIEW -> SocialStatus.APPROVED
        SocialStatus.APPROVED -> SocialStatus.PUBLISHED
        SocialStatus.PUBLISHED -> null
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("social_post_card_${post.id}"),
        onClick = if (canManage) onEdit else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(label = post.platformEnum.labelIt, color = Color(0xFFF472B6))
                StatusPill(label = post.statusEnum.labelIt, color = stColor)
            }
            if (canManage) {
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Modifica post", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Elimina post", tint = PitchDanger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!post.mediaUrl.isNullOrBlank()) {
                ClubImage(
                    imageUrl = post.mediaUrl,
                    contentDescription = post.title,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(MaterialTheme.shapes.small)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (post.caption.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = post.caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                if (post.scheduledAtMillis > 0L) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = formatDateTime(post.scheduledAtMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (post.assignedToName.isNotBlank()) {
                    Text(
                        text = "Assegnato a: ${post.assignedToName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (canManage && nextStatus != null) {
                OutlinedButton(
                    onClick = { onAdvanceStatus(nextStatus) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("social_advance_${post.id}")
                ) {
                    Text(nextStatus.labelIt, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Avanza stato", modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SocialPostFormDialog(
    initial: SocialPost?,
    members: List<ClubMember>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (SocialPost) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(initial?.title ?: "") }
    var caption by remember { mutableStateOf(initial?.caption ?: "") }
    var platform by remember { mutableStateOf(initial?.platformEnum ?: SocialPlatform.INSTAGRAM) }
    var status by remember { mutableStateOf(initial?.statusEnum ?: SocialStatus.IDEA) }
    var scheduledMillis by remember { mutableStateOf(initial?.scheduledAtMillis ?: (System.currentTimeMillis() + 86_400_000L)) }
    var mediaUrl by remember { mutableStateOf(initial?.mediaUrl ?: "") }
    var assignedMember by remember {
        mutableStateOf(members.firstOrNull { it.userId == initial?.assignedToUid })
    }
    var assigneeExpanded by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = ImageUtils.encodeUriToDataUri(context, uri)
                if (encoded != null) mediaUrl = encoded
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(if (initial == null) "Nuovo Contenuto Social" else "Modifica Contenuto") },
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
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                mediaPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        ClubImage(
                            imageUrl = mediaUrl.ifBlank { null },
                            contentDescription = "Grafica post",
                            fallbackIcon = Icons.Rounded.AddPhotoAlternate,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            mediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Text(if (mediaUrl.isBlank()) "Allega Grafica" else "Cambia Grafica")
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titolo contenuto *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("social_title_input")
                )
                Text("Piattaforma", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SocialPlatform.entries) { p ->
                        FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p.labelIt) })
                    }
                }
                Text("Stato Workflow", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SocialStatus.entries) { s ->
                        FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.labelIt) })
                    }
                }
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = if (scheduledMillis > 0L) scheduledMillis else System.currentTimeMillis()
                        }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                TimePickerDialog(
                                    context,
                                    { _, h, min ->
                                        cal.set(y, m, d, h, min, 0)
                                        scheduledMillis = cal.timeInMillis
                                    },
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE),
                                    true
                                ).show()
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pubblicazione: ${formatDateTime(scheduledMillis)}")
                }
                ExposedDropdownMenuBox(
                    expanded = assigneeExpanded,
                    onExpandedChange = { assigneeExpanded = !assigneeExpanded }
                ) {
                    OutlinedTextField(
                        value = assignedMember?.displayName ?: "Nessuno assegnato",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Assegna a collaboratore") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = assigneeExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = assigneeExpanded,
                        onDismissRequest = { assigneeExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Nessuno assegnato") },
                            onClick = {
                                assignedMember = null
                                assigneeExpanded = false
                            }
                        )
                        members.forEach { member ->
                            DropdownMenuItem(
                                text = { Text("${member.displayName} (${member.roleEnum.labelIt})") },
                                onClick = {
                                    assignedMember = member
                                    assigneeExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Copy / Didascalia") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Note grafiche / briefing") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = initial ?: SocialPost()
                    onSave(
                        base.copy(
                            title = title.trim(),
                            caption = caption.trim(),
                            platform = platform.name,
                            status = status.name,
                            scheduledAtMillis = scheduledMillis,
                            mediaUrl = mediaUrl.trim().ifBlank { null },
                            assignedToUid = assignedMember?.userId ?: "",
                            assignedToName = assignedMember?.displayName ?: "",
                            notes = notes.trim()
                        )
                    )
                },
                enabled = !isBusy && title.isNotBlank(),
                modifier = Modifier.testTag("social_save_button")
            ) { Text("Salva") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Annulla") }
        }
    )
}

private fun socialStatusColor(status: SocialStatus): Color = when (status) {
    SocialStatus.IDEA -> Color(0xFFA78BFA)
    SocialStatus.TO_CREATE -> PitchWarning
    SocialStatus.IN_REVIEW -> PitchInfo
    SocialStatus.APPROVED -> Color(0xFF34D399)
    SocialStatus.PUBLISHED -> PitchSuccess
}
