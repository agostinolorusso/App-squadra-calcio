package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClubCoreRepository
import com.example.data.ClubOperationsRepository
import com.example.data.friendlyFirestoreErrorMessage
import com.example.data.model.AuditLog
import com.example.data.model.Club
import com.example.data.model.ClubEvent
import com.example.data.model.ClubMember
import com.example.data.model.ClubRole
import com.example.data.model.Communication
import com.example.data.model.FinanceEntry
import com.example.data.model.Invite
import com.example.data.model.KitItem
import com.example.data.model.Player
import com.example.data.model.SeasonStats
import com.example.data.model.SocialPost
import com.example.data.model.SocialStatus
import com.example.data.model.Sponsor
import com.example.data.model.TacticBoard
import com.example.data.model.UserMembership
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ClubBundle(
    val club: Club?,
    val members: List<ClubMember>,
    val players: List<Player>,
    val events: List<ClubEvent>,
    val communications: List<Communication>,
    val sponsors: List<Sponsor>,
    val socialPosts: List<SocialPost>,
    val tactics: List<TacticBoard> = emptyList(),
    val finances: List<FinanceEntry> = emptyList(),
    val inventory: List<KitItem> = emptyList(),
    val invites: List<Invite>,
    val auditLogs: List<AuditLog>,
    val currentMember: ClubMember?,
    val seasonStats: SeasonStats,
    val unreadCommunicationsCount: Int
)

