package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ClubSound
import com.example.data.model.FitnessStatus
import com.example.data.model.PermissionKeys
import com.example.data.model.Player
import com.example.data.model.TacticBoard
import com.example.data.model.TacticSlot
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalClubSound
import com.example.ui.components.LocalHapticsEnabled
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.PitchDanger
import com.example.ui.theme.PitchInfo
import com.example.ui.theme.PitchSuccess
import com.example.ui.theme.PitchWarning
import com.example.ui.viewmodel.ClubBundle
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

private data class ChalkStroke(
    val colorHex: Long,
    val points: List<Pair<Float, Float>>
)

private val CHALK_COLORS = listOf(
    "Giallo" to 0xFFFBBF24L,
    "Bianco" to 0xFFFFFFFFL,
    "Ciano" to 0xFF38BDF8L,
    "Rosso" to 0xFFEF4444L
)

private data class FormationPreset(val name: String, val slots: List<TacticSlot>)

private val FORMATION_PRESETS = listOf(
    FormationPreset(
        "4-3-3",
        listOf(
            TacticSlot(0, "POR", 0.50, 0.90),
            TacticSlot(1, "TS", 0.16, 0.72),
            TacticSlot(2, "DCS", 0.38, 0.75),
            TacticSlot(3, "DCD", 0.62, 0.75),
            TacticSlot(4, "TD", 0.84, 0.72),
            TacticSlot(5, "CCS", 0.25, 0.48),
            TacticSlot(6, "MED", 0.50, 0.53),
            TacticSlot(7, "CCD", 0.75, 0.48),
            TacticSlot(8, "AS", 0.20, 0.22),
            TacticSlot(9, "PUN", 0.50, 0.16),
            TacticSlot(10, "AD", 0.80, 0.22)
        )
    ),
    FormationPreset(
        "4-4-2",
        listOf(
            TacticSlot(0, "POR", 0.50, 0.90),
            TacticSlot(1, "TS", 0.16, 0.73),
            TacticSlot(2, "DCS", 0.38, 0.76),
            TacticSlot(3, "DCD", 0.62, 0.76),
            TacticSlot(4, "TD", 0.84, 0.73),
            TacticSlot(5, "ES", 0.15, 0.47),
            TacticSlot(6, "CCS", 0.38, 0.50),
            TacticSlot(7, "CCD", 0.62, 0.50),
            TacticSlot(8, "ED", 0.85, 0.47),
            TacticSlot(9, "ATT", 0.36, 0.20),
            TacticSlot(10, "ATT", 0.64, 0.20)
        )
    ),
    FormationPreset(
        "3-5-2",
        listOf(
            TacticSlot(0, "POR", 0.50, 0.90),
            TacticSlot(1, "DCS", 0.26, 0.75),
            TacticSlot(2, "DC", 0.50, 0.77),
            TacticSlot(3, "DCD", 0.74, 0.75),
            TacticSlot(4, "ES", 0.13, 0.47),
            TacticSlot(5, "CCS", 0.34, 0.50),
            TacticSlot(6, "REG", 0.50, 0.55),
            TacticSlot(7, "CCD", 0.66, 0.50),
            TacticSlot(8, "ED", 0.87, 0.47),
            TacticSlot(9, "ATT", 0.36, 0.20),
            TacticSlot(10, "ATT", 0.64, 0.20)
        )
    ),
    FormationPreset(
        "4-2-3-1",
        listOf(
            TacticSlot(0, "POR", 0.50, 0.90),
            TacticSlot(1, "TS", 0.16, 0.74),
            TacticSlot(2, "DCS", 0.38, 0.76),
            TacticSlot(3, "DCD", 0.62, 0.76),
            TacticSlot(4, "TD", 0.84, 0.74),
            TacticSlot(5, "MED", 0.36, 0.56),
            TacticSlot(6, "MED", 0.64, 0.56),
            TacticSlot(7, "TRQ", 0.50, 0.36),
            TacticSlot(8, "AS", 0.20, 0.34),
            TacticSlot(9, "AD", 0.80, 0.34),
            TacticSlot(10, "PUN", 0.50, 0.16)
        )
    ),
    FormationPreset(
        "Calcio a 7",
        listOf(
            TacticSlot(0, "POR", 0.50, 0.90),
            TacticSlot(1, "DIF", 0.30, 0.70),
            TacticSlot(2, "DIF", 0.70, 0.70),
            TacticSlot(3, "ES", 0.18, 0.46),
            TacticSlot(4, "CEN", 0.50, 0.48),
            TacticSlot(5, "ED", 0.82, 0.46),
            TacticSlot(6, "ATT", 0.50, 0.20)
        )
    ),
    FormationPreset(
        "Calcio a 5",
        listOf(
            TacticSlot(0, "POR", 0.50, 0.90),
            TacticSlot(1, "FIX", 0.50, 0.70),
            TacticSlot(2, "LAT", 0.22, 0.46),
            TacticSlot(3, "LAT", 0.78, 0.46),
            TacticSlot(4, "PIV", 0.50, 0.20)
        )
    )
)

