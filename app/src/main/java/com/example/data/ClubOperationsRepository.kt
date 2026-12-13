package com.example.data

import com.example.data.model.CallUpStatus
import com.example.data.model.Club
import com.example.data.model.ClubEvent
import com.example.data.model.ClubMember
import com.example.data.model.Communication
import com.example.data.model.FinanceEntry
import com.example.data.model.FitnessStatus
import com.example.data.model.KitItem
import com.example.data.model.MatchScorer
import com.example.data.model.Player
import com.example.data.model.SocialPost
import com.example.data.model.SocialStatus
import com.example.data.model.Sponsor
import com.example.data.model.TacticBoard
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ClubOperationsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Utente non autenticato.")

    private fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private fun auditMap(
        clubId: String,
        actor: ClubMember,
        action: String,
        targetType: String,
        summary: String,
        memberUids: List<String>
    ): Map<String, Any> = mapOf(
        "clubId" to clubId,
        "actorUid" to actor.userId,
        "actorName" to actor.displayName.ifBlank { "Collaboratore" }.take(80),
        "actorRole" to actor.role,
        "action" to action.take(80),
        "targetType" to targetType.take(40),
        "summary" to summary.take(300),
        "memberUids" to memberUids,
        "createdAt" to FieldValue.serverTimestamp()
    )

    // --- STREAMS ---

    fun observePlayers(clubId: String, uid: String): Flow<List<Player>> = flow {
        val path = "clubs/$clubId/players"
        emitAll(
            db.collection("clubs").document(clubId).collection("players")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Player::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<Player> { it.positionEnum.ordinal }.thenBy { it.jerseyNumber })
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeEvents(clubId: String, uid: String): Flow<List<ClubEvent>> = flow {
        val path = "clubs/$clubId/events"
        emitAll(
            db.collection("clubs").document(clubId).collection("events")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClubEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.dateTimeMillis }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCommunications(clubId: String, uid: String): Flow<List<Communication>> = flow {
        val path = "clubs/$clubId/communications"
        emitAll(
            db.collection("clubs").document(clubId).collection("communications")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Communication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Communication> { it.pinned }
                                .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSponsors(clubId: String, uid: String): Flow<List<Sponsor>> = flow {
        val path = "clubs/$clubId/sponsors"
        emitAll(
            db.collection("clubs").document(clubId).collection("sponsors")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Sponsor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<Sponsor> { it.tierEnum.sortOrder }.thenBy { it.name.lowercase() })
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSocialPosts(clubId: String, uid: String): Flow<List<SocialPost>> = flow {
        val path = "clubs/$clubId/social_posts"
        emitAll(
            db.collection("clubs").document(clubId).collection("social_posts")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SocialPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.scheduledAtMillis }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTactics(clubId: String, uid: String): Flow<List<TacticBoard>> = flow {
        val path = "clubs/$clubId/tactics"
        emitAll(
            db.collection("clubs").document(clubId).collection("tactics")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TacticBoard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeFinances(clubId: String, uid: String): Flow<List<FinanceEntry>> = flow {
        val path = "clubs/$clubId/finances"
        emitAll(
            db.collection("clubs").document(clubId).collection("finances")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FinanceEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateMillis }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeInventory(clubId: String, uid: String): Flow<List<KitItem>> = flow {
        val path = "clubs/$clubId/inventory"
        emitAll(
            db.collection("clubs").document(clubId).collection("inventory")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(KitItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<KitItem> { it.categoryEnum.ordinal }.thenBy { it.name.lowercase() })
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    // --- SQUAD PLAYERS ---

    suspend fun savePlayer(club: Club, player: Player, actor: ClubMember): Result<Unit> {
        val isNew = player.id.isBlank()
        val playerId = if (isNew) newId("plr") else player.id
        val path = "clubs/${club.id}/players/$playerId"
        return try {
            requireUid()
            val first = player.firstName.trim().take(60)
            val last = player.lastName.trim().take(60)
            require(first.isNotEmpty() && last.isNotEmpty()) { "Nome e cognome sono obbligatori." }
            val jersey = player.jerseyNumber.coerceIn(1, 99)

            val clubRef = db.collection("clubs").document(club.id)
            val docRef = clubRef.collection("players").document(playerId)
            val batch = db.batch()
            if (isNew) {
                val payload = buildMap<String, Any> {
                    put("clubId", club.id)
                    put("firstName", first)
                    put("lastName", last)
                    player.photoUrl?.takeIf { it.isNotBlank() && it.length <= 80000 }?.let { put("photoUrl", it) }
                    put("jerseyNumber", jersey)
                    put("position", player.positionEnum.name)
                    put("birthDate", player.birthDate.trim().take(20))
                    put("appearances", player.appearances.coerceIn(0, 1000))
                    put("goals", player.goals.coerceIn(0, 1000))
                    put("assists", player.assists.coerceIn(0, 1000))
                    put("yellowCards", player.yellowCards.coerceIn(0, 200))
                    put("redCards", player.redCards.coerceIn(0, 100))
                    put("notes", player.notes.trim().take(1000))
                    put("fitnessStatus", player.fitnessEnum.name)
                    put("injuryNote", player.injuryNote.trim().take(400))
                    put("expectedReturn", player.expectedReturn.trim().take(40))
                    put("preferredFoot", player.preferredFoot.trim().ifBlank { "Destro" }.take(30))
                    put("rating", player.rating.coerceIn(1, 99))
                    put("memberUids", club.memberUids)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(docRef, payload)
            } else {
                val updates = buildMap<String, Any> {
                    put("firstName", first)
                    put("lastName", last)
                    player.photoUrl?.takeIf { it.isNotBlank() && it.length <= 80000 }?.let { put("photoUrl", it) }
                    put("jerseyNumber", jersey)
                    put("position", player.positionEnum.name)
                    put("birthDate", player.birthDate.trim().take(20))
                    put("appearances", player.appearances.coerceIn(0, 1000))
                    put("goals", player.goals.coerceIn(0, 1000))
                    put("assists", player.assists.coerceIn(0, 1000))
                    put("yellowCards", player.yellowCards.coerceIn(0, 200))
                    put("redCards", player.redCards.coerceIn(0, 100))
                    put("notes", player.notes.trim().take(1000))
                    put("fitnessStatus", player.fitnessEnum.name)
                    put("injuryNote", player.injuryNote.trim().take(400))
                    put("expectedReturn", player.expectedReturn.trim().take(40))
                    put("preferredFoot", player.preferredFoot.trim().ifBlank { "Destro" }.take(30))
                    put("rating", player.rating.coerceIn(1, 99))
                    put("memberUids", club.memberUids)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(docRef, updates)
            }

            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = if (isNew) "ADD_PLAYER" else "UPDATE_PLAYER",
                    targetType = "PLAYER",
                    summary = "${if (isNew) "Aggiunto" else "Modificato"} giocatore #$jersey $first $last",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlayer(club: Club, player: Player, actor: ClubMember): Result<Unit> {
        val path = "clubs/${club.id}/players/${player.id}"
        return try {
            requireUid()
            val clubRef = db.collection("clubs").document(club.id)
            val batch = db.batch()
            batch.delete(clubRef.collection("players").document(player.id))
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = "DELETE_PLAYER",
                    targetType = "PLAYER",
                    summary = "Rimosso giocatore ${player.fullName}",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- EVENTS, MATCHES, CALL-UPS ---

    suspend fun saveEvent(club: Club, event: ClubEvent, actor: ClubMember): Result<String> {
        val isNew = event.id.isBlank()
        val eventId = if (isNew) newId("evt") else event.id
        val path = "clubs/${club.id}/events/$eventId"
        return try {
            requireUid()
            val title = event.title.trim().take(120)
            require(title.isNotEmpty()) { "Il titolo dell'evento è obbligatorio." }
            val scorerMaps = event.scorers.take(30).map { s ->
                mapOf(
                    "playerId" to s.playerId,
                    "playerName" to s.playerName.take(80),
                    "goals" to s.goals.coerceIn(0, 20),
                    "assists" to s.assists.coerceIn(0, 20)
                )
            }
            val liveEventMaps = event.liveEvents.take(60).map { le ->
                mapOf(
                    "minute" to le.minute.coerceIn(1, 130),
                    "type" to le.type.take(20),
                    "playerId" to le.playerId.take(128),
                    "playerName" to le.playerName.take(80),
                    "note" to le.note.take(160)
                )
            }
            val cleanRatings = event.matchRatings.mapValues { it.value.coerceIn(1, 10) }
            val clubRef = db.collection("clubs").document(club.id)
            val docRef = clubRef.collection("events").document(eventId)
            val batch = db.batch()
            if (isNew) {
                batch.set(
                    docRef,
                    mapOf(
                        "clubId" to club.id,
                        "type" to event.typeEnum.name,
                        "title" to title,
                        "opponent" to event.opponent.trim().take(100),
                        "dateTimeMillis" to event.dateTimeMillis.coerceAtLeast(1L),
                        "venue" to event.venue.trim().take(120),
                        "homeMatch" to event.homeMatch,
                        "completed" to event.completed,
                        "homeGoals" to event.homeGoals.coerceIn(0, 99),
                        "awayGoals" to event.awayGoals.coerceIn(0, 99),
                        "scorers" to scorerMaps,
                        "calledUpIds" to event.calledUpIds.take(50),
                        "callUpResponses" to event.callUpResponses,
                        "callUpNotes" to event.callUpNotes,
                        "statsSynced" to event.statsSynced,
                        "notes" to event.notes.trim().take(1500),
                        "liveEvents" to liveEventMaps,
                        "matchRatings" to cleanRatings,
                        "manOfTheMatchId" to event.manOfTheMatchId.take(128),
                        "memberUids" to club.memberUids,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    docRef,
                    mapOf(
                        "type" to event.typeEnum.name,
                        "title" to title,
                        "opponent" to event.opponent.trim().take(100),
                        "dateTimeMillis" to event.dateTimeMillis.coerceAtLeast(1L),
                        "venue" to event.venue.trim().take(120),
                        "homeMatch" to event.homeMatch,
                        "completed" to event.completed,
                        "homeGoals" to event.homeGoals.coerceIn(0, 99),
                        "awayGoals" to event.awayGoals.coerceIn(0, 99),
                        "scorers" to scorerMaps,
                        "calledUpIds" to event.calledUpIds.take(50),
                        "callUpResponses" to event.callUpResponses,
                        "callUpNotes" to event.callUpNotes,
                        "statsSynced" to event.statsSynced,
                        "notes" to event.notes.trim().take(1500),
                        "liveEvents" to liveEventMaps,
                        "matchRatings" to cleanRatings,
                        "manOfTheMatchId" to event.manOfTheMatchId.take(128),
                        "memberUids" to club.memberUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = if (isNew) "CREATE_EVENT" else "UPDATE_EVENT",
                    targetType = "EVENT",
                    summary = "${if (isNew) "Creato" else "Aggiornato"} ${event.typeEnum.labelIt}: $title",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(eventId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEvent(club: Club, event: ClubEvent, actor: ClubMember): Result<Unit> {
        val path = "clubs/${club.id}/events/${event.id}"
        return try {
            requireUid()
            val clubRef = db.collection("clubs").document(club.id)
            val batch = db.batch()
            batch.delete(clubRef.collection("events").document(event.id))
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = "DELETE_EVENT",
                    targetType = "EVENT",
                    summary = "Eliminato evento: ${event.title}",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCallUps(
        club: Club,
        event: ClubEvent,
        calledUpIds: List<String>,
        responses: Map<String, String>,
        notes: Map<String, String>,
        actor: ClubMember
    ): Result<Unit> {
        val path = "clubs/${club.id}/events/${event.id}"
        return try {
            requireUid()
            val sanitizedResponses = responses.filterKeys { it in calledUpIds }
            val sanitizedNotes = notes.filterKeys { it in calledUpIds }.mapValues { it.value.take(160) }
            val clubRef = db.collection("clubs").document(club.id)
            val batch = db.batch()
            batch.update(
                clubRef.collection("events").document(event.id),
                mapOf(
                    "calledUpIds" to calledUpIds.distinct().take(50),
                    "callUpResponses" to sanitizedResponses,
                    "callUpNotes" to sanitizedNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = "UPDATE_CALLUPS",
                    targetType = "CALLUP",
                    summary = "Aggiornate convocazioni (${calledUpIds.size} giocatori) per ${event.title}",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncMatchStatsToPlayers(
        club: Club,
        event: ClubEvent,
        players: List<Player>,
        actor: ClubMember
    ): Result<Unit> {
        val path = "clubs/${club.id}/events/${event.id}"
        return try {
            requireUid()
            require(event.completed && !event.statsSynced) { "Le statistiche di questa partita sono già state sincronizzate o la partita non è conclusa." }
            val clubRef = db.collection("clubs").document(club.id)
            val batch = db.batch()

            val participants = event.calledUpIds.filter { pid ->
                CallUpStatus.fromRaw(event.callUpResponses[pid]) != CallUpStatus.UNAVAILABLE
            }.toSet()
            val scorerMap = event.scorers.associateBy { it.playerId }

            players.forEach { player ->
                val scorer = scorerMap[player.id]
                val played = player.id in participants || scorer != null
                if (played) {
                    val newApps = (player.appearances + 1).coerceAtMost(1000)
                    val newGoals = (player.goals + (scorer?.goals ?: 0)).coerceAtMost(1000)
                    val newAssists = (player.assists + (scorer?.assists ?: 0)).coerceAtMost(1000)
                    batch.update(
                        clubRef.collection("players").document(player.id),
                        mapOf(
                            "appearances" to newApps,
                            "goals" to newGoals,
                            "assists" to newAssists,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.update(
                clubRef.collection("events").document(event.id),
                mapOf("statsSynced" to true, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = "SYNC_MATCH_STATS",
                    targetType = "STATS",
                    summary = "Sincronizzate statistiche giocatori da ${event.title}",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- COMMUNICATIONS ---

    suspend fun saveCommunication(club: Club, comm: Communication, actor: ClubMember): Result<Unit> {
        val isNew = comm.id.isBlank()
        val commId = if (isNew) newId("comm") else comm.id
        val path = "clubs/${club.id}/communications/$commId"
        return try {
            val uid = requireUid()
            val title = comm.title.trim().take(140)
            val body = comm.body.trim().take(3000)
            require(title.isNotEmpty() && body.isNotEmpty()) { "Titolo e messaggio sono obbligatori." }

            val clubRef = db.collection("clubs").document(club.id)
            val docRef = clubRef.collection("communications").document(commId)
            val batch = db.batch()
            if (isNew) {
                batch.set(
                    docRef,
                    mapOf(
                        "clubId" to club.id,
                        "title" to title,
                        "body" to body,
                        "category" to comm.categoryEnum.name,
                        "pinned" to comm.pinned,
                        "targetRoles" to comm.targetRoles.take(10),
                        "authorUid" to uid,
                        "authorName" to actor.displayName.ifBlank { "Staff" }.take(80),
                        "readByUids" to listOf(uid),
                        "memberUids" to club.memberUids,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    docRef,
                    mapOf(
                        "title" to title,
                        "body" to body,
                        "category" to comm.categoryEnum.name,
                        "pinned" to comm.pinned,
                        "targetRoles" to comm.targetRoles.take(10),
                        "memberUids" to club.memberUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = if (isNew) "PUBLISH_COMM" else "UPDATE_COMM",
                    targetType = "COMMUNICATION",
                    summary = "${if (isNew) "Pubblicata" else "Aggiornata"} comunicazione: $title",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markCommunicationRead(clubId: String, comm: Communication): Result<Unit> {
        val path = "clubs/$clubId/communications/${comm.id}"
        return try {
            val uid = requireUid()
            if (uid in comm.readByUids) return Result.success(Unit)
            val updated = (comm.readByUids + uid).distinct().take(50)
            db.collection("clubs").document(clubId).collection("communications").document(comm.id)
                .update(mapOf("readByUids" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllCommunicationsRead(clubId: String, comms: List<Communication>): Result<Unit> {
        val path = "clubs/$clubId/communications"
        return try {
            val uid = requireUid()
            val unread = comms.filter { uid !in it.readByUids }
            if (unread.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unread.forEach { comm ->
                val updated = (comm.readByUids + uid).distinct().take(50)
                batch.update(
                    db.collection("clubs").document(clubId).collection("communications").document(comm.id),
                    mapOf("readByUids" to updated, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunication(club: Club, comm: Communication, actor: ClubMember): Result<Unit> {
        val path = "clubs/${club.id}/communications/${comm.id}"
        return try {
            requireUid()
            val clubRef = db.collection("clubs").document(club.id)
            val batch = db.batch()
            batch.delete(clubRef.collection("communications").document(comm.id))
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = "DELETE_COMM",
                    targetType = "COMMUNICATION",
                    summary = "Rimossa comunicazione: ${comm.title}",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SPONSORS ---

    suspend fun saveSponsor(club: Club, sponsor: Sponsor, actor: ClubMember): Result<Unit> {
        val isNew = sponsor.id.isBlank()
        val sponsorId = if (isNew) newId("spn") else sponsor.id
        val path = "clubs/${club.id}/sponsors/$sponsorId"
        return try {
            requireUid()
            val name = sponsor.name.trim().take(100)
            require(name.isNotEmpty()) { "Il nome dello sponsor è obbligatorio." }
            val clubRef = db.collection("clubs").document(club.id)
            val docRef = clubRef.collection("sponsors").document(sponsorId)
            val batch = db.batch()
            if (isNew) {
                val payload = buildMap<String, Any> {
                    put("clubId", club.id)
                    put("name", name)
                    put("tier", sponsor.tierEnum.name)
                    sponsor.logoUrl?.takeIf { it.isNotBlank() && it.length <= 80000 }?.let { put("logoUrl", it) }
                    put("description", sponsor.description.trim().take(1000))
                    put("contactName", sponsor.contactName.trim().take(80))
                    put("contactEmail", sponsor.contactEmail.trim().take(120))
                    put("contactPhone", sponsor.contactPhone.trim().take(40))
                    put("websiteUrl", sponsor.websiteUrl.trim().take(250))
                    put("memberUids", club.memberUids)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(docRef, payload)
            } else {
                val updates = buildMap<String, Any> {
                    put("name", name)
                    put("tier", sponsor.tierEnum.name)
                    sponsor.logoUrl?.takeIf { it.isNotBlank() && it.length <= 80000 }?.let { put("logoUrl", it) }
                    put("description", sponsor.description.trim().take(1000))
                    put("contactName", sponsor.contactName.trim().take(80))
                    put("contactEmail", sponsor.contactEmail.trim().take(120))
                    put("contactPhone", sponsor.contactPhone.trim().take(40))
                    put("websiteUrl", sponsor.websiteUrl.trim().take(250))
                    put("memberUids", club.memberUids)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(docRef, updates)
            }
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = if (isNew) "ADD_SPONSOR" else "UPDATE_SPONSOR",
                    targetType = "SPONSOR",
                    summary = "${if (isNew) "Aggiunto" else "Aggiornato"} sponsor $name (${sponsor.tierEnum.labelIt})",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSponsor(club: Club, sponsor: Sponsor, actor: ClubMember): Result<Unit> {
        val path = "clubs/${club.id}/sponsors/${sponsor.id}"
        return try {
            requireUid()
            val clubRef = db.collection("clubs").document(club.id)
            val batch = db.batch()
            batch.delete(clubRef.collection("sponsors").document(sponsor.id))
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = "DELETE_SPONSOR",
                    targetType = "SPONSOR",
                    summary = "Rimosso sponsor ${sponsor.name}",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SOCIAL MEDIA ---

    suspend fun saveSocialPost(club: Club, post: SocialPost, actor: ClubMember): Result<Unit> {
        val isNew = post.id.isBlank()
        val postId = if (isNew) newId("soc") else post.id
        val path = "clubs/${club.id}/social_posts/$postId"
        return try {
            requireUid()
            val title = post.title.trim().take(140)
            require(title.isNotEmpty()) { "Il titolo del contenuto è obbligatorio." }
            val clubRef = db.collection("clubs").document(club.id)
            val docRef = clubRef.collection("social_posts").document(postId)
            val batch = db.batch()
            if (isNew) {
                val payload = buildMap<String, Any> {
                    put("clubId", club.id)
                    put("title", title)
                    put("caption", post.caption.trim().take(2500))
                    put("platform", post.platformEnum.name)
                    put("status", post.statusEnum.name)
                    put("scheduledAtMillis", post.scheduledAtMillis.coerceAtLeast(0L))
                    post.mediaUrl?.takeIf { it.isNotBlank() && it.length <= 80000 }?.let { put("mediaUrl", it) }
                    put("assignedToUid", post.assignedToUid.take(128))
                    put("assignedToName", post.assignedToName.take(80))
                    put("notes", post.notes.trim().take(1000))
                    put("memberUids", club.memberUids)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(docRef, payload)
            } else {
                val updates = buildMap<String, Any> {
                    put("title", title)
                    put("caption", post.caption.trim().take(2500))
                    put("platform", post.platformEnum.name)
                    put("status", post.statusEnum.name)
                    put("scheduledAtMillis", post.scheduledAtMillis.coerceAtLeast(0L))
                    post.mediaUrl?.takeIf { it.isNotBlank() && it.length <= 80000 }?.let { put("mediaUrl", it) }
                    put("assignedToUid", post.assignedToUid.take(128))
                    put("assignedToName", post.assignedToName.take(80))
                    put("notes", post.notes.trim().take(1000))
                    put("memberUids", club.memberUids)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(docRef, updates)
            }
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = if (isNew) "CREATE_SOCIAL" else "UPDATE_SOCIAL",
                    targetType = "SOCIAL",
                    summary = "${if (isNew) "Creato" else "Aggiornato"} post ${post.platformEnum.labelIt}: $title (${post.statusEnum.labelIt})",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSocialStatus(club: Club, post: SocialPost, newStatus: SocialStatus, actor: ClubMember): Result<Unit> {
        val path = "clubs/${club.id}/social_posts/${post.id}"
        return try {
            requireUid()
            val clubRef = db.collection("clubs").document(club.id)
            val batch = db.batch()
            batch.update(
                clubRef.collection("social_posts").document(post.id),
                mapOf("status" to newStatus.name, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = "STATUS_SOCIAL",
                    targetType = "SOCIAL",
                    summary = "Stato '${post.title}' -> ${newStatus.labelIt}",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSocialPost(club: Club, post: SocialPost, actor: ClubMember): Result<Unit> {
        val path = "clubs/${club.id}/social_posts/${post.id}"
        return try {
            requireUid()
            val clubRef = db.collection("clubs").document(club.id)
            val batch = db.batch()
            batch.delete(clubRef.collection("social_posts").document(post.id))
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = "DELETE_SOCIAL",
                    targetType = "SOCIAL",
                    summary = "Eliminato contenuto social: ${post.title}",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- TACTICS BOARD ---

    suspend fun saveTactic(club: Club, tactic: TacticBoard, actor: ClubMember): Result<String> {
        val isNew = tactic.id.isBlank()
        val tacticId = if (isNew) newId("tac") else tactic.id
        val path = "clubs/${club.id}/tactics/$tacticId"
        return try {
            requireUid()
            val title = tactic.title.trim().take(100)
            require(title.isNotEmpty()) { "Il titolo dello schema tattico è obbligatorio." }
            val slotMaps = tactic.slots.take(18).map { sl ->
                mapOf(
                    "slotIndex" to sl.slotIndex,
                    "roleLabel" to sl.roleLabel.take(20),
                    "xRatio" to sl.xRatio.coerceIn(0.02, 0.98),
                    "yRatio" to sl.yRatio.coerceIn(0.02, 0.98),
                    "playerId" to sl.playerId.take(128),
                    "playerName" to sl.playerName.take(80),
                    "jerseyNumber" to sl.jerseyNumber.coerceIn(0, 99)
                )
            }
            val clubRef = db.collection("clubs").document(club.id)
            val docRef = clubRef.collection("tactics").document(tacticId)
            val batch = db.batch()
            if (isNew) {
                batch.set(
                    docRef,
                    mapOf(
                        "clubId" to club.id,
                        "title" to title,
                        "formation" to tactic.formation.trim().ifBlank { "4-3-3" }.take(30),
                        "slots" to slotMaps,
                        "strokesJson" to tactic.strokesJson.take(40000),
                        "notes" to tactic.notes.trim().take(1000),
                        "memberUids" to club.memberUids,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    docRef,
                    mapOf(
                        "title" to title,
                        "formation" to tactic.formation.trim().ifBlank { "4-3-3" }.take(30),
                        "slots" to slotMaps,
                        "strokesJson" to tactic.strokesJson.take(40000),
                        "notes" to tactic.notes.trim().take(1000),
                        "memberUids" to club.memberUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = if (isNew) "CREATE_TACTIC" else "UPDATE_TACTIC",
                    targetType = "TACTIC",
                    summary = "${if (isNew) "Creato" else "Aggiornato"} schema tattico: $title (${tactic.formation})",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(tacticId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTactic(club: Club, tactic: TacticBoard, actor: ClubMember): Result<Unit> {
        val path = "clubs/${club.id}/tactics/${tactic.id}"
        return try {
            requireUid()
            val clubRef = db.collection("clubs").document(club.id)
            val batch = db.batch()
            batch.delete(clubRef.collection("tactics").document(tactic.id))
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = "DELETE_TACTIC",
                    targetType = "TACTIC",
                    summary = "Eliminato schema tattico: ${tactic.title}",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- TREASURY / FINANCES ---

    suspend fun saveFinanceEntry(club: Club, entry: FinanceEntry, actor: ClubMember): Result<Unit> {
        val isNew = entry.id.isBlank()
        val entryId = if (isNew) newId("fin") else entry.id
        val path = "clubs/${club.id}/finances/$entryId"
        return try {
            requireUid()
            val title = entry.title.trim().take(120)
            require(title.isNotEmpty()) { "La descrizione del movimento è obbligatoria." }
            val clubRef = db.collection("clubs").document(club.id)
            val docRef = clubRef.collection("finances").document(entryId)
            val batch = db.batch()
            if (isNew) {
                batch.set(
                    docRef,
                    mapOf(
                        "clubId" to club.id,
                        "title" to title,
                        "type" to entry.typeEnum.name,
                        "category" to entry.category.trim().take(60),
                        "amountCents" to entry.amountCents.coerceIn(0L, 1_000_000_000L),
                        "status" to entry.statusEnum.name,
                        "dateMillis" to entry.dateMillis.coerceAtLeast(0L),
                        "playerId" to entry.playerId.take(128),
                        "playerName" to entry.playerName.trim().take(120),
                        "notes" to entry.notes.trim().take(1000),
                        "memberUids" to club.memberUids,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    docRef,
                    mapOf(
                        "title" to title,
                        "type" to entry.typeEnum.name,
                        "category" to entry.category.trim().take(60),
                        "amountCents" to entry.amountCents.coerceIn(0L, 1_000_000_000L),
                        "status" to entry.statusEnum.name,
                        "dateMillis" to entry.dateMillis.coerceAtLeast(0L),
                        "playerId" to entry.playerId.take(128),
                        "playerName" to entry.playerName.trim().take(120),
                        "notes" to entry.notes.trim().take(1000),
                        "memberUids" to club.memberUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = if (isNew) "CREATE_FINANCE" else "UPDATE_FINANCE",
                    targetType = "FINANCE",
                    summary = "${if (isNew) "Registrato" else "Aggiornato"} movimento: $title (${entry.typeEnum.labelIt})",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFinanceEntry(club: Club, entry: FinanceEntry, actor: ClubMember): Result<Unit> {
        val path = "clubs/${club.id}/finances/${entry.id}"
        return try {
            requireUid()
            val clubRef = db.collection("clubs").document(club.id)
            val batch = db.batch()
            batch.delete(clubRef.collection("finances").document(entry.id))
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = "DELETE_FINANCE",
                    targetType = "FINANCE",
                    summary = "Eliminato movimento tesoreria: ${entry.title}",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- KIT & EQUIPMENT INVENTORY ---

    suspend fun saveKitItem(club: Club, item: KitItem, actor: ClubMember): Result<Unit> {
        val isNew = item.id.isBlank()
        val itemId = if (isNew) newId("kit") else item.id
        val path = "clubs/${club.id}/inventory/$itemId"
        return try {
            requireUid()
            val name = item.name.trim().take(120)
            require(name.isNotEmpty()) { "Il nome dell'articolo è obbligatorio." }
            val clubRef = db.collection("clubs").document(club.id)
            val docRef = clubRef.collection("inventory").document(itemId)
            val batch = db.batch()
            if (isNew) {
                batch.set(
                    docRef,
                    mapOf(
                        "clubId" to club.id,
                        "name" to name,
                        "category" to item.categoryEnum.name,
                        "quantity" to item.quantity.coerceIn(0, 10000),
                        "sizesSummary" to item.sizesSummary.trim().take(120),
                        "conditionNote" to item.conditionNote.trim().take(300),
                        "memberUids" to club.memberUids,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    docRef,
                    mapOf(
                        "name" to name,
                        "category" to item.categoryEnum.name,
                        "quantity" to item.quantity.coerceIn(0, 10000),
                        "sizesSummary" to item.sizesSummary.trim().take(120),
                        "conditionNote" to item.conditionNote.trim().take(300),
                        "memberUids" to club.memberUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = if (isNew) "ADD_KIT_ITEM" else "UPDATE_KIT_ITEM",
                    targetType = "INVENTORY",
                    summary = "${if (isNew) "Aggiunto" else "Aggiornato"} articolo magazzino: $name (x${item.quantity})",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteKitItem(club: Club, item: KitItem, actor: ClubMember): Result<Unit> {
        val path = "clubs/${club.id}/inventory/${item.id}"
        return try {
            requireUid()
            val clubRef = db.collection("clubs").document(club.id)
            val batch = db.batch()
            batch.delete(clubRef.collection("inventory").document(item.id))
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditMap(
                    clubId = club.id,
                    actor = actor,
                    action = "DELETE_KIT_ITEM",
                    targetType = "INVENTORY",
                    summary = "Rimosso articolo magazzino: ${item.name}",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