@OptIn(ExperimentalCoroutinesApi::class)
class ClubWorkspaceViewModel(
    private val coreRepo: ClubCoreRepository,
    private val opsRepo: ClubOperationsRepository,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String,
    val userPhotoUrl: String?,
    firebaseUser: FirebaseUser?
) : ViewModel() {

    private val _selectedClubId = MutableStateFlow<String?>(null)
    val selectedClubId: StateFlow<String?> = _selectedClubId.asStateFlow()

    private val _selectedEventIdForCallUps = MutableStateFlow<String?>(null)
    val selectedEventIdForCallUps: StateFlow<String?> = _selectedEventIdForCallUps.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val feedback = _feedback.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _invitePreview = MutableStateFlow<Invite?>(null)
    val invitePreview: StateFlow<Invite?> = _invitePreview.asStateFlow()

    private var lastSyncedMemberKey: String = ""

    init {
        if (firebaseUser != null) {
            viewModelScope.launch {
                coreRepo.syncUserProfile(firebaseUser)
            }
        }
    }

    val membershipsState: StateFlow<UiState<List<UserMembership>>> =
        coreRepo.observeMemberships(currentUserId)
            .toUiState("Caricamento società")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val activeClubIdFlow: Flow<String?> = combine(
        membershipsState,
        _selectedClubId
    ) { mState, selected ->
        when (mState) {
            is UiState.Success -> {
                val list = mState.data
                when {
                    list.isEmpty() -> null
                    selected != null && list.any { it.clubId == selected } -> selected
                    else -> list.first().clubId
                }
            }
            else -> null
        }
    }

    val workspaceState: StateFlow<UiState<ClubBundle?>> = activeClubIdFlow
        .flatMapLatest { clubId ->
            if (clubId == null) {
                flowOf<UiState<ClubBundle?>>(UiState.Success(null))
            } else {
                val clubFlow = coreRepo.observeClub(clubId, currentUserId)
                val membersFlow = coreRepo.observeMembers(clubId, currentUserId)
                val playersFlow = opsRepo.observePlayers(clubId, currentUserId)
                val eventsFlow = opsRepo.observeEvents(clubId, currentUserId)
                val commsFlow = opsRepo.observeCommunications(clubId, currentUserId)
                val sponsorsFlow = opsRepo.observeSponsors(clubId, currentUserId)
                val socialFlow = opsRepo.observeSocialPosts(clubId, currentUserId)
                val invitesFlow = coreRepo.observeInvites(clubId, currentUserId)
                val auditFlow = coreRepo.observeAuditLogs(clubId, currentUserId)
                val tacticsFlow = opsRepo.observeTactics(clubId, currentUserId)
                val financesFlow = opsRepo.observeFinances(clubId, currentUserId)
                val inventoryFlow = opsRepo.observeInventory(clubId, currentUserId)

                val part1 = combine(clubFlow, membersFlow, playersFlow, eventsFlow, commsFlow) { c, m, p, e, co ->
                    Tuple5(c, m, p, e, co)
                }
                val part2 = combine(sponsorsFlow, socialFlow, invitesFlow, auditFlow) { sp, so, inv, au ->
                    Tuple4(sp, so, inv, au)
                }
                val part3 = combine(tacticsFlow, financesFlow, inventoryFlow) { tac, fin, invt ->
                    Triple(tac, fin, invt)
                }

                combine(part1, part2, part3) { p1, p2, p3 ->
                    val club = p1.a
                    val members = p1.b
                    val players = p1.c
                    val events = p1.d
                    val comms = p1.e
                    val sponsors = p2.a
                    val social = p2.b
                    val invites = p2.c
                    val audits = p2.d
                    val tactics = p3.first
                    val finances = p3.second
                    val inventory = p3.third

                    val currentMember = members.firstOrNull { it.userId == currentUserId }
                    if (club != null && currentMember != null) {
                        val syncKey = "${club.id}:${club.memberUids.sorted().joinToString(",")}"
                        if (syncKey != lastSyncedMemberKey && club.memberUids.size > 1) {
                            lastSyncedMemberKey = syncKey
                            viewModelScope.launch {
                                coreRepo.syncMemberUidsAcrossClub(club.id, club.memberUids)
                            }
                        }
                    }

                    val stats = computeSeasonStats(events)
                    val unreadCount = comms.count { comm ->
                        val matchesRole = comm.targetRoles.isEmpty() ||
                            (currentMember != null && currentMember.role in comm.targetRoles)
                        matchesRole && currentUserId !in comm.readByUids
                    }

                    ClubBundle(
                        club = club,
                        members = members,
                        players = players,
                        events = events,
                        communications = comms,
                        sponsors = sponsors,
                        socialPosts = social,
                        tactics = tactics,
                        finances = finances,
                        inventory = inventory,
                        invites = invites,
                        auditLogs = audits,
                        currentMember = currentMember,
                        seasonStats = stats,
                        unreadCommunicationsCount = unreadCount
                    )
                }.toUiState("Caricamento dati club")
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private fun <T> Flow<T>.toUiState(label: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "$label failed", rootError)
                emit(UiState.Error(friendlyFirestoreErrorMessage(rootError)))
            }

    fun selectClub(clubId: String) {
        _selectedClubId.value = clubId
    }

    fun selectEventForCallUps(eventId: String?) {
        _selectedEventIdForCallUps.value = eventId
    }

    fun clearInvitePreview() {
        _invitePreview.value = null
    }

    fun lookupInvite(code: String) {
        viewModelScope.launch {
            _isBusy.value = true
            coreRepo.lookupInvite(code)
                .onSuccess { _invitePreview.value = it }
                .onFailure { _feedback.emit(friendlyFirestoreErrorMessage(it)) }
            _isBusy.value = false
        }
    }

    fun acceptInvite(invite: Invite, onJoined: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            coreRepo.acceptInvite(invite, userDisplayName, userEmail, userPhotoUrl)
                .onSuccess { clubId ->
                    _invitePreview.value = null
                    _selectedClubId.value = clubId
                    _feedback.emit("Accesso effettuato a ${invite.clubName}")
                    onJoined()
                }
                .onFailure { _feedback.emit(friendlyFirestoreErrorMessage(it)) }
            _isBusy.value = false
        }
    }

    fun createClub(
        name: String,
        city: String,
        stadium: String,
        seasonName: String,
        accentColorId: String,
        logoUrl: String?,
        onCreated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            coreRepo.createClub(
                name = name,
                city = city,
                stadium = stadium,
                seasonName = seasonName,
                accentColorId = accentColorId,
                logoUrl = logoUrl,
                userName = userDisplayName,
                userEmail = userEmail,
                userPhotoUrl = userPhotoUrl
            ).onSuccess { clubId ->
                _selectedClubId.value = clubId
                _feedback.emit("Società creata con successo")
                onCreated()
            }.onFailure {
                _feedback.emit(friendlyFirestoreErrorMessage(it))
            }
            _isBusy.value = false
        }
    }

    fun updateClub(
        club: Club,
        actor: ClubMember,
        name: String,
        city: String,
        stadium: String,
        seasonName: String,
        accentColorId: String,
        logoUrl: String?,
        onSuccess: () -> Unit = {}
    ) {
        runAction("Dati società aggiornati", onSuccess) {
            coreRepo.updateClub(club, name, city, stadium, seasonName, accentColorId, logoUrl, actor)
        }
    }

    fun createInvite(
        club: Club,
        actor: ClubMember,
        invitedEmail: String,
        role: ClubRole,
        permissions: Map<String, Boolean>,
        onCodeReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            coreRepo.createInvite(club, invitedEmail, role, permissions, actor)
                .onSuccess { code ->
                    _feedback.emit("Invito creato: $code")
                    onCodeReady(code)
                }
                .onFailure { _feedback.emit(friendlyFirestoreErrorMessage(it)) }
            _isBusy.value = false
        }
    }

    fun revokeInvite(club: Club, invite: Invite, actor: ClubMember) {
        runAction("Invito revocato") { coreRepo.revokeInvite(club, invite, actor) }
    }

    fun updateMemberPermissions(
        club: Club,
        target: ClubMember,
        newRole: ClubRole,
        newPermissions: Map<String, Boolean>,
        actor: ClubMember,
        onSuccess: () -> Unit = {}
    ) {
        runAction("Permessi aggiornati", onSuccess) {
            coreRepo.updateMemberPermissions(club, target, newRole, newPermissions, actor)
        }
    }

    fun removeMember(club: Club, target: ClubMember, actor: ClubMember) {
        runAction("Collaboratore rimosso") { coreRepo.removeMember(club, target, actor) }
    }

    fun removeStaleMembership(clubId: String) {
        runAction("Collegamento alla società rimosso") {
            coreRepo.removeStaleMembership(clubId).onSuccess {
                if (_selectedClubId.value == clubId) {
                    _selectedClubId.value = null
                }
            }
        }
    }

    fun savePlayer(club: Club, player: Player, actor: ClubMember, onSuccess: () -> Unit = {}) {
        runAction("Giocatore salvato", onSuccess) { opsRepo.savePlayer(club, player, actor) }
    }

    fun deletePlayer(club: Club, player: Player, actor: ClubMember) {
        runAction("Giocatore rimosso") { opsRepo.deletePlayer(club, player, actor) }
    }

    fun saveEvent(club: Club, event: ClubEvent, actor: ClubMember, onSuccess: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            opsRepo.saveEvent(club, event, actor)
                .onSuccess { id ->
                    _feedback.emit("Evento salvato")
                    onSuccess(id)
                }
                .onFailure { _feedback.emit(friendlyFirestoreErrorMessage(it)) }
            _isBusy.value = false
        }
    }

    fun deleteEvent(club: Club, event: ClubEvent, actor: ClubMember) {
        runAction("Evento eliminato") { opsRepo.deleteEvent(club, event, actor) }
    }

    fun updateCallUps(
        club: Club,
        event: ClubEvent,
        calledUpIds: List<String>,
        responses: Map<String, String>,
        notes: Map<String, String>,
        actor: ClubMember,
        onSuccess: () -> Unit = {}
    ) {
        runAction("Convocazioni aggiornate", onSuccess) {
            opsRepo.updateCallUps(club, event, calledUpIds, responses, notes, actor)
        }
    }

    fun syncMatchStatsToPlayers(club: Club, event: ClubEvent, players: List<Player>, actor: ClubMember) {
        runAction("Statistiche giocatori aggiornate dalla partita") {
            opsRepo.syncMatchStatsToPlayers(club, event, players, actor)
        }
    }

    fun saveCommunication(club: Club, comm: Communication, actor: ClubMember, onSuccess: () -> Unit = {}) {
        runAction("Comunicazione pubblicata", onSuccess) {
            opsRepo.saveCommunication(club, comm, actor)
        }
    }

    fun markCommunicationRead(clubId: String, comm: Communication) {
        viewModelScope.launch { opsRepo.markCommunicationRead(clubId, comm) }
    }

    fun markAllCommunicationsRead(clubId: String, comms: List<Communication>) {
        runAction("Tutte le comunicazioni segnate come lette") {
            opsRepo.markAllCommunicationsRead(clubId, comms)
        }
    }

    fun deleteCommunication(club: Club, comm: Communication, actor: ClubMember) {
        runAction("Comunicazione eliminata") { opsRepo.deleteCommunication(club, comm, actor) }
    }

    fun saveSponsor(club: Club, sponsor: Sponsor, actor: ClubMember, onSuccess: () -> Unit = {}) {
        runAction("Sponsor salvato", onSuccess) { opsRepo.saveSponsor(club, sponsor, actor) }
    }

    fun deleteSponsor(club: Club, sponsor: Sponsor, actor: ClubMember) {
        runAction("Sponsor eliminato") { opsRepo.deleteSponsor(club, sponsor, actor) }
    }

    fun saveSocialPost(club: Club, post: SocialPost, actor: ClubMember, onSuccess: () -> Unit = {}) {
        runAction("Contenuto social salvato", onSuccess) { opsRepo.saveSocialPost(club, post, actor) }
    }

    fun updateSocialStatus(club: Club, post: SocialPost, status: SocialStatus, actor: ClubMember) {
        runAction("Stato aggiornato: ${status.labelIt}") {
            opsRepo.updateSocialStatus(club, post, status, actor)
        }
    }

    fun deleteSocialPost(club: Club, post: SocialPost, actor: ClubMember) {
        runAction("Contenuto eliminato") { opsRepo.deleteSocialPost(club, post, actor) }
    }

    fun saveTactic(club: Club, tactic: TacticBoard, actor: ClubMember, onSuccess: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            opsRepo.saveTactic(club, tactic, actor)
                .onSuccess { id ->
                    _feedback.emit("Lavagna tattica salvata")
                    onSuccess(id)
                }
                .onFailure { _feedback.emit(friendlyFirestoreErrorMessage(it)) }
            _isBusy.value = false
        }
    }

    fun deleteTactic(club: Club, tactic: TacticBoard, actor: ClubMember) {
        runAction("Schema tattico eliminato") { opsRepo.deleteTactic(club, tactic, actor) }
    }

    fun saveFinanceEntry(club: Club, entry: FinanceEntry, actor: ClubMember, onSuccess: () -> Unit = {}) {
        runAction("Movimento salvato", onSuccess) { opsRepo.saveFinanceEntry(club, entry, actor) }
    }

    fun deleteFinanceEntry(club: Club, entry: FinanceEntry, actor: ClubMember) {
        runAction("Movimento eliminato") { opsRepo.deleteFinanceEntry(club, entry, actor) }
    }

    fun saveKitItem(club: Club, item: KitItem, actor: ClubMember, onSuccess: () -> Unit = {}) {
        runAction("Articolo magazzino salvato", onSuccess) { opsRepo.saveKitItem(club, item, actor) }
    }

    fun deleteKitItem(club: Club, item: KitItem, actor: ClubMember) {
        runAction("Articolo rimosso") { opsRepo.deleteKitItem(club, item, actor) }
    }

    private fun runAction(
        successMsg: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            block()
                .onSuccess {
                    _feedback.emit(successMsg)
                    onSuccess()
                }
                .onFailure {
                    _feedback.emit(friendlyFirestoreErrorMessage(it))
                }
            _isBusy.value = false
        }
    }

    private fun computeSeasonStats(events: List<ClubEvent>): SeasonStats {
        val completedMatches = events
            .filter { it.isMatchLike && it.completed }
            .sortedBy { it.dateTimeMillis }
        var wins = 0
        var draws = 0
        var losses = 0
        var gf = 0
        var ga = 0
        var runningPoints = 0
        val trend = mutableListOf<Pair<String, Int>>()

        completedMatches.forEach { m ->
            val scored = m.teamGoals()
            val conceded = m.concededGoals()
            gf += scored
            ga += conceded
            when {
                scored > conceded -> {
                    wins++
                    runningPoints += 3
                }
                scored == conceded -> {
                    draws++
                    runningPoints += 1
                }
                else -> losses++
            }
            val label = m.opponent.ifBlank { m.title }.take(8)
            trend += label to runningPoints
        }

        val form = completedMatches.takeLast(5).map { it.outcomeChar() }
        return SeasonStats(
            played = completedMatches.size,
            wins = wins,
            draws = draws,
            losses = losses,
            goalsFor = gf,
            goalsAgainst = ga,
            points = runningPoints,
            recentForm = form,
            matchTrend = trend
        )
    }

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
    private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    private companion object {
        const val TAG = "ClubWorkspaceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
