package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PermissionKeys
import com.example.data.model.Player
import com.example.ui.components.ClubImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.PitchDanger
import com.example.ui.theme.PitchInfo
import com.example.ui.theme.PitchSuccess
import com.example.ui.theme.PitchWarning
import com.example.ui.viewmodel.ClubBundle

@Composable
fun StatisticsScreen(bundle: ClubBundle) {
    val canViewStats = bundle.currentMember?.hasPermission(PermissionKeys.VIEW_STATS) == true
    if (!canViewStats) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateCard(
                icon = Icons.Rounded.Lock,
                title = "Accesso alle statistiche limitato",
                subtitle = "Il tuo ruolo non include il permesso di visualizzare le statistiche dettagliate del club."
            )
        }
        return
    }

    val stats = bundle.seasonStats
    val players = bundle.players
    var leaderboardTab by rememberSaveable { mutableIntStateOf(0) }

    val topScorers = players.sortedWith(
        compareByDescending<Player> { it.goals }.thenByDescending { it.assists }.thenBy { it.jerseyNumber }
    ).filter { it.goals > 0 || it.appearances > 0 }

    val topAssists = players.sortedWith(
        compareByDescending<Player> { it.assists }.thenByDescending { it.goals }.thenBy { it.jerseyNumber }
    ).filter { it.assists > 0 || it.appearances > 0 }

    val byAppearances = players.sortedWith(
        compareByDescending<Player> { it.appearances }.thenByDescending { it.goals }.thenBy { it.jerseyNumber }
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Statistiche Stagione",
                subtitle = bundle.club?.seasonName?.ifBlank { "Stagione corrente" }
            )
        }

        // Top KPI Grid
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 680.dp
                val itemsData = listOf(
                    Triple("Partite Giocate", stats.played.toString(), "${stats.winRatePercent}% vittorie"),
                    Triple("V / N / P", "${stats.wins} / ${stats.draws} / ${stats.losses}", "${stats.points} punti totali"),
                    Triple("Gol Fatti", stats.goalsFor.toString(), if (stats.played > 0) String.format("%.1f a gara", stats.goalsFor.toFloat() / stats.played) else "0.0 a gara"),
                    Triple("Gol Subiti", stats.goalsAgainst.toString(), "Diff. ${if (stats.goalDifference >= 0) "+" else ""}${stats.goalDifference}")
                )
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsData.forEach { (label, valStr, sub) ->
                            StatMetricBox(label, valStr, sub, Modifier.weight(1f))
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMetricBox(itemsData[0].first, itemsData[0].second, itemsData[0].third, Modifier.weight(1f))
                            StatMetricBox(itemsData[1].first, itemsData[1].second, itemsData[1].third, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMetricBox(itemsData[2].first, itemsData[2].second, itemsData[2].third, Modifier.weight(1f))
                            StatMetricBox(itemsData[3].first, itemsData[3].second, itemsData[3].third, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Charts Row (Donut + Trend)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 700.dp
                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ResultsDonutCard(
                            wins = stats.wins,
                            draws = stats.draws,
                            losses = stats.losses,
                            recentForm = stats.recentForm,
                            modifier = Modifier.weight(1f)
                        )
                        SeasonTrendCard(
                            trend = stats.matchTrend,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ResultsDonutCard(
                            wins = stats.wins,
                            draws = stats.draws,
                            losses = stats.losses,
                            recentForm = stats.recentForm,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SeasonTrendCard(
                            trend = stats.matchTrend,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Player Leaderboards
        item {
            SectionHeader(
                title = "Classifiche Individuali",
                subtitle = "Aggiornate automaticamente dai dati rosa e partite"
            )
            Spacer(Modifier.height(8.dp))
            TabRow(
                selectedTabIndex = leaderboardTab,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
            ) {
                Tab(
                    selected = leaderboardTab == 0,
                    onClick = { leaderboardTab = 0 },
                    text = { Text("Marcatori") },
                    modifier = Modifier.testTag("stats_tab_scorers")
                )
                Tab(
                    selected = leaderboardTab == 1,
                    onClick = { leaderboardTab = 1 },
                    text = { Text("Assist") },
                    modifier = Modifier.testTag("stats_tab_assists")
                )
                Tab(
                    selected = leaderboardTab == 2,
                    onClick = { leaderboardTab = 2 },
                    text = { Text("Presenze & Disciplina") },
                    modifier = Modifier.testTag("stats_tab_appearances")
                )
            }
        }

        item {
            when (leaderboardTab) {
                0 -> LeaderboardCard(
                    players = topScorers,
                    emptyTitle = "Nessun marcatore registrato",
                    emptySubtitle = "Registra i gol nelle partite completate o nel profilo dei giocatori.",
                    metricLabel = "Gol",
                    metricSelector = { it.goals },
                    secondarySelector = { "${it.appearances} presenze" },
                    accentColor = MaterialTheme.colorScheme.primary
                )
                1 -> LeaderboardCard(
                    players = topAssists,
                    emptyTitle = "Nessun assist registrato",
                    emptySubtitle = "Aggiorna i dati degli assist nelle schede giocatore o post-partita.",
                    metricLabel = "Assist",
                    metricSelector = { it.assists },
                    secondarySelector = { "${it.goals} gol · ${it.appearances} pres." },
                    accentColor = PitchInfo
                )
                else -> AppearancesDisciplineCard(players = byAppearances)
            }
        }
    }
}

@Composable
private fun StatMetricBox(
    label: String,
    value: String,
    subtitle: String,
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
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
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

@Composable
private fun ResultsDonutCard(
    wins: Int,
    draws: Int,
    losses: Int,
    recentForm: List<String>,
    modifier: Modifier = Modifier
) {
    val total = wins + draws + losses
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    var startAnim by remember { mutableStateOf(false) }
    LaunchedEffect(total) { startAnim = true }
    val sweepProgress by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "donut_sweep"
    )
    GlassCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = "Bilancio gare",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Bilancio Partite & Forma",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.size(132.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 22.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = Size(diameter, diameter)

                    if (total == 0) {
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    } else {
                        var startAngle = -90f
                        val segments = listOf(
                            wins to PitchSuccess,
                            draws to PitchWarning,
                            losses to PitchDanger
                        )
                        segments.forEach { (count, color) ->
                            if (count > 0) {
                                val sweep = (count.toFloat() / total.toFloat()) * 360f * sweepProgress
                                drawArc(
                                    color = color,
                                    startAngle = startAngle,
                                    sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                )
                                startAngle += (count.toFloat() / total.toFloat()) * 360f
                            }
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = total.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "gare",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LegendRow("Vittorie", wins, PitchSuccess)
                LegendRow("Pareggi", draws, PitchWarning)
                LegendRow("Sconfitte", losses, PitchDanger)
            }
        }

        if (recentForm.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Ultime ${recentForm.size} gare",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                recentForm.forEach { ch ->
                    val pillColor = when (ch) {
                        "V" -> PitchSuccess
                        "N" -> PitchWarning
                        else -> PitchDanger
                    }
                    Surface(
                        shape = CircleShape,
                        color = pillColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, pillColor.copy(alpha = 0.45f)),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = ch,
                                style = MaterialTheme.typography.labelLarge,
                                color = pillColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendRow(label: String, value: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SeasonTrendCard(
    trend: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline
    GlassCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                contentDescription = "Andamento stagione",
                tint = lineColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Andamento Punti Stagione",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(14.dp))
        if (trend.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Completa almeno una partita in calendario per visualizzare la curva punti.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val maxPts = (trend.maxOfOrNull { it.second } ?: 3).coerceAtLeast(3)
            var trendReveal by remember { mutableStateOf(false) }
            LaunchedEffect(trend.size) { trendReveal = true }
            val trendProgress by animateFloatAsState(
                targetValue = if (trendReveal) 1f else 0f,
                animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                label = "trend_reveal"
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                val h = size.height
                val w = size.width
                val padX = 12.dp.toPx()
                val padY = 12.dp.toPx()
                val plotW = (w - padX * 2).coerceAtLeast(1f)
                val plotH = (h - padY * 2).coerceAtLeast(1f)

                // Horizontal reference grid lines
                for (step in 0..2) {
                    val y = padY + (plotH / 2f) * step
                    drawLine(
                        color = gridColor.copy(alpha = 0.45f),
                        start = Offset(padX, y),
                        end = Offset(w - padX, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val path = Path()
                val points = trend.mapIndexed { idx, (_, pts) ->
                    val x = if (trend.size == 1) padX + plotW / 2f else padX + (plotW * idx / (trend.size - 1).toFloat())
                    val y = padY + plotH - (pts.toFloat() / maxPts.toFloat()) * plotH
                    Offset(x, y)
                }

                points.forEachIndexed { i, pt ->
                    if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                }

                if (points.size > 1) {
                    val pm = PathMeasure()
                    pm.setPath(path, false)
                    val partial = Path()
                    pm.getSegment(0f, pm.length * trendProgress, partial, true)
                    drawPath(
                        path = partial,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                points.forEach { pt ->
                    drawCircle(
                        color = lineColor.copy(alpha = trendProgress),
                        radius = 5.dp.toPx(),
                        center = pt
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = trend.first().first,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Attuale: ${trend.last().second} pt",
                    style = MaterialTheme.typography.labelMedium,
                    color = lineColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = trend.last().first,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LeaderboardCard(
    players: List<Player>,
    emptyTitle: String,
    emptySubtitle: String,
    metricLabel: String,
    metricSelector: (Player) -> Int,
    secondarySelector: (Player) -> String,
    accentColor: Color
) {
    if (players.isEmpty()) {
        EmptyStateCard(
            icon = Icons.Rounded.SportsSoccer,
            title = emptyTitle,
            subtitle = emptySubtitle
        )
        return
    }
    val topMax = players.maxOfOrNull(metricSelector)?.coerceAtLeast(1) ?: 1
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            players.take(15).forEachIndexed { index, player ->
                val value = metricSelector(player)
                val targetFraction = (value.toFloat() / topMax.toFloat()).coerceIn(0f, 1f)
                val animFraction by animateFloatAsState(
                    targetValue = targetFraction,
                    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                    label = "bar_$index"
                )
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${index + 1}.",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (index < 3) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(24.dp)
                        )
                        ClubImage(
                            imageUrl = player.photoUrl,
                            contentDescription = player.fullName,
                            fallbackText = player.fullName,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "#${player.jerseyNumber} ${player.fullName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${player.positionEnum.labelIt} · ${secondarySelector(player)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "$value $metricLabel",
                            style = MaterialTheme.typography.titleMedium,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animFraction)
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(accentColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearancesDisciplineCard(players: List<Player>) {
    if (players.isEmpty()) {
        EmptyStateCard(
            icon = Icons.Rounded.BarChart,
            title = "Nessun giocatore in rosa",
            subtitle = "Aggiungi giocatori nella sezione Rosa per monitorare presenze e cartellini."
        )
        return
    }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Giocatore", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text("Pres.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(46.dp))
                Text("Amm.", style = MaterialTheme.typography.labelMedium, color = PitchWarning, modifier = Modifier.width(46.dp))
                Text("Esp.", style = MaterialTheme.typography.labelMedium, color = PitchDanger, modifier = Modifier.width(40.dp))
            }
            players.forEach { player ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#${player.jerseyNumber} ${player.fullName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = player.appearances.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(46.dp)
                    )
                    Text(
                        text = player.yellowCards.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = PitchWarning,
                        modifier = Modifier.width(46.dp)
                    )
                    Text(
                        text = player.redCards.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = PitchDanger,
                        modifier = Modifier.width(40.dp)
                    )
                }
            }
        }
    }
}