@Composable
fun TacticsScreen(
    bundle: ClubBundle,
    isBusy: Boolean,
    onSaveTactic: (TacticBoard, (String) -> Unit) -> Unit,
    onDeleteTactic: (TacticBoard) -> Unit
) {
    val canManage = bundle.currentMember?.hasPermission(PermissionKeys.MANAGE_CALENDAR) == true ||
        bundle.currentMember?.hasPermission(PermissionKeys.MANAGE_SQUAD) == true

    val soundEngine = LocalClubSound.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current

    var selectedBoardId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("Schema Gara Principale") }
    var formation by remember { mutableStateOf("4-3-3") }
    var notes by remember { mutableStateOf("") }
    val slots = remember { mutableStateListOf<TacticSlot>().apply { addAll(FORMATION_PRESETS.first().slots) } }
    val strokes = remember { mutableStateListOf<ChalkStroke>() }
    var activeStrokePoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }

    var drawMode by remember { mutableStateOf(false) }
    var selectedChalkColor by remember { mutableStateOf(CHALK_COLORS.first().second) }
    var pickingSlotIndex by remember { mutableIntStateOf(-1) }

    LaunchedEffect(bundle.tactics) {
        if (selectedBoardId == null && bundle.tactics.isNotEmpty()) {
            val first = bundle.tactics.first()
            selectedBoardId = first.id
            title = first.title
            formation = first.formation
            notes = first.notes
            slots.clear()
            slots.addAll(first.slots.ifEmpty { FORMATION_PRESETS.first().slots })
            strokes.clear()
            strokes.addAll(decodeStrokes(first.strokesJson))
        }
    }

    fun loadBoard(board: TacticBoard) {
        selectedBoardId = board.id
        title = board.title
        formation = board.formation
        notes = board.notes
        slots.clear()
        slots.addAll(board.slots.ifEmpty { FORMATION_PRESETS.first().slots })
        strokes.clear()
        strokes.addAll(decodeStrokes(board.strokesJson))
    }

    fun startNewBoard() {
        selectedBoardId = null
        title = "Nuovo Schema ${bundle.tactics.size + 1}"
        formation = "4-3-3"
        notes = ""
        slots.clear()
        slots.addAll(FORMATION_PRESETS.first().slots)
        strokes.clear()
    }

    fun applyFormation(preset: FormationPreset) {
        formation = preset.name
        val existingPlayers = slots.associate { it.slotIndex to Triple(it.playerId, it.playerName, it.jerseyNumber) }
        slots.clear()
        preset.slots.forEach { tmpl ->
            val prev = existingPlayers[tmpl.slotIndex]
            slots.add(
                if (prev != null && prev.first.isNotBlank()) {
                    tmpl.copy(playerId = prev.first, playerName = prev.second, jerseyNumber = prev.third)
                } else tmpl
            )
        }
        soundEngine.play(ClubSound.SWISH)
        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lavagna Tattica Pro",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Trascina i giocatori, assegna i ruoli e disegna schemi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        soundEngine.play(ClubSound.WHISTLE)
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    modifier = Modifier.testTag("tactics_whistle_button")
                ) {
                    Icon(Icons.Rounded.Sports, contentDescription = "Fischio", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Fischio")
                }
            }
            if (!canManage) {
                Spacer(Modifier.height(8.dp))
                ReadOnlyNoticeBanner()
            }
        }

        // Saved Tactics Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedBoardId == null,
                        onClick = { startNewBoard() },
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Nuovo Schema") }
                    )
                }
                items(bundle.tactics, key = { it.id }) { board ->
                    FilterChip(
                        selected = selectedBoardId == board.id,
                        onClick = {
                            soundEngine.play(ClubSound.TAP)
                            loadBoard(board)
                        },
                        label = { Text("${board.title} (${board.formation})") }
                    )
                }
            }
        }

        // Formation Presets
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FORMATION_PRESETS) { preset ->
                    FilterChip(
                        selected = formation == preset.name,
                        onClick = { if (canManage) applyFormation(preset) },
                        label = { Text(preset.name) }
                    )
                }
            }
        }

        // Mode & Chalk Toolbar
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !drawMode,
                            onClick = {
                                drawMode = false
                                soundEngine.play(ClubSound.TAP)
                            },
                            leadingIcon = { Icon(Icons.Rounded.OpenWith, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Muovi") }
                        )
                        FilterChip(
                            selected = drawMode,
                            onClick = {
                                drawMode = true
                                soundEngine.play(ClubSound.TAP)
                            },
                            leadingIcon = { Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Disegna") }
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (strokes.isNotEmpty()) {
                                    strokes.removeAt(strokes.lastIndex)
                                    soundEngine.play(ClubSound.TAP)
                                }
                            },
                            enabled = canManage && strokes.isNotEmpty()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Annulla tratto")
                        }
                        IconButton(
                            onClick = {
                                strokes.clear()
                                soundEngine.play(ClubSound.SWISH)
                            },
                            enabled = canManage && strokes.isNotEmpty()
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Pulisci tratti", tint = PitchDanger)
                        }
                    }
                }
                if (drawMode) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Gesso:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        CHALK_COLORS.forEach { (label, hex) ->
                            val isSelected = selectedChalkColor == hex
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable { selectedChalkColor = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = label,
                                        tint = Color.Black,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Pitch Canvas + Draggable Tokens
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                color = Color(0xFF0E3520),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.68f)
                    .testTag("tactics_pitch_board")
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val density = LocalDensity.current
                    val pitchWidthPx = with(density) { maxWidth.toPx() }
                    val pitchHeightPx = with(density) { maxHeight.toPx() }
                    val tokenSizeDp = 46.dp
                    val tokenHalfPx = with(density) { (tokenSizeDp / 2).toPx() }

                    val drawModifier = if (drawMode && canManage) {
                        Modifier.pointerInput(selectedChalkColor) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val rx = (offset.x / pitchWidthPx).coerceIn(0f, 1f)
                                    val ry = (offset.y / pitchHeightPx).coerceIn(0f, 1f)
                                    activeStrokePoints = listOf(rx to ry)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val rx = (change.position.x / pitchWidthPx).coerceIn(0f, 1f)
                                    val ry = (change.position.y / pitchHeightPx).coerceIn(0f, 1f)
                                    activeStrokePoints = activeStrokePoints + (rx to ry)
                                },
                                onDragEnd = {
                                    if (activeStrokePoints.size >= 2) {
                                        strokes.add(ChalkStroke(selectedChalkColor, activeStrokePoints))
                                    }
                                    activeStrokePoints = emptyList()
                                },
                                onDragCancel = { activeStrokePoints = emptyList() }
                            )
                        }
                    } else {
                        Modifier
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(drawModifier)
                    ) {
                        val w = size.width
                        val h = size.height
                        val stripeCount = 10
                        val stripeH = h / stripeCount
                        for (i in 0 until stripeCount) {
                            drawRect(
                                color = if (i % 2 == 0) Color(0xFF103B24) else Color(0xFF15472C),
                                topLeft = Offset(0f, i * stripeH),
                                size = Size(w, stripeH + 1f)
                            )
                        }

                        val lineColor = Color.White.copy(alpha = 0.72f)
                        val strokeW = 2.dp.toPx()
                        val margin = 12.dp.toPx()
                        val fieldW = w - margin * 2
                        val fieldH = h - margin * 2

                        // Outer boundary & halfway line
                        drawRect(
                            color = lineColor,
                            topLeft = Offset(margin, margin),
                            size = Size(fieldW, fieldH),
                            style = Stroke(width = strokeW)
                        )
                        drawLine(
                            color = lineColor,
                            start = Offset(margin, h / 2f),
                            end = Offset(w - margin, h / 2f),
                            strokeWidth = strokeW
                        )
                        drawCircle(
                            color = lineColor,
                            radius = fieldW * 0.16f,
                            center = Offset(w / 2f, h / 2f),
                            style = Stroke(width = strokeW)
                        )
                        drawCircle(
                            color = lineColor,
                            radius = 3.5.dp.toPx(),
                            center = Offset(w / 2f, h / 2f)
                        )

                        // Top & Bottom Penalty Areas
                        val boxW = fieldW * 0.56f
                        val boxH = fieldH * 0.16f
                        val sixW = fieldW * 0.28f
                        val sixH = fieldH * 0.06f

                        drawRect(
                            color = lineColor,
                            topLeft = Offset((w - boxW) / 2f, margin),
                            size = Size(boxW, boxH),
                            style = Stroke(width = strokeW)
                        )
                        drawRect(
                            color = lineColor,
                            topLeft = Offset((w - sixW) / 2f, margin),
                            size = Size(sixW, sixH),
                            style = Stroke(width = strokeW)
                        )
                        drawRect(
                            color = lineColor,
                            topLeft = Offset((w - boxW) / 2f, h - margin - boxH),
                            size = Size(boxW, boxH),
                            style = Stroke(width = strokeW)
                        )
                        drawRect(
                            color = lineColor,
                            topLeft = Offset((w - sixW) / 2f, h - margin - sixH),
                            size = Size(sixW, sixH),
                            style = Stroke(width = strokeW)
                        )

                        // Chalk Strokes
                        fun drawChalk(colorHex: Long, pts: List<Pair<Float, Float>>) {
                            if (pts.size < 2) return
                            val path = Path()
                            pts.forEachIndexed { idx, (rx, ry) ->
                                val px = rx * w
                                val py = ry * h
                                if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            drawPath(
                                path = path,
                                color = Color(colorHex),
                                style = Stroke(
                                    width = 3.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                        strokes.forEach { drawChalk(it.colorHex, it.points) }
                        if (activeStrokePoints.size >= 2) {
                            drawChalk(selectedChalkColor, activeStrokePoints)
                        }
                    }

                    // Draggable Player Tokens
                    slots.forEachIndexed { idx, slot ->
                        val animX by animateFloatAsState(
                            targetValue = slot.xRatio.toFloat(),
                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                            label = "slot_x_$idx"
                        )
                        val animY by animateFloatAsState(
                            targetValue = slot.yRatio.toFloat(),
                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                            label = "slot_y_$idx"
                        )
                        val px = (animX * pitchWidthPx - tokenHalfPx).roundToInt()
                        val py = (animY * pitchHeightPx - tokenHalfPx).roundToInt()
                        val isAssigned = slot.playerId.isNotBlank()
                        val tokenBg = if (slot.slotIndex == 0) PitchWarning
                        else if (isAssigned) MaterialTheme.colorScheme.primary
                        else Color(0xFF1F2937)
                        val tokenFg = if (slot.slotIndex == 0) Color.Black
                        else if (isAssigned) MaterialTheme.colorScheme.onPrimary
                        else Color.White

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset { IntOffset(px, py) }
                                .then(
                                    if (!drawMode && canManage) {
                                        Modifier.pointerInput(slot.slotIndex, pitchWidthPx, pitchHeightPx) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                val current = slots.getOrNull(idx) ?: return@detectDragGestures
                                                val nx = (current.xRatio + dragAmount.x / pitchWidthPx).coerceIn(0.06, 0.94)
                                                val ny = (current.yRatio + dragAmount.y / pitchHeightPx).coerceIn(0.06, 0.94)
                                                slots[idx] = current.copy(xRatio = nx, yRatio = ny)
                                            }
                                        }
                                    } else Modifier
                                )
                                .clickable(enabled = !drawMode && canManage) {
                                    soundEngine.play(ClubSound.TAP)
                                    pickingSlotIndex = idx
                                }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = tokenBg,
                                border = BorderStroke(2.dp, Color.White),
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(tokenSizeDp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isAssigned && slot.jerseyNumber > 0) "${slot.jerseyNumber}" else slot.roleLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tokenFg,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.Black.copy(alpha = 0.72f),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Text(
                                    text = if (isAssigned) slot.playerName.substringAfterLast(" ").take(11) else slot.roleLabel,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scheme Details & Save Controls
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (canManage) title = it },
                    readOnly = !canManage,
                    label = { Text("Nome schema tattico *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tactic_title_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (canManage) notes = it },
                    readOnly = !canManage,
                    label = { Text("Indicazioni per la squadra (palle inattive, pressing...)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (canManage) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val existingBoard = bundle.tactics.firstOrNull { it.id == selectedBoardId }
                        if (existingBoard != null) {
                            OutlinedButton(
                                onClick = {
                                    onDeleteTactic(existingBoard)
                                    startNewBoard()
                                },
                                enabled = !isBusy
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Elimina", tint = PitchDanger)
                            }
                        }
                        Button(
                            onClick = {
                                val board = TacticBoard(
                                    id = selectedBoardId.orEmpty(),
                                    clubId = bundle.club?.id.orEmpty(),
                                    title = title.trim(),
                                    formation = formation,
                                    slots = slots.toList(),
                                    strokesJson = encodeStrokes(strokes),
                                    notes = notes.trim()
                                )
                                onSaveTactic(board) { newId ->
                                    selectedBoardId = newId
                                    soundEngine.play(ClubSound.SUCCESS)
                                }
                            },
                            enabled = !isBusy && title.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_tactic_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Salva Lavagna Tattica")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (pickingSlotIndex in slots.indices) {
        val slot = slots[pickingSlotIndex]
        AlertDialog(
            onDismissRequest = { pickingSlotIndex = -1 },
            title = { Text("Assegna ruolo ${slot.roleLabel}") },
            text = {
                if (bundle.players.isEmpty()) {
                    Text("Nessun giocatore in rosa. Aggiungi prima i giocatori nella sezione Rosa.")
                } else {
                    LazyColumn(
                        modifier = Modifier.height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            OutlinedButton(
                                onClick = {
                                    slots[pickingSlotIndex] = slot.copy(playerId = "", playerName = "", jerseyNumber = 0)
                                    pickingSlotIndex = -1
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Lascia slot vuoto (${slot.roleLabel})")
                            }
                        }
                        items(bundle.players, key = { it.id }) { player ->
                            val fitColor = when (player.fitnessEnum) {
                                FitnessStatus.FIT -> PitchSuccess
                                FitnessStatus.DOUBTFUL -> PitchWarning
                                FitnessStatus.INJURED, FitnessStatus.SUSPENDED -> PitchDanger
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        soundEngine.play(ClubSound.TAP)
                                        slots[pickingSlotIndex] = slot.copy(
                                            playerId = player.id,
                                            playerName = player.fullName,
                                            jerseyNumber = player.jerseyNumber
                                        )
                                        pickingSlotIndex = -1
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "#${player.jerseyNumber} ${player.fullName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${player.positionEnum.labelIt} · OVR ${player.rating}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(player.fitnessEnum.labelIt, fitColor)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingSlotIndex = -1 }) { Text("Chiudi") }
            }
        )
    }
}

private fun encodeStrokes(strokes: List<ChalkStroke>): String {
    val arr = JSONArray()
    strokes.forEach { st ->
        val pts = JSONArray()
        st.points.forEach { (x, y) ->
            pts.put(JSONArray().put(x.toDouble()).put(y.toDouble()))
        }
        arr.put(
            JSONObject()
                .put("c", st.colorHex)
                .put("p", pts)
        )
    }
    return arr.toString()
}

private fun decodeStrokes(json: String): List<ChalkStroke> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val c = o.optLong("c", 0xFFFBBF24L)
                val pArr = o.optJSONArray("p") ?: continue
                val pts = buildList {
                    for (j in 0 until pArr.length()) {
                        val pair = pArr.getJSONArray(j)
                        add(pair.getDouble(0).toFloat() to pair.getDouble(1).toFloat())
                    }
                }
                if (pts.size >= 2) add(ChalkStroke(c, pts))
            }
        }
    }.getOrDefault(emptyList())
}
