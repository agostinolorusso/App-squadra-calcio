package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Stadium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ClubEvent
import com.example.data.model.ClubRole
import com.example.data.model.EventType
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.AnimatedEntrance
import com.example.ui.components.ClubImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.PulsingLiveDot
import com.example.ui.components.RoleBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDateTime
import com.example.ui.theme.PitchDanger
import com.example.ui.theme.PitchInfo
import com.example.ui.theme.PitchSuccess
import com.example.ui.theme.PitchWarning
import com.example.ui.viewmodel.ClubBundle

@Composable
fun DashboardScreen(
    bundle: ClubBundle,
    currentUserId: String,
    onNavigateToSquad: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToCallUps: (String?) -> Unit,
    onNavigateToTactics: () -> Unit,
    onNavigateToFinanceKit: () -> Unit,
    onNavigateToStats: () -> Unit,
    onNavigateToComms: () -> Unit,
    onNavigateToSponsors: () -> Unit,
    onNavigateToSocial: () -> Unit,
    onNavigateToTeam: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val club = bundle.club ?: return
    val role = bundle.currentMember?.roleEnum ?: ClubRole.COLLABORATOR
    val now = System.currentTimeMillis()

    val nextMatch = bundle.events
        .filter { it.isMatchLike && !it.completed && it.dateTimeMillis >= now - 3_600_000L }
        .minByOrNull { it.dateTimeMillis }

    val latestResults = bundle.events
        .filter { it.isMatchLike && it.completed }
        .sortedByDescending { it.dateTimeMillis }
        .take(3)

    val upcomingTrainings = bundle.events
        .filter { it.typeEnum == EventType.TRAINING && it.dateTimeMillis >= now - 3_600_000L }
        .sortedBy { it.dateTimeMillis }
        .take(3)

    val recentComms = bundle.communications.take(3)
    val recentAudit = bundle.auditLogs.take(5)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Club Hero Header
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToSettings)
                    .testTag("dashboard_club_header")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    MaterialTheme.colorScheme.surfaceContainer
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ClubImage(
                            imageUrl = club.logoUrl,
                            contentDescription = club.name,
                            useDefaultCrestDrawable = true,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = club.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = listOfNotNull(
                                    club.seasonName.takeIf { it.isNotBlank() },
                                    club.city.takeIf { it.isNotBlank() },
                                    club.stadium.takeIf { it.isNotBlank() }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            RoleBadge(role = role)
                        }
                    }
                }
            }
        }

        // 2. KPI Metrics Row (Adaptive)
        item {
            AnimatedEntrance(delayMillis = 50) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val twoCol = maxWidth < 680.dp
                    if (twoCol) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiTile(
                                    label = "Giocatori in Rosa",
                                    value = bundle.players.size.toString(),
                                    numericValue = bundle.players.size,
                                    icon = Icons.Rounded.Groups,
                                    accent = MaterialTheme.colorScheme.primary,
                                    onClick = onNavigateToSquad,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiTile(
                                    label = "Punti Stagione",
                                    value = "${bundle.seasonStats.points}",
                                    numericValue = bundle.seasonStats.points,
                                    subtitle = "${bundle.seasonStats.wins}V · ${bundle.seasonStats.draws}N · ${bundle.seasonStats.losses}P",
                                    icon = Icons.Rounded.BarChart,
                                    accent = PitchInfo,
                                    onClick = onNavigateToStats,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiTile(
                                    label = "Gol Fatti / Subiti",
                                    value = "${bundle.seasonStats.goalsFor} : ${bundle.seasonStats.goalsAgainst}",
                                    subtitle = "Diff. ${if (bundle.seasonStats.goalDifference >= 0) "+" else ""}${bundle.seasonStats.goalDifference}",
                                    icon = Icons.Rounded.SportsSoccer,
                                    accent = PitchSuccess,
                                    onClick = onNavigateToStats,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiTile(
                                    label = "Avvisi Non Letti",
                                    value = bundle.unreadCommunicationsCount.toString(),
                                    numericValue = bundle.unreadCommunicationsCount,
                                    subtitle = "${bundle.members.size} collaboratori",
                                    icon = Icons.Rounded.Campaign,
                                    accent = if (bundle.unreadCommunicationsCount > 0) PitchWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = onNavigateToComms,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KpiTile(
                                label = "Giocatori in Rosa",
                                value = bundle.players.size.toString(),
                                numericValue = bundle.players.size,
                                icon = Icons.Rounded.Groups,
                                accent = MaterialTheme.colorScheme.primary,
                                onClick = onNavigateToSquad,
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                label = "Punti Stagione",
                                value = "${bundle.seasonStats.points}",
                                numericValue = bundle.seasonStats.points,
                                subtitle = "${bundle.seasonStats.wins}V · ${bundle.seasonStats.draws}N · ${bundle.seasonStats.losses}P",
                                icon = Icons.Rounded.BarChart,
                                accent = PitchInfo,
                                onClick = onNavigateToStats,
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                label = "Gol Fatti / Subiti",
                                value = "${bundle.seasonStats.goalsFor} : ${bundle.seasonStats.goalsAgainst}",
                                subtitle = "Diff. ${if (bundle.seasonStats.goalDifference >= 0) "+" else ""}${bundle.seasonStats.goalDifference}",
                                icon = Icons.Rounded.SportsSoccer,
                                accent = PitchSuccess,
                                onClick = onNavigateToStats,
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                label = "Avvisi Non Letti",
                                value = bundle.unreadCommunicationsCount.toString(),
                                numericValue = bundle.unreadCommunicationsCount,
                                subtitle = "${bundle.members.size} collaboratori",
                                icon = Icons.Rounded.Campaign,
                                accent = if (bundle.unreadCommunicationsCount > 0) PitchWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                                onClick = onNavigateToComms,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 3. Quick Module Access Rail
        item {
            AnimatedEntrance(delayMillis = 110) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        QuickActionPill("Lavagna Tattica", Icons.Rounded.Sports, onNavigateToTactics)
                    }
                    item {
                        QuickActionPill("Tesoreria & Kit", Icons.Rounded.AccountBalanceWallet, onNavigateToFinanceKit)
                    }
                    item {
                        QuickActionPill("Convocazioni", Icons.Rounded.Checklist) { onNavigateToCallUps(nextMatch?.id) }
                    }
                    item {
                        QuickActionPill("Statistiche", Icons.Rounded.BarChart, onNavigateToStats)
                    }
                    item {
                        QuickActionPill("Collaboratori", Icons.Rounded.ManageAccounts, onNavigateToTeam)
                    }
                    item {
                        QuickActionPill("Sponsor", Icons.Rounded.Handshake, onNavigateToSponsors)
                    }
                    item {
                        QuickActionPill("Social Media", Icons.Rounded.Share, onNavigateToSocial)
                    }
                }
            }
        }

        // 4. Next Match Card
        item {
            AnimatedEntrance(delayMillis = 160) {
                Column {
                    SectionHeader(
                        title = "Prossima Partita",
                        actionLabel = "Calendario",
                        onAction = onNavigateToCalendar
                    )
                    Spacer(Modifier.height(8.dp))
                    if (nextMatch == null) {
                        EmptyStateCard(
                            icon = Icons.Rounded.Stadium,
                            title = "Nessuna partita programmata",
                            subtitle = "Aggiungi la prossima sfida nel calendario per preparare le convocazioni.",
                            actionLabel = "Apri Calendario",
                            onAction = onNavigateToCalendar
                        )
                    } else {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PulsingLiveDot(color = MaterialTheme.colorScheme.primary)
                                    StatusPill(
                                        label = if (nextMatch.homeMatch) "IN CASA" else "TRASFERTA",
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = formatDateTime(nextMatch.dateTimeMillis),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (nextMatch.opponent.isNotBlank()) "vs ${nextMatch.opponent}" else nextMatch.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (nextMatch.venue.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = nextMatch.venue,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Convocati: ${nextMatch.calledUpIds.size} giocatori",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { onNavigateToCallUps(nextMatch.id) },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("dashboard_next_match_callups_button")
                        ) {
                            Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Convocazioni", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
            }
        }

        // 5. Latest Results & Upcoming Trainings (Side-by-side on wide screens)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 700.dp
                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            LatestResultsBlock(latestResults, onNavigateToCalendar)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            UpcomingTrainingsBlock(upcomingTrainings, onNavigateToCalendar)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        LatestResultsBlock(latestResults, onNavigateToCalendar)
                        UpcomingTrainingsBlock(upcomingTrainings, onNavigateToCalendar)
                    }
                }
            }
        }

        // 6. Recent Communications
        item {
            SectionHeader(
                title = "Comunicazioni Recenti",
                actionLabel = "Bacheca",
                onAction = onNavigateToComms
            )
            Spacer(Modifier.height(8.dp))
            if (recentComms.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Campaign,
                    title = "Nessuna comunicazione",
                    subtitle = "Pubblica aggiornamenti ufficiali o avvisi per lo staff.",
                    actionLabel = "Vai alla Bacheca",
                    onAction = onNavigateToComms
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentComms.forEach { comm ->
                        val unread = currentUserId !in comm.readByUids
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onNavigateToComms,
                            borderColor = if (unread) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    label = comm.categoryEnum.labelIt,
                                    color = if (unread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (unread) {
                                    Text(
                                        text = "NUOVO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = comm.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = comm.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 7. Recent Collaborator Activity
        item {
            SectionHeader(
                title = "Attività Collaboratori",
                actionLabel = "Registro",
                onAction = onNavigateToTeam
            )
            Spacer(Modifier.height(8.dp))
            if (recentAudit.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Nessuna attività registrata ancora.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        recentAudit.forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 5.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = log.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${log.actorName} · ${ClubRole.fromRaw(log.actorRole).labelIt}",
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
    }
}

@Composable
private fun LatestResultsBlock(results: List<ClubEvent>, onOpenCalendar: () -> Unit) {
    SectionHeader(title = "Ultimi Risultati", actionLabel = "Tutti", onAction = onOpenCalendar)
    Spacer(Modifier.height(8.dp))
    if (results.isEmpty()) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Nessuna partita disputata registrata.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            results.forEach { match ->
                val outcome = match.outcomeChar()
                val badgeColor = when (outcome) {
                    "V" -> PitchSuccess
                    "N" -> PitchWarning
                    else -> PitchDanger
                }
                GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenCalendar) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = match.opponent.ifBlank { match.title },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatDateTime(match.dateTimeMillis),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${match.homeGoals} - ${match.awayGoals}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(label = outcome, color = badgeColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingTrainingsBlock(trainings: List<ClubEvent>, onOpenCalendar: () -> Unit) {
    SectionHeader(title = "Prossimi Allenamenti", actionLabel = "Calendario", onAction = onOpenCalendar)
    Spacer(Modifier.height(8.dp))
    if (trainings.isEmpty()) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Nessun allenamento in programma.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            trainings.forEach { session ->
                GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenCalendar) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOfNotNull(
                                    formatDateTime(session.dateTimeMillis),
                                    session.venue.takeIf { it.isNotBlank() }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    numericValue: Int? = null,
    subtitle: String? = null
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        if (numericValue != null) {
            AnimatedCounterText(
                targetValue = numericValue,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
