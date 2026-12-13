package com.example.data

import android.content.Context
import com.example.data.model.AuditLog
import com.example.data.model.CallUpStatus
import com.example.data.model.Club
import com.example.data.model.ClubEvent
import com.example.data.model.ClubMember
import com.example.data.model.ClubRole
import com.example.data.model.Communication
import com.example.data.model.FinanceEntry
import com.example.data.model.Invite
import com.example.data.model.KitItem
import com.example.data.model.MatchLiveEvent
import com.example.data.model.MatchScorer
import com.example.data.model.Player
import com.example.data.model.SeasonStats
import com.example.data.model.SocialPost
import com.example.data.model.SocialStatus
import com.example.data.model.Sponsor
import com.example.data.model.TacticBoard
import com.example.data.model.TacticSlot
import com.example.data.model.UserMembership
import com.example.ui.viewmodel.ClubBundle
import com.google.firebase.Timestamp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import java.util.Date
import java.util.UUID

class GuestWorkspaceStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "guest_workspace.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val random = SecureRandom()
    private val codeAlphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    val guestUid = "guest_owner"
    val guestDisplayName = "Ospite"
    val guestEmail = "Modalità ospite locale"

    private val _selectedEventIdForCallUps = MutableStateFlow<String?>(null)
    val selectedEventIdForCallUps: StateFlow<String?> = _selectedEventIdForCallUps.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val feedback = _feedback.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _bundle = MutableStateFlow(initialEmptyBundle())
    val bundle: StateFlow<ClubBundle> = _bundle.asStateFlow()

    private val _memberships = MutableStateFlow(listOf(defaultMembership(_bundle.value.club!!)))
    val memberships: StateFlow<List<UserMembership>> = _memberships.asStateFlow()

    init {
        scope.launch {
            loadFromDisk()
        }
    }

    private fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    private fun generateInviteCode(): String =
        (1..8).map { codeAlphabet[random.nextInt(codeAlphabet.length)] }.joinToString("")

    private fun initialEmptyBundle(): ClubBundle {
        val clubId = "guest_club"
        val owner = ClubMember(
            id = guestUid,
            userId = guestUid,
            clubId = clubId,
            displayName = guestDisplayName,
            email = guestEmail,
            role = ClubRole.OWNER.name,
            permissions = ClubRole.OWNER.defaultPermissions(),
            memberUids = listOf(guestUid),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val club = Club(
            id = clubId,
            ownerId = guestUid,
            name = "Il Mio Club",
            city = "",
            stadium = "",
            seasonName = "2026/2027",
            accentColorId = "emerald",
            memberUids = listOf(guestUid),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        return ClubBundle(
            club = club,
            members = listOf(owner),
            players = emptyList(),
            events = emptyList(),
            communications = emptyList(),
            sponsors = emptyList(),
            socialPosts = emptyList(),
            invites = emptyList(),
            auditLogs = emptyList(),
            currentMember = owner,
            seasonStats = SeasonStats(),
            unreadCommunicationsCount = 0
        )
    }

    private fun defaultMembership(club: Club) = UserMembership(
        id = club.id,
        clubId = club.id,
        clubName = club.name,
        clubLogoUrl = club.logoUrl,
        role = ClubRole.OWNER.name
    )

    fun selectEventForCallUps(eventId: String?) {
        _selectedEventIdForCallUps.value = eventId
    }

    fun updateClub(
        name: String,
        city: String,
        stadium: String,
        seasonName: String,
        accentColorId: String,
        logoUrl: String?,
        onSuccess: () -> Unit = {}
    ) {
        val current = _bundle.value
        val club = current.club ?: return
        val cleanName = name.trim().ifBlank { club.name }.take(100)
        val updatedClub = club.copy(
            name = cleanName,
            city = city.trim().take(80),
            stadium = stadium.trim().take(100),
            seasonName = seasonName.trim().ifBlank { "2026/2027" }.take(40),
            accentColorId = accentColorId.ifBlank { "emerald" }.take(30),
            logoUrl = logoUrl?.takeIf { it.isNotBlank() } ?: club.logoUrl,
            updatedAt = Timestamp.now()
        )
        commitBundle(
            current.copy(club = updatedClub),
            auditAction = "UPDATE_CLUB",
            auditTarget = "CLUB",
            auditSummary = "Aggiornati dati società ($cleanName)",
            toast = "Dati società aggiornati"
        )
        onSuccess()
    }

    fun savePlayer(player: Player, onSuccess: () -> Unit = {}) {
        val current = _bundle.value
        val club = current.club ?: return
        val isNew = player.id.isBlank()
        val saved = player.copy(
            id = if (isNew) newId("player") else player.id,
            clubId = club.id,
            memberUids = listOf(guestUid),
            createdAt = player.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updated = if (isNew) {
            current.players + saved
        } else {
            current.players.map { if (it.id == saved.id) saved else it }
        }.sortedBy { it.jerseyNumber }

        commitBundle(
            current.copy(players = updated),
            auditAction = if (isNew) "CREATE_PLAYER" else "UPDATE_PLAYER",
            auditTarget = "PLAYER",
            auditSummary = "${if (isNew) "Aggiunto" else "Aggiornato"} #${saved.jerseyNumber} ${saved.fullName}",
            toast = "Giocatore salvato"
        )
        onSuccess()
    }

    fun deletePlayer(player: Player) {
        val current = _bundle.value
        commitBundle(
            current.copy(players = current.players.filterNot { it.id == player.id }),
            auditAction = "DELETE_PLAYER",
            auditTarget = "PLAYER",
            auditSummary = "Rimosso giocatore ${player.fullName}",
            toast = "Giocatore rimosso"
        )
    }

    fun saveEvent(event: ClubEvent, onSuccess: (String) -> Unit = {}) {
        val current = _bundle.value
        val club = current.club ?: return
        val isNew = event.id.isBlank()
        val id = if (isNew) newId("evt") else event.id
        val saved = event.copy(
            id = id,
            clubId = club.id,
            memberUids = listOf(guestUid),
            createdAt = event.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updated = if (isNew) {
            current.events + saved
        } else {
            current.events.map { if (it.id == saved.id) saved else it }
        }.sortedBy { it.dateTimeMillis }

        commitBundle(
            current.copy(events = updated),
            auditAction = if (isNew) "CREATE_EVENT" else "UPDATE_EVENT",
            auditTarget = "EVENT",
            auditSummary = "${if (isNew) "Creato" else "Aggiornato"} evento ${saved.title}",
            toast = "Evento salvato"
        )
        onSuccess(id)
    }

    fun deleteEvent(event: ClubEvent) {
        val current = _bundle.value
        commitBundle(
            current.copy(events = current.events.filterNot { it.id == event.id }),
            auditAction = "DELETE_EVENT",
            auditTarget = "EVENT",
            auditSummary = "Eliminato evento ${event.title}",
            toast = "Evento eliminato"
        )
    }

    fun updateCallUps(
        event: ClubEvent,
        calledUpIds: List<String>,
        responses: Map<String, String>,
        notes: Map<String, String>
    ) {
        val current = _bundle.value
        val updatedEvent = event.copy(
            calledUpIds = calledUpIds.distinct(),
            callUpResponses = responses.filterKeys { it in calledUpIds },
            callUpNotes = notes.filterKeys { it in calledUpIds && !notes[it].isNullOrBlank() },
            updatedAt = Timestamp.now()
        )
        commitBundle(
            current.copy(events = current.events.map { if (it.id == event.id) updatedEvent else it }),
            auditAction = "UPDATE_CALLUPS",
            auditTarget = "EVENT",
            auditSummary = "Aggiornati ${calledUpIds.size} convocati per ${event.title}",
            toast = "Convocazioni aggiornate"
        )
    }

    fun syncMatchStatsToPlayers(event: ClubEvent) {
        val current = _bundle.value
        if (event.statsSynced) {
            scope.launch { _feedback.emit("Statistiche già sincronizzate per questa partita.") }
            return
        }
        val scorerMap = event.scorers.associateBy { it.playerId }
        val updatedPlayers = current.players.map { p ->
            val playedMatch = p.id in event.calledUpIds &&
                event.callUpResponses[p.id] != CallUpStatus.UNAVAILABLE.name
            val sc = scorerMap[p.id]
            val addGoals = sc?.goals ?: 0
            val addAssists = sc?.assists ?: 0
            if (playedMatch || addGoals > 0 || addAssists > 0) {
                p.copy(
                    appearances = p.appearances + if (playedMatch) 1 else 0,
                    goals = p.goals + addGoals,
                    assists = p.assists + addAssists,
                    updatedAt = Timestamp.now()
                )
            } else p
        }
        val updatedEvents = current.events.map {
            if (it.id == event.id) it.copy(statsSynced = true, updatedAt = Timestamp.now()) else it
        }
        commitBundle(
            current.copy(players = updatedPlayers, events = updatedEvents),
            auditAction = "SYNC_MATCH_STATS",
            auditTarget = "EVENT",
            auditSummary = "Sincronizzate statistiche da ${event.title}",
            toast = "Statistiche giocatori aggiornate dalla partita"
        )
    }

    fun saveCommunication(comm: Communication, onSuccess: () -> Unit = {}) {
        val current = _bundle.value
        val club = current.club ?: return
        val isNew = comm.id.isBlank()
        val saved = comm.copy(
            id = if (isNew) newId("comm") else comm.id,
            clubId = club.id,
            authorUid = guestUid,
            authorName = guestDisplayName,
            readByUids = if (isNew) listOf(guestUid) else comm.readByUids,
            memberUids = listOf(guestUid),
            createdAt = comm.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updated = (if (isNew) current.communications + saved else current.communications.map {
            if (it.id == saved.id) saved else it
        }).sortedWith(compareByDescending<Communication> { it.pinned }.thenByDescending { it.createdAt?.seconds ?: 0L })

        commitBundle(
            current.copy(communications = updated),
            auditAction = if (isNew) "CREATE_COMMUNICATION" else "UPDATE_COMMUNICATION",
            auditTarget = "COMMUNICATION",
            auditSummary = "${if (isNew) "Pubblicata" else "Aggiornata"} comunicazione: ${saved.title}",
            toast = "Comunicazione pubblicata"
        )
        onSuccess()
    }

    fun markCommunicationRead(comm: Communication) {
        val current = _bundle.value
        if (guestUid in comm.readByUids) return
        val updated = current.communications.map {
            if (it.id == comm.id) it.copy(readByUids = (it.readByUids + guestUid).distinct()) else it
        }
        commitBundle(current.copy(communications = updated))
    }

    fun markAllCommunicationsRead() {
        val current = _bundle.value
        val updated = current.communications.map {
            if (guestUid in it.readByUids) it else it.copy(readByUids = (it.readByUids + guestUid).distinct())
        }
        commitBundle(current.copy(communications = updated), toast = "Tutte le comunicazioni segnate come lette")
    }

    fun deleteCommunication(comm: Communication) {
        val current = _bundle.value
        commitBundle(
            current.copy(communications = current.communications.filterNot { it.id == comm.id }),
            auditAction = "DELETE_COMMUNICATION",
            auditTarget = "COMMUNICATION",
            auditSummary = "Eliminata comunicazione: ${comm.title}",
            toast = "Comunicazione eliminata"
        )
    }

    fun saveSponsor(sponsor: Sponsor, onSuccess: () -> Unit = {}) {
        val current = _bundle.value
        val club = current.club ?: return
        val isNew = sponsor.id.isBlank()
        val saved = sponsor.copy(
            id = if (isNew) newId("spon") else sponsor.id,
            clubId = club.id,
            memberUids = listOf(guestUid),
            createdAt = sponsor.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updated = (if (isNew) current.sponsors + saved else current.sponsors.map {
            if (it.id == saved.id) saved else it
        }).sortedWith(compareBy<Sponsor> { it.tierEnum.sortOrder }.thenBy { it.name.lowercase() })

        commitBundle(
            current.copy(sponsors = updated),
            auditAction = if (isNew) "CREATE_SPONSOR" else "UPDATE_SPONSOR",
            auditTarget = "SPONSOR",
            auditSummary = "${if (isNew) "Aggiunto" else "Aggiornato"} sponsor ${saved.name}",
            toast = "Sponsor salvato"
        )
        onSuccess()
    }

    fun deleteSponsor(sponsor: Sponsor) {
        val current = _bundle.value
        commitBundle(
            current.copy(sponsors = current.sponsors.filterNot { it.id == sponsor.id }),
            auditAction = "DELETE_SPONSOR",
            auditTarget = "SPONSOR",
            auditSummary = "Rimosso sponsor ${sponsor.name}",
            toast = "Sponsor eliminato"
        )
    }

    fun saveSocialPost(post: SocialPost, onSuccess: () -> Unit = {}) {
        val current = _bundle.value
        val club = current.club ?: return
        val isNew = post.id.isBlank()
        val saved = post.copy(
            id = if (isNew) newId("soc") else post.id,
            clubId = club.id,
            memberUids = listOf(guestUid),
            createdAt = post.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updated = (if (isNew) current.socialPosts + saved else current.socialPosts.map {
            if (it.id == saved.id) saved else it
        }).sortedByDescending { it.scheduledAtMillis }

        commitBundle(
            current.copy(socialPosts = updated),
            auditAction = if (isNew) "CREATE_SOCIAL" else "UPDATE_SOCIAL",
            auditTarget = "SOCIAL",
            auditSummary = "${if (isNew) "Creato" else "Aggiornato"} contenuto social: ${saved.title}",
            toast = "Contenuto social salvato"
        )
        onSuccess()
    }

    fun updateSocialStatus(post: SocialPost, status: SocialStatus) {
        val current = _bundle.value
        val updated = current.socialPosts.map {
            if (it.id == post.id) it.copy(status = status.name, updatedAt = Timestamp.now()) else it
        }
        commitBundle(
            current.copy(socialPosts = updated),
            auditAction = "UPDATE_SOCIAL_STATUS",
            auditTarget = "SOCIAL",
            auditSummary = "${post.title} → ${status.labelIt}",
            toast = "Stato aggiornato: ${status.labelIt}"
        )
    }

    fun deleteSocialPost(post: SocialPost) {
        val current = _bundle.value
        commitBundle(
            current.copy(socialPosts = current.socialPosts.filterNot { it.id == post.id }),
            auditAction = "DELETE_SOCIAL",
            auditTarget = "SOCIAL",
            auditSummary = "Eliminato contenuto social: ${post.title}",
            toast = "Contenuto eliminato"
        )
    }

    fun saveTactic(tactic: TacticBoard, onSuccess: (String) -> Unit = {}) {
        val current = _bundle.value
        val club = current.club ?: return
        val isNew = tactic.id.isBlank()
        val id = if (isNew) newId("tac") else tactic.id
        val saved = tactic.copy(
            id = id,
            clubId = club.id,
            memberUids = listOf(guestUid),
            createdAt = tactic.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updated = (if (isNew) listOf(saved) + current.tactics else current.tactics.map {
            if (it.id == id) saved else it
        })
        commitBundle(
            current.copy(tactics = updated),
            auditAction = if (isNew) "CREATE_TACTIC" else "UPDATE_TACTIC",
            auditTarget = "TACTIC",
            auditSummary = "${if (isNew) "Creato" else "Aggiornato"} schema tattico: ${saved.title}",
            toast = "Lavagna tattica salvata"
        )
        onSuccess(id)
    }

    fun deleteTactic(tactic: TacticBoard) {
        val current = _bundle.value
        commitBundle(
            current.copy(tactics = current.tactics.filterNot { it.id == tactic.id }),
            auditAction = "DELETE_TACTIC",
            auditTarget = "TACTIC",
            auditSummary = "Eliminato schema tattico: ${tactic.title}",
            toast = "Schema tattico eliminato"
        )
    }

    fun saveFinanceEntry(entry: FinanceEntry, onSuccess: () -> Unit = {}) {
        val current = _bundle.value
        val club = current.club ?: return
        val isNew = entry.id.isBlank()
        val saved = entry.copy(
            id = if (isNew) newId("fin") else entry.id,
            clubId = club.id,
            memberUids = listOf(guestUid),
            createdAt = entry.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updated = (if (isNew) current.finances + saved else current.finances.map {
            if (it.id == saved.id) saved else it
        }).sortedByDescending { it.dateMillis }
        commitBundle(
            current.copy(finances = updated),
            auditAction = if (isNew) "CREATE_FINANCE" else "UPDATE_FINANCE",
            auditTarget = "FINANCE",
            auditSummary = "${if (isNew) "Registrato" else "Aggiornato"} movimento: ${saved.title}",
            toast = "Movimento salvato"
        )
        onSuccess()
    }

    fun deleteFinanceEntry(entry: FinanceEntry) {
        val current = _bundle.value
        commitBundle(
            current.copy(finances = current.finances.filterNot { it.id == entry.id }),
            auditAction = "DELETE_FINANCE",
            auditTarget = "FINANCE",
            auditSummary = "Eliminato movimento tesoreria: ${entry.title}",
            toast = "Movimento eliminato"
        )
    }

    fun saveKitItem(item: KitItem, onSuccess: () -> Unit = {}) {
        val current = _bundle.value
        val club = current.club ?: return
        val isNew = item.id.isBlank()
        val saved = item.copy(
            id = if (isNew) newId("kit") else item.id,
            clubId = club.id,
            memberUids = listOf(guestUid),
            createdAt = item.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updated = (if (isNew) current.inventory + saved else current.inventory.map {
            if (it.id == saved.id) saved else it
        }).sortedWith(compareBy<KitItem> { it.categoryEnum.ordinal }.thenBy { it.name.lowercase() })
        commitBundle(
            current.copy(inventory = updated),
            auditAction = if (isNew) "ADD_KIT_ITEM" else "UPDATE_KIT_ITEM",
            auditTarget = "INVENTORY",
            auditSummary = "${if (isNew) "Aggiunto" else "Aggiornato"} articolo magazzino: ${saved.name}",
            toast = "Articolo magazzino salvato"
        )
        onSuccess()
    }

    fun deleteKitItem(item: KitItem) {
        val current = _bundle.value
        commitBundle(
            current.copy(inventory = current.inventory.filterNot { it.id == item.id }),
            auditAction = "DELETE_KIT_ITEM",
            auditTarget = "INVENTORY",
            auditSummary = "Rimosso articolo magazzino: ${item.name}",
            toast = "Articolo rimosso"
        )
    }

    fun createInvite(
        invitedEmail: String,
        role: ClubRole,
        permissions: Map<String, Boolean>,
        onCodeReady: (String) -> Unit
    ) {
        val current = _bundle.value
        val club = current.club ?: return
        val code = generateInviteCode()
        val invite = Invite(
            id = code,
            clubId = club.id,
            clubName = club.name,
            clubLogoUrl = club.logoUrl,
            invitedEmail = invitedEmail.trim().lowercase(),
            role = role.name,
            permissions = permissions,
            invitedByUid = guestUid,
            invitedByName = guestDisplayName,
            status = "PENDING",
            memberUids = listOf(guestUid),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        commitBundle(
            current.copy(invites = listOf(invite) + current.invites),
            auditAction = "CREATE_INVITE",
            auditTarget = "INVITE",
            auditSummary = "Creato invito locale ($code) per ${role.labelIt}",
            toast = "Invito creato (locale): $code"
        )
        onCodeReady(code)
    }

    fun revokeInvite(invite: Invite) {
        val current = _bundle.value
        val updated = current.invites.map {
            if (it.id == invite.id) it.copy(status = "REVOKED", updatedAt = Timestamp.now()) else it
        }
        commitBundle(
            current.copy(invites = updated),
            auditAction = "REVOKE_INVITE",
            auditTarget = "INVITE",
            auditSummary = "Revocato invito ${invite.id}",
            toast = "Invito revocato"
        )
    }

    fun showMessage(msg: String) {
        scope.launch { _feedback.emit(msg) }
    }

    private fun commitBundle(
        draft: ClubBundle,
        auditAction: String? = null,
        auditTarget: String? = null,
        auditSummary: String? = null,
        toast: String? = null
    ) {
        val club = draft.club
        val newLogs = if (club != null && auditAction != null && auditTarget != null && auditSummary != null) {
            listOf(
                AuditLog(
                    id = newId("log"),
                    clubId = club.id,
                    actorUid = guestUid,
                    actorName = guestDisplayName,
                    actorRole = ClubRole.OWNER.name,
                    action = auditAction,
                    targetType = auditTarget,
                    summary = auditSummary,
                    memberUids = listOf(guestUid),
                    createdAt = Timestamp.now()
                )
            ) + draft.auditLogs
        } else draft.auditLogs

        val unread = draft.communications.count { guestUid !in it.readByUids }
        val finalized = draft.copy(
            auditLogs = newLogs.take(100),
            seasonStats = computeStats(draft.events),
            unreadCommunicationsCount = unread
        )
        _bundle.value = finalized
        if (club != null) {
            _memberships.value = listOf(defaultMembership(club))
        }
        if (toast != null) {
            scope.launch { _feedback.emit(toast) }
        }
        scope.launch { saveToDisk(finalized) }
    }

    private fun computeStats(events: List<ClubEvent>): SeasonStats {
        val completedMatches = events.filter { it.isMatchLike && it.completed }.sortedBy { it.dateTimeMillis }
        var wins = 0
        var draws = 0
        var losses = 0
        var gf = 0
        var ga = 0
        var pts = 0
        val trend = mutableListOf<Pair<String, Int>>()
        completedMatches.forEach { m ->
            val scored = m.teamGoals()
            val conceded = m.concededGoals()
            gf += scored
            ga += conceded
            when {
                scored > conceded -> { wins++; pts += 3 }
                scored == conceded -> { draws++; pts += 1 }
                else -> losses++
            }
            trend += m.opponent.ifBlank { m.title }.take(8) to pts
        }
        return SeasonStats(
            played = completedMatches.size,
            wins = wins,
            draws = draws,
            losses = losses,
            goalsFor = gf,
            goalsAgainst = ga,
            points = pts,
            recentForm = completedMatches.takeLast(5).map { it.outcomeChar() },
            matchTrend = trend
        )
    }

    private suspend fun saveToDisk(bundle: ClubBundle) {
        withContext(Dispatchers.IO) {
            runCatching {
                val root = JSONObject()
                bundle.club?.let { c ->
                    root.put("club", JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("city", c.city)
                        put("stadium", c.stadium)
                        put("seasonName", c.seasonName)
                        put("accentColorId", c.accentColorId)
                        put("logoUrl", c.logoUrl ?: "")
                    })
                }
                root.put("players", JSONArray().apply {
                    bundle.players.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("firstName", p.firstName)
                            put("lastName", p.lastName)
                            put("photoUrl", p.photoUrl ?: "")
                            put("jerseyNumber", p.jerseyNumber)
                            put("position", p.position)
                            put("birthDate", p.birthDate)
                            put("appearances", p.appearances)
                            put("goals", p.goals)
                            put("assists", p.assists)
                            put("yellowCards", p.yellowCards)
                            put("redCards", p.redCards)
                            put("notes", p.notes)
                            put("fitnessStatus", p.fitnessStatus)
                            put("injuryNote", p.injuryNote)
                            put("expectedReturn", p.expectedReturn)
                            put("preferredFoot", p.preferredFoot)
                            put("rating", p.rating)
                        })
                    }
                })
                root.put("events", JSONArray().apply {
                    bundle.events.forEach { e ->
                        put(JSONObject().apply {
                            put("id", e.id)
                            put("type", e.type)
                            put("title", e.title)
                            put("opponent", e.opponent)
                            put("dateTimeMillis", e.dateTimeMillis)
                            put("venue", e.venue)
                            put("homeMatch", e.homeMatch)
                            put("completed", e.completed)
                            put("homeGoals", e.homeGoals)
                            put("awayGoals", e.awayGoals)
                            put("statsSynced", e.statsSynced)
                            put("notes", e.notes)
                            put("manOfTheMatchId", e.manOfTheMatchId)
                            put("calledUpIds", JSONArray(e.calledUpIds))
                            put("callUpResponses", JSONObject(e.callUpResponses))
                            put("callUpNotes", JSONObject(e.callUpNotes))
                            put("matchRatings", JSONObject(e.matchRatings))
                            put("scorers", JSONArray().apply {
                                e.scorers.forEach { sc ->
                                    put(JSONObject().apply {
                                        put("playerId", sc.playerId)
                                        put("playerName", sc.playerName)
                                        put("goals", sc.goals)
                                        put("assists", sc.assists)
                                    })
                                }
                            })
                            put("liveEvents", JSONArray().apply {
                                e.liveEvents.forEach { le ->
                                    put(JSONObject().apply {
                                        put("minute", le.minute)
                                        put("type", le.type)
                                        put("playerId", le.playerId)
                                        put("playerName", le.playerName)
                                        put("note", le.note)
                                    })
                                }
                            })
                        })
                    }
                })
                root.put("communications", JSONArray().apply {
                    bundle.communications.forEach { cm ->
                        put(JSONObject().apply {
                            put("id", cm.id)
                            put("title", cm.title)
                            put("body", cm.body)
                            put("category", cm.category)
                            put("pinned", cm.pinned)
                            put("targetRoles", JSONArray(cm.targetRoles))
                            put("readByUids", JSONArray(cm.readByUids))
                            put("createdMillis", cm.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                        })
                    }
                })
                root.put("sponsors", JSONArray().apply {
                    bundle.sponsors.forEach { sp ->
                        put(JSONObject().apply {
                            put("id", sp.id)
                            put("name", sp.name)
                            put("tier", sp.tier)
                            put("logoUrl", sp.logoUrl ?: "")
                            put("description", sp.description)
                            put("contactName", sp.contactName)
                            put("contactEmail", sp.contactEmail)
                            put("contactPhone", sp.contactPhone)
                            put("websiteUrl", sp.websiteUrl)
                        })
                    }
                })
                root.put("socialPosts", JSONArray().apply {
                    bundle.socialPosts.forEach { post ->
                        put(JSONObject().apply {
                            put("id", post.id)
                            put("title", post.title)
                            put("caption", post.caption)
                            put("platform", post.platform)
                            put("status", post.status)
                            put("scheduledAtMillis", post.scheduledAtMillis)
                            put("mediaUrl", post.mediaUrl ?: "")
                            put("assignedToUid", post.assignedToUid)
                            put("assignedToName", post.assignedToName)
                            put("notes", post.notes)
                        })
                    }
                })
                root.put("invites", JSONArray().apply {
                    bundle.invites.forEach { inv ->
                        put(JSONObject().apply {
                            put("id", inv.id)
                            put("invitedEmail", inv.invitedEmail)
                            put("role", inv.role)
                            put("status", inv.status)
                            put("permissions", JSONObject(inv.permissions))
                        })
                    }
                })
                root.put("auditLogs", JSONArray().apply {
                    bundle.auditLogs.forEach { log ->
                        put(JSONObject().apply {
                            put("id", log.id)
                            put("action", log.action)
                            put("targetType", log.targetType)
                            put("summary", log.summary)
                            put("createdMillis", log.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                        })
                    }
                })
                root.put("tactics", JSONArray().apply {
                    bundle.tactics.forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("title", t.title)
                            put("formation", t.formation)
                            put("strokesJson", t.strokesJson)
                            put("notes", t.notes)
                            put("slots", JSONArray().apply {
                                t.slots.forEach { sl ->
                                    put(JSONObject().apply {
                                        put("slotIndex", sl.slotIndex)
                                        put("roleLabel", sl.roleLabel)
                                        put("xRatio", sl.xRatio)
                                        put("yRatio", sl.yRatio)
                                        put("playerId", sl.playerId)
                                        put("playerName", sl.playerName)
                                        put("jerseyNumber", sl.jerseyNumber)
                                    })
                                }
                            })
                        })
                    }
                })
                root.put("finances", JSONArray().apply {
                    bundle.finances.forEach { f ->
                        put(JSONObject().apply {
                            put("id", f.id)
                            put("title", f.title)
                            put("type", f.type)
                            put("category", f.category)
                            put("amountCents", f.amountCents)
                            put("status", f.status)
                            put("dateMillis", f.dateMillis)
                            put("playerId", f.playerId)
                            put("playerName", f.playerName)
                            put("notes", f.notes)
                        })
                    }
                })
                root.put("inventory", JSONArray().apply {
                    bundle.inventory.forEach { k ->
                        put(JSONObject().apply {
                            put("id", k.id)
                            put("name", k.name)
                            put("category", k.category)
                            put("quantity", k.quantity)
                            put("sizesSummary", k.sizesSummary)
                            put("conditionNote", k.conditionNote)
                        })
                    }
                })
                file.writeText(root.toString())
            }
        }
    }

    private suspend fun loadFromDisk() {
        val loaded = withContext(Dispatchers.IO) {
            if (!file.exists()) return@withContext null
            runCatching {
                val root = JSONObject(file.readText())
                val base = initialEmptyBundle()
                val baseClub = base.club!!
                val clubJson = root.optJSONObject("club")
                val club = if (clubJson != null) {
                    baseClub.copy(
                        name = clubJson.optString("name", baseClub.name),
                        city = clubJson.optString("city", ""),
                        stadium = clubJson.optString("stadium", ""),
                        seasonName = clubJson.optString("seasonName", "2026/2027"),
                        accentColorId = clubJson.optString("accentColorId", "emerald"),
                        logoUrl = clubJson.optString("logoUrl", "").ifBlank { null }
                    )
                } else baseClub

                val players = mutableListOf<Player>()
                root.optJSONArray("players")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        players += Player(
                            id = o.getString("id"),
                            clubId = club.id,
                            firstName = o.optString("firstName"),
                            lastName = o.optString("lastName"),
                            photoUrl = o.optString("photoUrl", "").ifBlank { null },
                            jerseyNumber = o.optInt("jerseyNumber", 1),
                            position = o.optString("position", "MID"),
                            birthDate = o.optString("birthDate"),
                            appearances = o.optInt("appearances", 0),
                            goals = o.optInt("goals", 0),
                            assists = o.optInt("assists", 0),
                            yellowCards = o.optInt("yellowCards", 0),
                            redCards = o.optInt("redCards", 0),
                            notes = o.optString("notes"),
                            fitnessStatus = o.optString("fitnessStatus", "FIT"),
                            injuryNote = o.optString("injuryNote"),
                            expectedReturn = o.optString("expectedReturn"),
                            preferredFoot = o.optString("preferredFoot", "Destro"),
                            rating = o.optInt("rating", 75),
                            memberUids = listOf(guestUid)
                        )
                    }
                }

                val events = mutableListOf<ClubEvent>()
                root.optJSONArray("events")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val called = mutableListOf<String>()
                        o.optJSONArray("calledUpIds")?.let { ca ->
                            for (j in 0 until ca.length()) called += ca.getString(j)
                        }
                        val respMap = mutableMapOf<String, String>()
                        o.optJSONObject("callUpResponses")?.let { ro ->
                            ro.keys().forEach { k -> respMap[k] = ro.getString(k) }
                        }
                        val notesMap = mutableMapOf<String, String>()
                        o.optJSONObject("callUpNotes")?.let { no ->
                            no.keys().forEach { k -> notesMap[k] = no.getString(k) }
                        }
                        val ratingsMap = mutableMapOf<String, Int>()
                        o.optJSONObject("matchRatings")?.let { mro ->
                            mro.keys().forEach { k -> ratingsMap[k] = mro.optInt(k, 6) }
                        }
                        val scorers = mutableListOf<MatchScorer>()
                        o.optJSONArray("scorers")?.let { sa ->
                            for (j in 0 until sa.length()) {
                                val so = sa.getJSONObject(j)
                                scorers += MatchScorer(
                                    playerId = so.optString("playerId"),
                                    playerName = so.optString("playerName"),
                                    goals = so.optInt("goals", 1),
                                    assists = so.optInt("assists", 0)
                                )
                            }
                        }
                        val liveEvents = mutableListOf<MatchLiveEvent>()
                        o.optJSONArray("liveEvents")?.let { lea ->
                            for (j in 0 until lea.length()) {
                                val leo = lea.getJSONObject(j)
                                liveEvents += MatchLiveEvent(
                                    minute = leo.optInt("minute", 1),
                                    type = leo.optString("type", "GOAL"),
                                    playerId = leo.optString("playerId"),
                                    playerName = leo.optString("playerName"),
                                    note = leo.optString("note")
                                )
                            }
                        }
                        events += ClubEvent(
                            id = o.getString("id"),
                            clubId = club.id,
                            type = o.optString("type", "MATCH"),
                            title = o.optString("title"),
                            opponent = o.optString("opponent"),
                            dateTimeMillis = o.optLong("dateTimeMillis", 0L),
                            venue = o.optString("venue"),
                            homeMatch = o.optBoolean("homeMatch", true),
                            completed = o.optBoolean("completed", false),
                            homeGoals = o.optInt("homeGoals", 0),
                            awayGoals = o.optInt("awayGoals", 0),
                            scorers = scorers,
                            calledUpIds = called,
                            callUpResponses = respMap,
                            callUpNotes = notesMap,
                            statsSynced = o.optBoolean("statsSynced", false),
                            notes = o.optString("notes"),
                            liveEvents = liveEvents,
                            matchRatings = ratingsMap,
                            manOfTheMatchId = o.optString("manOfTheMatchId"),
                            memberUids = listOf(guestUid)
                        )
                    }
                }

                val comms = mutableListOf<Communication>()
                root.optJSONArray("communications")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val roles = mutableListOf<String>()
                        o.optJSONArray("targetRoles")?.let { ra -> for (j in 0 until ra.length()) roles += ra.getString(j) }
                        val readBy = mutableListOf<String>()
                        o.optJSONArray("readByUids")?.let { rba -> for (j in 0 until rba.length()) readBy += rba.getString(j) }
                        val createdMs = o.optLong("createdMillis", System.currentTimeMillis())
                        comms += Communication(
                            id = o.getString("id"),
                            clubId = club.id,
                            title = o.optString("title"),
                            body = o.optString("body"),
                            category = o.optString("category", "OFFICIAL"),
                            pinned = o.optBoolean("pinned", false),
                            targetRoles = roles,
                            authorUid = guestUid,
                            authorName = guestDisplayName,
                            readByUids = readBy,
                            memberUids = listOf(guestUid),
                            createdAt = Timestamp(Date(createdMs))
                        )
                    }
                }

                val sponsors = mutableListOf<Sponsor>()
                root.optJSONArray("sponsors")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        sponsors += Sponsor(
                            id = o.getString("id"),
                            clubId = club.id,
                            name = o.optString("name"),
                            tier = o.optString("tier", "SUPPORTER"),
                            logoUrl = o.optString("logoUrl", "").ifBlank { null },
                            description = o.optString("description"),
                            contactName = o.optString("contactName"),
                            contactEmail = o.optString("contactEmail"),
                            contactPhone = o.optString("contactPhone"),
                            websiteUrl = o.optString("websiteUrl"),
                            memberUids = listOf(guestUid)
                        )
                    }
                }

                val posts = mutableListOf<SocialPost>()
                root.optJSONArray("socialPosts")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        posts += SocialPost(
                            id = o.getString("id"),
                            clubId = club.id,
                            title = o.optString("title"),
                            caption = o.optString("caption"),
                            platform = o.optString("platform", "INSTAGRAM"),
                            status = o.optString("status", "IDEA"),
                            scheduledAtMillis = o.optLong("scheduledAtMillis", 0L),
                            mediaUrl = o.optString("mediaUrl", "").ifBlank { null },
                            assignedToUid = o.optString("assignedToUid"),
                            assignedToName = o.optString("assignedToName"),
                            notes = o.optString("notes"),
                            memberUids = listOf(guestUid)
                        )
                    }
                }

                val invites = mutableListOf<Invite>()
                root.optJSONArray("invites")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val perms = mutableMapOf<String, Boolean>()
                        o.optJSONObject("permissions")?.let { po ->
                            po.keys().forEach { k -> perms[k] = po.getBoolean(k) }
                        }
                        invites += Invite(
                            id = o.getString("id"),
                            clubId = club.id,
                            clubName = club.name,
                            invitedEmail = o.optString("invitedEmail"),
                            role = o.optString("role", "COLLABORATOR"),
                            permissions = perms,
                            invitedByUid = guestUid,
                            invitedByName = guestDisplayName,
                            status = o.optString("status", "PENDING"),
                            memberUids = listOf(guestUid)
                        )
                    }
                }

                val logs = mutableListOf<AuditLog>()
                root.optJSONArray("auditLogs")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val ms = o.optLong("createdMillis", System.currentTimeMillis())
                        logs += AuditLog(
                            id = o.getString("id"),
                            clubId = club.id,
                            actorUid = guestUid,
                            actorName = guestDisplayName,
                            actorRole = ClubRole.OWNER.name,
                            action = o.optString("action"),
                            targetType = o.optString("targetType"),
                            summary = o.optString("summary"),
                            memberUids = listOf(guestUid),
                            createdAt = Timestamp(Date(ms))
                        )
                    }
                }

                val tactics = mutableListOf<TacticBoard>()
                root.optJSONArray("tactics")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val slots = mutableListOf<TacticSlot>()
                        o.optJSONArray("slots")?.let { sa ->
                            for (j in 0 until sa.length()) {
                                val so = sa.getJSONObject(j)
                                slots += TacticSlot(
                                    slotIndex = so.optInt("slotIndex", j),
                                    roleLabel = so.optString("roleLabel"),
                                    xRatio = so.optDouble("xRatio", 0.5),
                                    yRatio = so.optDouble("yRatio", 0.5),
                                    playerId = so.optString("playerId"),
                                    playerName = so.optString("playerName"),
                                    jerseyNumber = so.optInt("jerseyNumber", 0)
                                )
                            }
                        }
                        tactics += TacticBoard(
                            id = o.getString("id"),
                            clubId = club.id,
                            title = o.optString("title"),
                            formation = o.optString("formation", "4-3-3"),
                            slots = slots,
                            strokesJson = o.optString("strokesJson"),
                            notes = o.optString("notes"),
                            memberUids = listOf(guestUid)
                        )
                    }
                }

                val finances = mutableListOf<FinanceEntry>()
                root.optJSONArray("finances")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        finances += FinanceEntry(
                            id = o.getString("id"),
                            clubId = club.id,
                            title = o.optString("title"),
                            type = o.optString("type", "EXPENSE"),
                            category = o.optString("category"),
                            amountCents = o.optLong("amountCents", 0L),
                            status = o.optString("status", "PAID"),
                            dateMillis = o.optLong("dateMillis", 0L),
                            playerId = o.optString("playerId"),
                            playerName = o.optString("playerName"),
                            notes = o.optString("notes"),
                            memberUids = listOf(guestUid)
                        )
                    }
                }

                val inventory = mutableListOf<KitItem>()
                root.optJSONArray("inventory")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        inventory += KitItem(
                            id = o.getString("id"),
                            clubId = club.id,
                            name = o.optString("name"),
                            category = o.optString("category", "EQUIPMENT"),
                            quantity = o.optInt("quantity", 1),
                            sizesSummary = o.optString("sizesSummary"),
                            conditionNote = o.optString("conditionNote"),
                            memberUids = listOf(guestUid)
                        )
                    }
                }

                base.copy(
                    club = club,
                    players = players,
                    events = events,
                    communications = comms,
                    sponsors = sponsors,
                    socialPosts = posts,
                    tactics = tactics,
                    finances = finances,
                    inventory = inventory,
                    invites = invites,
                    auditLogs = logs,
                    seasonStats = computeStats(events),
                    unreadCommunicationsCount = comms.count { guestUid !in it.readByUids }
                )
            }.getOrNull()
        }

        if (loaded != null) {
            _bundle.value = loaded
            loaded.club?.let { _memberships.value = listOf(defaultMembership(it)) }
        }
    }
}
