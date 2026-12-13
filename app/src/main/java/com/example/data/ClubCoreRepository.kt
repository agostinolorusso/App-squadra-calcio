package com.example.data

import com.example.data.model.AuditLog
import com.example.data.model.Club
import com.example.data.model.ClubMember
import com.example.data.model.ClubRole
import com.example.data.model.Invite
import com.example.data.model.UserMembership
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.UUID

class ClubCoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val random = SecureRandom()
    private val codeAlphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Utente non autenticato.")

    private fun generateInviteCode(): String =
        (1..8).map { codeAlphabet[random.nextInt(codeAlphabet.length)] }.joinToString("")

    fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    suspend fun syncUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUid()
            check(uid == user.uid)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val name = (user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Utente").take(80)
            val email = (user.email ?: "").take(120)
            if (!existing.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", name)
                    put("email", email)
                    user.photoUrl?.toString()?.takeIf { it.length <= 80000 }?.let { put("photoUrl", it) }
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("displayName", name)
                    put("email", email)
                    user.photoUrl?.toString()?.takeIf { it.length <= 80000 }?.let { put("photoUrl", it) }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMemberships(uid: String): Flow<List<UserMembership>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/memberships"
        emitAll(
            db.collection("users").document(uid).collection("memberships")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserMembership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.clubName.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeClub(clubId: String, uid: String): Flow<Club?> = flow {
        require(clubId.isNotBlank() && uid.isNotBlank())
        val path = "clubs/$clubId"
        emitAll(
            db.collection("clubs").document(clubId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(Club::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeMembers(clubId: String, uid: String): Flow<List<ClubMember>> = flow {
        require(clubId.isNotBlank() && uid.isNotBlank())
        val path = "clubs/$clubId/members"
        emitAll(
            db.collection("clubs").document(clubId).collection("members")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClubMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<ClubMember> { it.roleEnum.ordinal }.thenBy { it.displayName.lowercase() })
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeInvites(clubId: String, uid: String): Flow<List<Invite>> = flow {
        require(clubId.isNotBlank() && uid.isNotBlank())
        val path = "invites"
        emitAll(
            db.collection("invites")
                .whereEqualTo("clubId", clubId)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Invite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAuditLogs(clubId: String, uid: String): Flow<List<AuditLog>> = flow {
        require(clubId.isNotBlank() && uid.isNotBlank())
        val path = "clubs/$clubId/audit_logs"
        emitAll(
            db.collection("clubs").document(clubId).collection("audit_logs")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun createClub(
        name: String,
        city: String,
        stadium: String,
        seasonName: String,
        accentColorId: String,
        logoUrl: String?,
        userName: String,
        userEmail: String,
        userPhotoUrl: String?
    ): Result<String> {
        val clubId = newId("club")
        val path = "clubs/$clubId"
        return try {
            val uid = requireUid()
            val cleanName = name.trim().take(100)
            require(cleanName.length >= 2) { "Il nome della società deve avere almeno 2 caratteri." }

            val batch = db.batch()
            val clubRef = db.collection("clubs").document(clubId)
            val clubPayload = buildMap<String, Any> {
                put("ownerId", uid)
                put("name", cleanName)
                put("city", city.trim().take(80))
                put("stadium", stadium.trim().take(100))
                put("seasonName", seasonName.trim().ifBlank { "2026/2027" }.take(40))
                put("accentColorId", accentColorId.ifBlank { "emerald" }.take(30))
                logoUrl?.takeIf { it.isNotBlank() && it.length <= 80000 }?.let { put("logoUrl", it) }
                put("memberUids", listOf(uid))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(clubRef, clubPayload)

            val memberRef = clubRef.collection("members").document(uid)
            val safeDisplayName = userName.ifBlank { userEmail.substringBefore("@").ifBlank { "Proprietario" } }.take(80)
            val memberPayload = buildMap<String, Any> {
                put("userId", uid)
                put("clubId", clubId)
                put("displayName", safeDisplayName)
                put("email", userEmail.take(120))
                userPhotoUrl?.takeIf { it.isNotBlank() && it.length <= 80000 }?.let { put("photoUrl", it) }
                put("role", ClubRole.OWNER.name)
                put("permissions", ClubRole.OWNER.defaultPermissions())
                put("memberUids", listOf(uid))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(memberRef, memberPayload)

            val membershipRef = db.collection("users").document(uid).collection("memberships").document(clubId)
            val membershipPayload = buildMap<String, Any> {
                put("clubId", clubId)
                put("clubName", cleanName)
                logoUrl?.takeIf { it.isNotBlank() && it.length <= 80000 }?.let { put("clubLogoUrl", it) }
                put("role", ClubRole.OWNER.name)
                put("joinedAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(membershipRef, membershipPayload)

            val auditRef = clubRef.collection("audit_logs").document(newId("log"))
            batch.set(
                auditRef,
                mapOf(
                    "clubId" to clubId,
                    "actorUid" to uid,
                    "actorName" to safeDisplayName,
                    "actorRole" to ClubRole.OWNER.name,
                    "action" to "CREATE_CLUB",
                    "targetType" to "CLUB",
                    "summary" to "Creata società $cleanName",
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(clubId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateClub(
        club: Club,
        name: String,
        city: String,
        stadium: String,
        seasonName: String,
        accentColorId: String,
        logoUrl: String?,
        actor: ClubMember
    ): Result<Unit> {
        val path = "clubs/${club.id}"
        return try {
            val uid = requireUid()
            val cleanName = name.trim().take(100)
            require(cleanName.length >= 2) { "Il nome della società deve avere almeno 2 caratteri." }

            val updates = buildMap<String, Any> {
                put("name", cleanName)
                put("city", city.trim().take(80))
                put("stadium", stadium.trim().take(100))
                put("seasonName", seasonName.trim().ifBlank { "2026/2027" }.take(40))
                put("accentColorId", accentColorId.ifBlank { "emerald" }.take(30))
                if (!logoUrl.isNullOrBlank() && logoUrl.length <= 80000) {
                    put("logoUrl", logoUrl)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val batch = db.batch()
            val clubRef = db.collection("clubs").document(club.id)
            batch.update(clubRef, updates)

            val membershipRef = db.collection("users").document(uid).collection("memberships").document(club.id)
            val memUpdates = buildMap<String, Any> {
                put("clubName", cleanName)
                if (!logoUrl.isNullOrBlank() && logoUrl.length <= 80000) {
                    put("clubLogoUrl", logoUrl)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.update(membershipRef, memUpdates)

            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditPayload(
                    clubId = club.id,
                    actor = actor,
                    action = "UPDATE_CLUB",
                    targetType = "CLUB",
                    summary = "Aggiornati dati società ($cleanName)",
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

    suspend fun lookupInvite(rawCode: String): Result<Invite> {
        val code = rawCode.trim().uppercase()
        val path = "invites/$code"
        return try {
            requireUid()
            require(code.matches(Regex("^[A-Z0-9_\\-]{4,32}$"))) { "Codice invito non valido." }
            val snap = db.collection("invites").document(code).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Invito non trovato o non autorizzato."))
            }
            val invite = snap.toObject(Invite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Impossibile leggere l'invito."))
            if (invite.status != "PENDING") {
                return Result.failure(IllegalStateException("Questo invito è già stato utilizzato o revocato."))
            }
            Result.success(invite)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun acceptInvite(
        invite: Invite,
        userName: String,
        userEmail: String,
        userPhotoUrl: String?
    ): Result<String> {
        val code = invite.id
        val path = "invites/$code"
        return try {
            val uid = requireUid()
            val safeName = userName.ifBlank { userEmail.substringBefore("@").ifBlank { "Collaboratore" } }.take(80)
            val newMemberUids = (invite.memberUids + uid).distinct().take(50)

            val batch = db.batch()
            val inviteRef = db.collection("invites").document(code)
            batch.update(
                inviteRef,
                mapOf(
                    "status" to "ACCEPTED",
                    "acceptedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val clubRef = db.collection("clubs").document(invite.clubId)
            val memberRef = clubRef.collection("members").document(uid)
            val memberPayload = buildMap<String, Any> {
                put("userId", uid)
                put("clubId", invite.clubId)
                put("displayName", safeName)
                put("email", userEmail.take(120))
                userPhotoUrl?.takeIf { it.isNotBlank() && it.length <= 80000 }?.let { put("photoUrl", it) }
                put("role", invite.role)
                put("permissions", invite.permissions)
                put("inviteCode", code)
                put("memberUids", newMemberUids)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(memberRef, memberPayload)

            batch.update(
                clubRef,
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val membershipRef = db.collection("users").document(uid).collection("memberships").document(invite.clubId)
            val membershipPayload = buildMap<String, Any> {
                put("clubId", invite.clubId)
                put("clubName", invite.clubName.take(100))
                invite.clubLogoUrl?.takeIf { it.isNotBlank() && it.length <= 80000 }?.let { put("clubLogoUrl", it) }
                put("role", invite.role)
                put("joinedAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(membershipRef, membershipPayload)

            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                mapOf(
                    "clubId" to invite.clubId,
                    "actorUid" to uid,
                    "actorName" to safeName,
                    "actorRole" to invite.role,
                    "action" to "ACCEPT_INVITE",
                    "targetType" to "MEMBER",
                    "summary" to "$safeName si è unito come ${ClubRole.fromRaw(invite.role).labelIt}",
                    "memberUids" to newMemberUids,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(invite.clubId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createInvite(
        club: Club,
        invitedEmail: String,
        role: ClubRole,
        permissions: Map<String, Boolean>,
        actor: ClubMember
    ): Result<String> {
        val code = generateInviteCode()
        val path = "invites/$code"
        return try {
            val uid = requireUid()
            require(role != ClubRole.OWNER) { "Non è possibile creare inviti con ruolo Proprietario." }
            val cleanEmail = invitedEmail.trim().lowercase().take(120)
            val batch = db.batch()
            val inviteRef = db.collection("invites").document(code)
            val payload = buildMap<String, Any> {
                put("clubId", club.id)
                put("clubName", club.name)
                club.logoUrl?.takeIf { it.isNotBlank() && it.length <= 80000 }?.let { put("clubLogoUrl", it) }
                put("invitedEmail", cleanEmail)
                put("role", role.name)
                put("permissions", permissions)
                put("invitedByUid", uid)
                put("invitedByName", actor.displayName.take(80))
                put("status", "PENDING")
                put("memberUids", club.memberUids)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(inviteRef, payload)
            batch.set(
                db.collection("clubs").document(club.id).collection("audit_logs").document(newId("log")),
                auditPayload(
                    clubId = club.id,
                    actor = actor,
                    action = "CREATE_INVITE",
                    targetType = "INVITE",
                    summary = if (cleanEmail.isNotBlank())
                        "Creato invito email ($cleanEmail) come ${role.labelIt}"
                    else
                        "Creato link d'invito ($code) come ${role.labelIt}",
                    memberUids = club.memberUids
                )
            )
            batch.commit().await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeInvite(club: Club, invite: Invite, actor: ClubMember): Result<Unit> {
        val path = "invites/${invite.id}"
        return try {
            requireUid()
            val batch = db.batch()
            batch.update(
                db.collection("invites").document(invite.id),
                mapOf("status" to "REVOKED", "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.collection("clubs").document(club.id).collection("audit_logs").document(newId("log")),
                auditPayload(
                    clubId = club.id,
                    actor = actor,
                    action = "REVOKE_INVITE",
                    targetType = "INVITE",
                    summary = "Revocato invito ${invite.id}",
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

    suspend fun updateMemberPermissions(
        club: Club,
        targetMember: ClubMember,
        newRole: ClubRole,
        newPermissions: Map<String, Boolean>,
        actor: ClubMember
    ): Result<Unit> {
        val path = "clubs/${club.id}/members/${targetMember.userId}"
        return try {
            requireUid()
            val finalRole = if (targetMember.roleEnum == ClubRole.OWNER) ClubRole.OWNER else newRole
            val batch = db.batch()
            val memberRef = db.collection("clubs").document(club.id).collection("members").document(targetMember.userId)
            batch.update(
                memberRef,
                mapOf(
                    "role" to finalRole.name,
                    "permissions" to newPermissions,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("clubs").document(club.id).collection("audit_logs").document(newId("log")),
                auditPayload(
                    clubId = club.id,
                    actor = actor,
                    action = "UPDATE_MEMBER_PERMISSIONS",
                    targetType = "MEMBER",
                    summary = "Modificati ruolo (${finalRole.labelIt}) e permessi di ${targetMember.displayName}",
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

    suspend fun removeMember(
        club: Club,
        targetMember: ClubMember,
        actor: ClubMember
    ): Result<Unit> {
        val path = "clubs/${club.id}/members/${targetMember.userId}"
        return try {
            requireUid()
            require(targetMember.userId != club.ownerId) { "Il Proprietario non può essere rimosso." }
            val updatedUids = club.memberUids.filter { it != targetMember.userId }
            val clubRef = db.collection("clubs").document(club.id)

            val batch = db.batch()
            batch.delete(clubRef.collection("members").document(targetMember.userId))
            batch.update(
                clubRef,
                mapOf(
                    "memberUids" to updatedUids,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                clubRef.collection("audit_logs").document(newId("log")),
                auditPayload(
                    clubId = club.id,
                    actor = actor,
                    action = "REMOVE_MEMBER",
                    targetType = "MEMBER",
                    summary = "Rimosso collaboratore ${targetMember.displayName}",
                    memberUids = updatedUids
                )
            )
            batch.commit().await()
            syncMemberUidsAcrossClub(club.id, updatedUids)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun removeStaleMembership(clubId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Utente non autenticato."))
        val path = "users/$uid/memberships/$clubId"
        return try {
            db.collection("users").document(uid).collection("memberships").document(clubId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncMemberUidsAcrossClub(clubId: String, targetMemberUids: List<String>) {
        val uid = auth.currentUser?.uid ?: return
        if (targetMemberUids.isEmpty() || uid !in targetMemberUids) return
        try {
            val clubRef = db.collection("clubs").document(clubId)
            val subcollections = listOf(
                "members", "players", "events", "communications",
                "sponsors", "social_posts", "tactics", "finances", "inventory"
            )
            val pendingUpdates = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

            for (col in subcollections) {
                val snaps = clubRef.collection(col)
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                for (doc in snaps.documents) {
                    val current = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    if (current.toSet() != targetMemberUids.toSet()) {
                        pendingUpdates += doc.reference to mapOf(
                            "memberUids" to targetMemberUids,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    }
                }
            }

            val inviteSnaps = db.collection("invites")
                .whereEqualTo("clubId", clubId)
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            for (doc in inviteSnaps.documents) {
                val current = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                if (current.toSet() != targetMemberUids.toSet()) {
                    pendingUpdates += doc.reference to mapOf(
                        "memberUids" to targetMemberUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
            }

            val auditSnaps = clubRef.collection("audit_logs")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            for (doc in auditSnaps.documents) {
                val current = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                if (current.toSet() != targetMemberUids.toSet()) {
                    pendingUpdates += doc.reference to mapOf("memberUids" to targetMemberUids)
                }
            }

            pendingUpdates.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) -> batch.update(ref, payload) }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "clubs/$clubId/syncMemberUids")
        }
    }

    fun auditPayload(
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

    private fun logStreamErrorIfActive(error: Throwable, op: OperationType, path: String, expectedUid: String) {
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
