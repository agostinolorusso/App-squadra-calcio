package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object PermissionKeys {
    const val MANAGE_SQUAD = "manage_squad"
    const val MANAGE_CALENDAR = "manage_calendar"
    const val MANAGE_CALLUPS = "manage_callups"
    const val MANAGE_COMMUNICATIONS = "manage_communications"
    const val MANAGE_SPONSORS = "manage_sponsors"
    const val MANAGE_SOCIAL = "manage_social"
    const val MANAGE_FINANCES = "manage_finances"
    const val VIEW_STATS = "view_stats"
    const val VIEW_AUDIT = "view_audit"
    const val MANAGE_MEMBERS = "manage_members"

    val allKeys = listOf(
        MANAGE_SQUAD,
        MANAGE_CALENDAR,
        MANAGE_CALLUPS,
        MANAGE_COMMUNICATIONS,
        MANAGE_SPONSORS,
        MANAGE_SOCIAL,
        MANAGE_FINANCES,
        VIEW_STATS,
        VIEW_AUDIT,
        MANAGE_MEMBERS
    )

    fun labelFor(key: String): String = when (key) {
        MANAGE_SQUAD -> "Gestione Rosa, Infermeria e Magazzino"
        MANAGE_CALENDAR -> "Gestione Calendario, Partite e Tattica"
        MANAGE_CALLUPS -> "Gestione Convocazioni"
        MANAGE_COMMUNICATIONS -> "Pubblicazione Comunicazioni"
        MANAGE_SPONSORS -> "Gestione Sponsor"
        MANAGE_SOCIAL -> "Gestione Social Media"
        MANAGE_FINANCES -> "Gestione Tesoreria e Quote"
        VIEW_STATS -> "Accesso Statistiche"
        VIEW_AUDIT -> "Registro Modifiche"
        MANAGE_MEMBERS -> "Gestione Collaboratori e Inviti"
        else -> key
    }
}

enum class ClubRole(val labelIt: String, val shortDesc: String) {
    OWNER("Proprietario", "Controllo totale della società"),
    ADMIN("Amministratore", "Gestione completa della società"),
    COACH("Allenatore", "Rosa, tattica, convocazioni e allenamenti"),
    DIRECTOR("Dirigente", "Gestione organizzativa, tesoreria e sponsor"),
    SOCIAL_MANAGER("Social Media Manager", "Comunicazioni e contenuti social"),
    COLLABORATOR("Collaboratore", "Accesso alle funzioni autorizzate");

    fun defaultPermissions(): Map<String, Boolean> = when (this) {
        OWNER -> PermissionKeys.allKeys.associateWith { true }
        ADMIN -> PermissionKeys.allKeys.associateWith { true }
        COACH -> mapOf(
            PermissionKeys.MANAGE_SQUAD to true,
            PermissionKeys.MANAGE_CALENDAR to true,
            PermissionKeys.MANAGE_CALLUPS to true,
            PermissionKeys.MANAGE_COMMUNICATIONS to false,
            PermissionKeys.MANAGE_SPONSORS to false,
            PermissionKeys.MANAGE_SOCIAL to false,
            PermissionKeys.MANAGE_FINANCES to false,
            PermissionKeys.VIEW_STATS to true,
            PermissionKeys.VIEW_AUDIT to false,
            PermissionKeys.MANAGE_MEMBERS to false
        )
        DIRECTOR -> mapOf(
            PermissionKeys.MANAGE_SQUAD to false,
            PermissionKeys.MANAGE_CALENDAR to true,
            PermissionKeys.MANAGE_CALLUPS to false,
            PermissionKeys.MANAGE_COMMUNICATIONS to true,
            PermissionKeys.MANAGE_SPONSORS to true,
            PermissionKeys.MANAGE_SOCIAL to false,
            PermissionKeys.MANAGE_FINANCES to true,
            PermissionKeys.VIEW_STATS to true,
            PermissionKeys.VIEW_AUDIT to true,
            PermissionKeys.MANAGE_MEMBERS to false
        )
        SOCIAL_MANAGER -> mapOf(
            PermissionKeys.MANAGE_SQUAD to false,
            PermissionKeys.MANAGE_CALENDAR to false,
            PermissionKeys.MANAGE_CALLUPS to false,
            PermissionKeys.MANAGE_COMMUNICATIONS to true,
            PermissionKeys.MANAGE_SPONSORS to true,
            PermissionKeys.MANAGE_SOCIAL to true,
            PermissionKeys.MANAGE_FINANCES to false,
            PermissionKeys.VIEW_STATS to true,
            PermissionKeys.VIEW_AUDIT to false,
            PermissionKeys.MANAGE_MEMBERS to false
        )
        COLLABORATOR -> mapOf(
            PermissionKeys.MANAGE_SQUAD to false,
            PermissionKeys.MANAGE_CALENDAR to false,
            PermissionKeys.MANAGE_CALLUPS to true,
            PermissionKeys.MANAGE_COMMUNICATIONS to false,
            PermissionKeys.MANAGE_SPONSORS to false,
            PermissionKeys.MANAGE_SOCIAL to false,
            PermissionKeys.MANAGE_FINANCES to false,
            PermissionKeys.VIEW_STATS to true,
            PermissionKeys.VIEW_AUDIT to false,
            PermissionKeys.MANAGE_MEMBERS to false
        )
    }

    companion object {
        fun fromRaw(raw: String?): ClubRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COLLABORATOR

        val invitableRoles = listOf(ADMIN, COACH, DIRECTOR, SOCIAL_MANAGER, COLLABORATOR)
    }
}

enum class PlayerPosition(val labelIt: String, val shortCode: String) {
    GK("Portiere", "POR"),
    DEF("Difensore", "DIF"),
    MID("Centrocampista", "CEN"),
    FWD("Attaccante", "ATT");

    companion object {
        fun fromRaw(raw: String?): PlayerPosition =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MID
    }
}

enum class FitnessStatus(val labelIt: String) {
    FIT("Idoneo"),
    DOUBTFUL("In dubbio"),
    INJURED("Infortunato"),
    SUSPENDED("Squalificato");

    companion object {
        fun fromRaw(raw: String?): FitnessStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FIT
    }
}

enum class EventType(val labelIt: String) {
    MATCH("Partita"),
    TRAINING("Allenamento"),
    TOURNAMENT("Torneo"),
    CLUB_EVENT("Evento Societario");

    companion object {
        fun fromRaw(raw: String?): EventType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MATCH
    }
}

enum class CallUpStatus(val labelIt: String) {
    PENDING("In attesa"),
    CONFIRMED("Confermato"),
    UNAVAILABLE("Indisponibile");

    companion object {
        fun fromRaw(raw: String?): CallUpStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class CommCategory(val labelIt: String) {
    OFFICIAL("Ufficiale"),
    ALERT("Avviso"),
    TRAINING("Allenamenti"),
    MATCH("Partite"),
    CLUB("Società");

    companion object {
        fun fromRaw(raw: String?): CommCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OFFICIAL
    }
}

enum class SponsorTier(val labelIt: String, val sortOrder: Int) {
    MAIN("Main Sponsor", 0),
    TECHNICAL("Sponsor Tecnico", 1),
    GOLD("Gold Partner", 2),
    SUPPORTER("Supporter", 3);

    companion object {
        fun fromRaw(raw: String?): SponsorTier =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SUPPORTER
    }
}

enum class SocialPlatform(val labelIt: String) {
    INSTAGRAM("Instagram"),
    TIKTOK("TikTok"),
    FACEBOOK("Facebook"),
    X("X"),
    YOUTUBE("YouTube");

    companion object {
        fun fromRaw(raw: String?): SocialPlatform =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: INSTAGRAM
    }
}

enum class SocialStatus(val labelIt: String) {
    IDEA("Idea"),
    TO_CREATE("Da realizzare"),
    IN_REVIEW("In revisione"),
    APPROVED("Approvato"),
    PUBLISHED("Pubblicato");

    companion object {
        fun fromRaw(raw: String?): SocialStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IDEA
    }
}

enum class FinanceType(val labelIt: String) {
    INCOME("Entrata"),
    EXPENSE("Uscita"),
    PLAYER_FEE("Quota Giocatore");

    companion object {
        fun fromRaw(raw: String?): FinanceType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EXPENSE
    }
}

enum class FinanceStatus(val labelIt: String) {
    PAID("Saldato"),
    PENDING("In sospeso");

    companion object {
        fun fromRaw(raw: String?): FinanceStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PAID
    }
}

enum class KitCategory(val labelIt: String) {
    JERSEY("Divise Gara"),
    TRAINING_GEAR("Kit Allenamento"),
    BALLS("Palloni"),
    MEDICAL("Borsa Medica"),
    EQUIPMENT("Attrezzatura Campo");

    companion object {
        fun fromRaw(raw: String?): KitCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EQUIPMENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val activeClubId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserMembership(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val clubName: String = "",
    val clubLogoUrl: String? = null,
    val role: String = ClubRole.COLLABORATOR.name,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Club(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val city: String = "",
    val stadium: String = "",
    val seasonName: String = "2026/2027",
    val accentColorId: String = "emerald",
    val logoUrl: String? = null,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClubMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clubId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val role: String = ClubRole.COLLABORATOR.name,
    val permissions: Map<String, Boolean> = emptyMap(),
    val inviteCode: String? = null,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: ClubRole get() = ClubRole.fromRaw(role)
    fun hasPermission(key: String): Boolean =
        roleEnum == ClubRole.OWNER || (permissions[key] == true)
}

@Keep
@IgnoreExtraProperties
data class Invite(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val clubName: String = "",
    val clubLogoUrl: String? = null,
    val invitedEmail: String = "",
    val role: String = ClubRole.COLLABORATOR.name,
    val permissions: Map<String, Boolean> = emptyMap(),
    val invitedByUid: String = "",
    val invitedByName: String = "",
    val status: String = "PENDING",
    val acceptedByUid: String? = null,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Player(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val photoUrl: String? = null,
    val jerseyNumber: Int = 1,
    val position: String = PlayerPosition.MID.name,
    val birthDate: String = "",
    val appearances: Int = 0,
    val goals: Int = 0,
    val assists: Int = 0,
    val yellowCards: Int = 0,
    val redCards: Int = 0,
    val notes: String = "",
    val fitnessStatus: String = FitnessStatus.FIT.name,
    val injuryNote: String = "",
    val expectedReturn: String = "",
    val preferredFoot: String = "Destro",
    val rating: Int = 75,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val fullName: String get() = "$firstName $lastName".trim()
    val positionEnum: PlayerPosition get() = PlayerPosition.fromRaw(position)
    val fitnessEnum: FitnessStatus get() = FitnessStatus.fromRaw(fitnessStatus)
}

@Keep
@IgnoreExtraProperties
data class MatchScorer(
    val playerId: String = "",
    val playerName: String = "",
    val goals: Int = 1,
    val assists: Int = 0
)

@Keep
@IgnoreExtraProperties
data class MatchLiveEvent(
    val minute: Int = 1,
    val type: String = "GOAL",
    val playerId: String = "",
    val playerName: String = "",
    val note: String = ""
)

@Keep
@IgnoreExtraProperties
data class ClubEvent(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val type: String = EventType.MATCH.name,
    val title: String = "",
    val opponent: String = "",
    val dateTimeMillis: Long = 0L,
    val venue: String = "",
    val homeMatch: Boolean = true,
    val completed: Boolean = false,
    val homeGoals: Int = 0,
    val awayGoals: Int = 0,
    val scorers: List<MatchScorer> = emptyList(),
    val calledUpIds: List<String> = emptyList(),
    val callUpResponses: Map<String, String> = emptyMap(),
    val callUpNotes: Map<String, String> = emptyMap(),
    val statsSynced: Boolean = false,
    val notes: String = "",
    val liveEvents: List<MatchLiveEvent> = emptyList(),
    val matchRatings: Map<String, Int> = emptyMap(),
    val manOfTheMatchId: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: EventType get() = EventType.fromRaw(type)
    val isMatchLike: Boolean get() = typeEnum == EventType.MATCH || typeEnum == EventType.TOURNAMENT

    fun teamGoals(): Int = if (homeMatch) homeGoals else awayGoals
    fun concededGoals(): Int = if (homeMatch) awayGoals else homeGoals
    fun outcomeChar(): String = when {
        !completed || !isMatchLike -> "-"
        teamGoals() > concededGoals() -> "V"
        teamGoals() == concededGoals() -> "N"
        else -> "P"
    }
}

@Keep
@IgnoreExtraProperties
data class TacticSlot(
    val slotIndex: Int = 0,
    val roleLabel: String = "",
    val xRatio: Double = 0.5,
    val yRatio: Double = 0.5,
    val playerId: String = "",
    val playerName: String = "",
    val jerseyNumber: Int = 0
)

@Keep
@IgnoreExtraProperties
data class TacticBoard(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val title: String = "",
    val formation: String = "4-3-3",
    val slots: List<TacticSlot> = emptyList(),
    val strokesJson: String = "",
    val notes: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinanceEntry(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val title: String = "",
    val type: String = FinanceType.EXPENSE.name,
    val category: String = "",
    val amountCents: Long = 0L,
    val status: String = FinanceStatus.PAID.name,
    val dateMillis: Long = 0L,
    val playerId: String = "",
    val playerName: String = "",
    val notes: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: FinanceType get() = FinanceType.fromRaw(type)
    val statusEnum: FinanceStatus get() = FinanceStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class KitItem(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val name: String = "",
    val category: String = KitCategory.EQUIPMENT.name,
    val quantity: Int = 1,
    val sizesSummary: String = "",
    val conditionNote: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: KitCategory get() = KitCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class Communication(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = CommCategory.OFFICIAL.name,
    val pinned: Boolean = false,
    val targetRoles: List<String> = emptyList(),
    val authorUid: String = "",
    val authorName: String = "",
    val readByUids: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: CommCategory get() = CommCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class Sponsor(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val name: String = "",
    val tier: String = SponsorTier.SUPPORTER.name,
    val logoUrl: String? = null,
    val description: String = "",
    val contactName: String = "",
    val contactEmail: String = "",
    val contactPhone: String = "",
    val websiteUrl: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val tierEnum: SponsorTier get() = SponsorTier.fromRaw(tier)
}

@Keep
@IgnoreExtraProperties
data class SocialPost(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val title: String = "",
    val caption: String = "",
    val platform: String = SocialPlatform.INSTAGRAM.name,
    val status: String = SocialStatus.IDEA.name,
    val scheduledAtMillis: Long = 0L,
    val mediaUrl: String? = null,
    val assignedToUid: String = "",
    val assignedToName: String = "",
    val notes: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val platformEnum: SocialPlatform get() = SocialPlatform.fromRaw(platform)
    val statusEnum: SocialStatus get() = SocialStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val clubId: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetType: String = "",
    val summary: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SeasonStats(
    val played: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0,
    val points: Int = 0,
    val recentForm: List<String> = emptyList(),
    val matchTrend: List<Pair<String, Int>> = emptyList()
) {
    val goalDifference: Int get() = goalsFor - goalsAgainst
    val winRatePercent: Int get() = if (played == 0) 0 else ((wins * 100f) / played).toInt()
}
