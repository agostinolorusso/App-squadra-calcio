package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.audio.ClubSound
import com.example.audio.ClubSoundEngine
import com.example.data.ClubCoreRepository
import com.example.data.ClubOperationsRepository
import com.example.data.GuestWorkspaceStore
import com.example.data.ThemePreferences
import com.example.data.authStateFlow
import com.example.data.model.ClubEvent
import com.example.data.model.ClubMember
import com.example.data.model.ClubRole
import com.example.data.model.Communication
import com.example.data.model.FinanceEntry
import com.example.data.model.Invite
import com.example.data.model.KitItem
import com.example.data.model.PermissionKeys
import com.example.data.model.Player
import com.example.data.model.SocialPost
import com.example.data.model.SocialStatus
import com.example.data.model.Sponsor
import com.example.data.model.TacticBoard
import com.example.data.model.UserMembership
import com.example.data.performSignOut
import com.example.ui.components.ClubImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalClubSound
import com.example.ui.components.LocalHapticsEnabled
import com.example.ui.components.StatusPill
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CallUpsScreen
import com.example.ui.screens.CommunicationsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FinanceKitScreen
import com.example.ui.screens.OnboardingWorkspaceScreen
import com.example.ui.screens.SettingsClubScreen
import com.example.ui.screens.SocialMediaScreen
import com.example.ui.screens.SponsorsScreen
import com.example.ui.screens.SquadScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.TacticsScreen
import com.example.ui.screens.TeamCollaboratorsScreen
import com.example.ui.screens.extractInviteCode
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.FootballClubManagerTheme
import com.example.ui.viewmodel.ClubBundle
import com.example.ui.viewmodel.ClubWorkspaceViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_SQUAD = "squad"
const val ROUTE_CALENDAR = "calendar"
const val ROUTE_CALLUPS = "callups"
const val ROUTE_TACTICS = "tactics"
const val ROUTE_FINANCE_KIT = "finance_kit"
const val ROUTE_STATS = "stats"
const val ROUTE_COMMS = "comms"
const val ROUTE_SPONSORS = "sponsors"
const val ROUTE_SOCIAL = "social"
const val ROUTE_TEAM = "team"
const val ROUTE_SETTINGS = "settings"

class MainActivity : ComponentActivity() {
    private val deepLinkInviteCode = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkInviteCode.value = parseInviteFromIntent(intent)

        setContent {
            val context = LocalContext.current
            val themePrefs = remember(context) { ThemePreferences(context.applicationContext) }
            val darkTheme by themePrefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = true)
            val accentId by themePrefs.accentIdFlow.collectAsStateWithLifecycle(initialValue = "emerald")
            val guestMode by themePrefs.guestModeFlow.collectAsStateWithLifecycle(initialValue = false)
            val soundEnabled by themePrefs.soundEnabledFlow.collectAsStateWithLifecycle(initialValue = true)
            val hapticsEnabled by themePrefs.hapticsEnabledFlow.collectAsStateWithLifecycle(initialValue = true)
            val soundEngine = remember { ClubSoundEngine(soundEnabled) }
            LaunchedEffect(soundEnabled) {
                soundEngine.enabled = soundEnabled
            }
            val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
                initialValue = Firebase.auth.currentUser
            )

            LaunchedEffect(currentUser, guestMode) {
                if (currentUser != null && guestMode) {
                    themePrefs.setGuestMode(false)
                }
            }

            FootballClubManagerTheme(
                darkTheme = darkTheme,
                accentPreset = AccentPreset.fromId(accentId)
            ) {
                CompositionLocalProvider(
                    LocalClubSound provides soundEngine,
                    LocalHapticsEnabled provides hapticsEnabled
                ) {
                    AppContent(
                        currentUser = currentUser,
                        isGuestMode = guestMode,
                        pendingInviteCode = deepLinkInviteCode.value,
                        onConsumeInviteCode = { deepLinkInviteCode.value = null },
                        themePrefs = themePrefs,
                        darkThemeEnabled = darkTheme,
                        soundEnabled = soundEnabled,
                        hapticsEnabled = hapticsEnabled,
                        currentAccentId = accentId
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseInviteFromIntent(intent)?.let { deepLinkInviteCode.value = it }
    }

    private fun parseInviteFromIntent(intent: Intent?): String? {
        val uri = intent?.data ?: return null
        if (uri.scheme == "fcm" && uri.host == "invite") {
            val raw = uri.getQueryParameter("code") ?: uri.pathSegments.firstOrNull()
            return raw?.let { extractInviteCode(it) }?.takeIf { it.isNotBlank() }
        }
        return null
    }
}

@Composable
private fun AppContent(
    currentUser: FirebaseUser?,
    isGuestMode: Boolean,
    pendingInviteCode: String?,
    onConsumeInviteCode: () -> Unit,
    themePrefs: ThemePreferences,
    darkThemeEnabled: Boolean,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    currentAccentId: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    if (currentUser == null && !isGuestMode) {
        AuthScreen(
            pendingInviteCode = pendingInviteCode,
            onAuthSuccess = {},
            onGuestSignIn = {
                scope.launch { themePrefs.setGuestMode(true) }
            }
        )
        return
    }

    if (currentUser == null && isGuestMode) {
        GuestWorkspaceRoot(
            pendingInviteCode = pendingInviteCode,
            onConsumeInviteCode = onConsumeInviteCode,
            themePrefs = themePrefs,
            darkThemeEnabled = darkThemeEnabled,
            soundEnabled = soundEnabled,
            hapticsEnabled = hapticsEnabled,
            currentAccentId = currentAccentId
        )
        return
    }

    val user = currentUser ?: return

    key(user.uid) {
        val db = remember(context) {
            val dbId = context.applicationContext.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        }
        val coreRepo = remember(db) { ClubCoreRepository(db) }
        val opsRepo = remember(db) { ClubOperationsRepository(db) }

        val vm: ClubWorkspaceViewModel = viewModel(
            key = user.uid,
            factory = viewModelFactory {
                initializer {
                    ClubWorkspaceViewModel(
                        coreRepo = coreRepo,
                        opsRepo = opsRepo,
                        currentUserId = user.uid,
                        userDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Utente",
                        userEmail = user.email ?: "",
                        userPhotoUrl = user.photoUrl?.toString(),
                        firebaseUser = user
                    )
                }
            }
        )

        val membershipsState by vm.membershipsState.collectAsStateWithLifecycle()
        val workspaceState by vm.workspaceState.collectAsStateWithLifecycle()
        val isBusy by vm.isBusy.collectAsStateWithLifecycle()
        val invitePreview by vm.invitePreview.collectAsStateWithLifecycle()
        val selectedEventIdForCallUps by vm.selectedEventIdForCallUps.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(vm) {
            vm.feedback.collect { msg ->
                snackbarHostState.showSnackbar(msg)
            }
        }

        val handleSignOut = {
            performSignOut(credentialManager, scope)
        }

        when (val mState = membershipsState) {
            UiState.Loading -> LoadingWorkspaceScreen()
            is UiState.Error -> {
                Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyStateCard(
                            icon = Icons.Rounded.WarningAmber,
                            title = "Errore di connessione",
                            subtitle = mState.message,
                            actionLabel = "Esci",
                            onAction = handleSignOut
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (mState.data.isEmpty()) {
                    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                        Box(modifier = Modifier.padding(padding)) {
                            OnboardingWorkspaceScreen(
                                userDisplayName = vm.userDisplayName,
                                userEmail = vm.userEmail,
                                initialInviteCode = pendingInviteCode,
                                invitePreview = invitePreview,
                                isBusy = isBusy,
                                onLookupInvite = { code ->
                                    vm.lookupInvite(code)
                                    onConsumeInviteCode()
                                },
                                onAcceptInvite = { inv ->
                                    vm.acceptInvite(inv) { onConsumeInviteCode() }
                                },
                                onCreateClub = { name, city, stadium, season, accent, logo ->
                                    scope.launch { themePrefs.setAccentId(accent) }
                                    vm.createClub(name, city, stadium, season, accent, logo)
                                },
                                onSignOut = handleSignOut,
                                onAccentPreview = { id ->
                                    scope.launch { themePrefs.setAccentId(id) }
                                }
                            )
                        }
                    }
                } else {
                    when (val wState = workspaceState) {
                        UiState.Loading -> LoadingWorkspaceScreen()
                        is UiState.Error -> {
                            val staleClubId = vm.selectedClubId.collectAsStateWithLifecycle().value
                                ?: mState.data.firstOrNull()?.clubId
                            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(padding)
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    EmptyStateCard(
                                        icon = Icons.Rounded.WarningAmber,
                                        title = "Accesso alla società non disponibile",
                                        subtitle = wState.message,
                                        actionLabel = if (staleClubId != null) "Rimuovi collegamento" else "Esci",
                                        onAction = {
                                            if (staleClubId != null) vm.removeStaleMembership(staleClubId)
                                            else handleSignOut()
                                        }
                                    )
                                }
                            }
                        }
                        is UiState.Success -> {
                            val bundle = wState.data
                            val club = bundle?.club
                            val actor = bundle?.currentMember
                            if (bundle == null || club == null) {
                                LoadingWorkspaceScreen()
                            } else {
                                val actions = remember(vm, club, actor, bundle.players) {
                                    WorkspaceActions(
                                        selectEventForCallUps = { id -> vm.selectEventForCallUps(id) },
                                        savePlayer = { player, onDone ->
                                            if (actor != null) vm.savePlayer(club, player, actor, onDone)
                                        },
                                        deletePlayer = { player ->
                                            if (actor != null) vm.deletePlayer(club, player, actor)
                                        },
                                        saveEvent = { event, onSaved ->
                                            if (actor != null) vm.saveEvent(club, event, actor, onSaved)
                                        },
                                        deleteEvent = { event ->
                                            if (actor != null) vm.deleteEvent(club, event, actor)
                                        },
                                        syncMatchStats = { event ->
                                            if (actor != null) vm.syncMatchStatsToPlayers(club, event, bundle.players, actor)
                                        },
                                        updateCallUps = { event, ids, responses, notes ->
                                            if (actor != null) vm.updateCallUps(club, event, ids, responses, notes, actor)
                                        },
                                        saveCommunication = { comm, onDone ->
                                            if (actor != null) vm.saveCommunication(club, comm, actor, onDone)
                                        },
                                        markCommunicationRead = { comm ->
                                            vm.markCommunicationRead(club.id, comm)
                                        },
                                        markAllCommunicationsRead = { list ->
                                            vm.markAllCommunicationsRead(club.id, list)
                                        },
                                        deleteCommunication = { comm ->
                                            if (actor != null) vm.deleteCommunication(club, comm, actor)
                                        },
                                        saveSponsor = { sponsor, onDone ->
                                            if (actor != null) vm.saveSponsor(club, sponsor, actor, onDone)
                                        },
                                        deleteSponsor = { sponsor ->
                                            if (actor != null) vm.deleteSponsor(club, sponsor, actor)
                                        },
                                        saveSocialPost = { post, onDone ->
                                            if (actor != null) vm.saveSocialPost(club, post, actor, onDone)
                                        },
                                        updateSocialStatus = { post, status ->
                                            if (actor != null) vm.updateSocialStatus(club, post, status, actor)
                                        },
                                        deleteSocialPost = { post ->
                                            if (actor != null) vm.deleteSocialPost(club, post, actor)
                                        },
                                        saveTactic = { tactic, onDone ->
                                            if (actor != null) vm.saveTactic(club, tactic, actor, onDone)
                                        },
                                        deleteTactic = { tactic ->
                                            if (actor != null) vm.deleteTactic(club, tactic, actor)
                                        },
                                        saveFinanceEntry = { entry, onDone ->
                                            if (actor != null) vm.saveFinanceEntry(club, entry, actor, onDone)
                                        },
                                        deleteFinanceEntry = { entry ->
                                            if (actor != null) vm.deleteFinanceEntry(club, entry, actor)
                                        },
                                        saveKitItem = { item, onDone ->
                                            if (actor != null) vm.saveKitItem(club, item, actor, onDone)
                                        },
                                        deleteKitItem = { item ->
                                            if (actor != null) vm.deleteKitItem(club, item, actor)
                                        },
                                        createInvite = { email, role, perms, onCode ->
                                            if (actor != null) vm.createInvite(club, actor, email, role, perms, onCode)
                                        },
                                        revokeInvite = { inv ->
                                            if (actor != null) vm.revokeInvite(club, inv, actor)
                                        },
                                        updateMemberPermissions = { target, role, perms, onDone ->
                                            if (actor != null) vm.updateMemberPermissions(club, target, role, perms, actor, onDone)
                                        },
                                        removeMember = { target ->
                                            if (actor != null) vm.removeMember(club, target, actor)
                                        },
                                        updateClub = { name, city, stadium, season, accent, logo, onDone ->
                                            if (actor != null) {
                                                vm.updateClub(club, actor, name, city, stadium, season, accent, logo) {
                                                    scope.launch { themePrefs.setAccentId(accent) }
                                                    onDone()
                                                }
                                            }
                                        },
                                        selectClub = { id -> vm.selectClub(id) },
                                        lookupInvite = { code -> vm.lookupInvite(code) },
                                        acceptInvite = { inv, onDone -> vm.acceptInvite(inv, onDone) },
                                        clearInvitePreview = { vm.clearInvitePreview() },
                                        createNewClub = { name, city, stadium, season, accent, logo, onDone ->
                                            scope.launch { themePrefs.setAccentId(accent) }
                                            vm.createClub(name, city, stadium, season, accent, logo, onDone)
                                        }
                                    )
                                }

                                MainWorkspaceShell(
                                    bundle = bundle,
                                    memberships = mState.data,
                                    currentUserId = vm.currentUserId,
                                    userDisplayName = vm.userDisplayName,
                                    userEmail = vm.userEmail,
                                    userPhotoUrl = vm.userPhotoUrl,
                                    selectedEventIdForCallUps = selectedEventIdForCallUps,
                                    pendingInviteCode = pendingInviteCode,
                                    onConsumeInviteCode = onConsumeInviteCode,
                                    invitePreview = invitePreview,
                                    isBusy = isBusy,
                                    isGuestMode = false,
                                    darkThemeEnabled = darkThemeEnabled,
                                    soundEnabled = soundEnabled,
                                    hapticsEnabled = hapticsEnabled,
                                    currentAccentId = currentAccentId,
                                    snackbarHostState = snackbarHostState,
                                    actions = actions,
                                    onToggleDarkTheme = { enabled ->
                                        scope.launch { themePrefs.setDarkMode(enabled) }
                                    },
                                    onToggleSound = { enabled ->
                                        scope.launch { themePrefs.setSoundEnabled(enabled) }
                                    },
                                    onToggleHaptics = { enabled ->
                                        scope.launch { themePrefs.setHapticsEnabled(enabled) }
                                    },
                                    onSelectAccent = { id ->
                                        scope.launch { themePrefs.setAccentId(id) }
                                        val canUpdateClub = actor?.roleEnum == ClubRole.OWNER ||
                                            actor?.hasPermission(PermissionKeys.MANAGE_MEMBERS) == true
                                        if (actor != null && canUpdateClub) {
                                            vm.updateClub(
                                                club = club,
                                                actor = actor,
                                                name = club.name,
                                                city = club.city,
                                                stadium = club.stadium,
                                                seasonName = club.seasonName,
                                                accentColorId = id,
                                                logoUrl = club.logoUrl
                                            )
                                        }
                                    },
                                    onSignOut = handleSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuestWorkspaceRoot(
    pendingInviteCode: String?,
    onConsumeInviteCode: () -> Unit,
    themePrefs: ThemePreferences,
    darkThemeEnabled: Boolean,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    currentAccentId: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { GuestWorkspaceStore(context.applicationContext) }
    val bundle by store.bundle.collectAsStateWithLifecycle()
    val memberships by store.memberships.collectAsStateWithLifecycle()
    val selectedEventIdForCallUps by store.selectedEventIdForCallUps.collectAsStateWithLifecycle()
    val isBusy by store.isBusy.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(store) {
        store.feedback.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(pendingInviteCode) {
        if (!pendingInviteCode.isNullOrBlank()) {
            onConsumeInviteCode()
            snackbarHostState.showSnackbar("Per accettare un invito cloud accedi con Google dalle Impostazioni.")
        }
    }

    val actions = remember(store) {
        WorkspaceActions(
            selectEventForCallUps = { id -> store.selectEventForCallUps(id) },
            savePlayer = { player, onDone -> store.savePlayer(player, onDone) },
            deletePlayer = { player -> store.deletePlayer(player) },
            saveEvent = { event, onSaved -> store.saveEvent(event, onSaved) },
            deleteEvent = { event -> store.deleteEvent(event) },
            syncMatchStats = { event -> store.syncMatchStatsToPlayers(event) },
            updateCallUps = { event, ids, responses, notes -> store.updateCallUps(event, ids, responses, notes) },
            saveCommunication = { comm, onDone -> store.saveCommunication(comm, onDone) },
            markCommunicationRead = { comm -> store.markCommunicationRead(comm) },
            markAllCommunicationsRead = { _ -> store.markAllCommunicationsRead() },
            deleteCommunication = { comm -> store.deleteCommunication(comm) },
            saveSponsor = { sponsor, onDone -> store.saveSponsor(sponsor, onDone) },
            deleteSponsor = { sponsor -> store.deleteSponsor(sponsor) },
            saveSocialPost = { post, onDone -> store.saveSocialPost(post, onDone) },
            updateSocialStatus = { post, status -> store.updateSocialStatus(post, status) },
            deleteSocialPost = { post -> store.deleteSocialPost(post) },
            saveTactic = { tactic, onDone -> store.saveTactic(tactic, onDone) },
            deleteTactic = { tactic -> store.deleteTactic(tactic) },
            saveFinanceEntry = { entry, onDone -> store.saveFinanceEntry(entry, onDone) },
            deleteFinanceEntry = { entry -> store.deleteFinanceEntry(entry) },
            saveKitItem = { item, onDone -> store.saveKitItem(item, onDone) },
            deleteKitItem = { item -> store.deleteKitItem(item) },
            createInvite = { email, role, perms, onCode -> store.createInvite(email, role, perms, onCode) },
            revokeInvite = { inv -> store.revokeInvite(inv) },
            updateMemberPermissions = { _, _, _, onDone ->
                store.showMessage("La gestione permessi multi-utente richiede l'accesso Google.")
                onDone()
            },
            removeMember = { _ ->
                store.showMessage("Funzione disponibile nella modalità cloud con Google.")
            },
            updateClub = { name, city, stadium, season, accent, logo, onDone ->
                scope.launch { themePrefs.setAccentId(accent) }
                store.updateClub(name, city, stadium, season, accent, logo, onDone)
            },
            selectClub = {},
            lookupInvite = {
                store.showMessage("Esci dalla modalità ospite e accedi con Google per usare inviti cloud.")
            },
            acceptInvite = { _, onDone ->
                store.showMessage("Accedi con Google per unirti a una società cloud.")
                onDone()
            },
            clearInvitePreview = {},
            createNewClub = { _, _, _, _, _, _, onDone ->
                store.showMessage("Accedi con Google per creare più società sincronizzate.")
                onDone()
            }
        )
    }

    MainWorkspaceShell(
        bundle = bundle,
        memberships = memberships,
        currentUserId = store.guestUid,
        userDisplayName = store.guestDisplayName,
        userEmail = store.guestEmail,
        userPhotoUrl = null,
        selectedEventIdForCallUps = selectedEventIdForCallUps,
        pendingInviteCode = null,
        onConsumeInviteCode = {},
        invitePreview = null,
        isBusy = isBusy,
        isGuestMode = true,
        darkThemeEnabled = darkThemeEnabled,
        soundEnabled = soundEnabled,
        hapticsEnabled = hapticsEnabled,
        currentAccentId = currentAccentId,
        snackbarHostState = snackbarHostState,
        actions = actions,
        onToggleDarkTheme = { enabled ->
            scope.launch { themePrefs.setDarkMode(enabled) }
        },
        onToggleSound = { enabled ->
            scope.launch { themePrefs.setSoundEnabled(enabled) }
        },
        onToggleHaptics = { enabled ->
            scope.launch { themePrefs.setHapticsEnabled(enabled) }
        },
        onSelectAccent = { id ->
            scope.launch { themePrefs.setAccentId(id) }
            val club = bundle.club
            if (club != null) {
                store.updateClub(
                    name = club.name,
                    city = club.city,
                    stadium = club.stadium,
                    seasonName = club.seasonName,
                    accentColorId = id,
                    logoUrl = club.logoUrl
                )
            }
        },
        onSignOut = {
            scope.launch { themePrefs.setGuestMode(false) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainWorkspaceShell(
    bundle: ClubBundle,
    memberships: List<UserMembership>,
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    userPhotoUrl: String?,
    selectedEventIdForCallUps: String?,
    pendingInviteCode: String?,
    onConsumeInviteCode: () -> Unit,
    invitePreview: Invite?,
    isBusy: Boolean,
    isGuestMode: Boolean,
    darkThemeEnabled: Boolean,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    currentAccentId: String,
    snackbarHostState: SnackbarHostState,
    actions: WorkspaceActions,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectAccent: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val scope = rememberCoroutineScope()
    var showHubSheet by remember { mutableStateOf(false) }

    val club = bundle.club ?: return
    val actor = bundle.currentMember

    LaunchedEffect(pendingInviteCode) {
        if (!pendingInviteCode.isNullOrBlank()) {
            actions.lookupInvite(pendingInviteCode)
            onConsumeInviteCode()
            navController.navigate(ROUTE_SETTINGS) {
                launchSingleTop = true
            }
        }
    }

    val soundEngine = LocalClubSound.current

    fun navigateTop(route: String) {
        if (currentDest?.route != route) {
            soundEngine.play(ClubSound.SWISH)
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val allSections = listOf(
        NavSection("Dashboard", Icons.Rounded.Dashboard, ROUTE_DASHBOARD, "nav_dashboard"),
        NavSection("Rosa", Icons.Rounded.Groups, ROUTE_SQUAD, "nav_squad"),
        NavSection("Calendario", Icons.Rounded.CalendarMonth, ROUTE_CALENDAR, "nav_calendar"),
        NavSection("Convocazioni", Icons.Rounded.Checklist, ROUTE_CALLUPS, "nav_callups"),
        NavSection("Tattica", Icons.Rounded.Sports, ROUTE_TACTICS, "nav_tactics"),
        NavSection("Tesoreria", Icons.Rounded.AccountBalanceWallet, ROUTE_FINANCE_KIT, "nav_finance_kit"),
        NavSection("Statistiche", Icons.Rounded.BarChart, ROUTE_STATS, "nav_stats"),
        NavSection("Bacheca", Icons.Rounded.Campaign, ROUTE_COMMS, "nav_comms", bundle.unreadCommunicationsCount),
        NavSection("Sponsor", Icons.Rounded.Handshake, ROUTE_SPONSORS, "nav_sponsors"),
        NavSection("Social", Icons.Rounded.Share, ROUTE_SOCIAL, "nav_social"),
        NavSection("Team", Icons.Rounded.ManageAccounts, ROUTE_TEAM, "nav_team"),
        NavSection("Impostazioni", Icons.Rounded.Settings, ROUTE_SETTINGS, "nav_settings")
    )

    val currentRoute = currentDest?.route
    val isSecondaryHubRoute = currentRoute in setOf(
        ROUTE_CALLUPS, ROUTE_TACTICS, ROUTE_FINANCE_KIT, ROUTE_STATS, ROUTE_SPONSORS, ROUTE_SOCIAL, ROUTE_TEAM
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.height(10.dp))
                    ClubImage(
                        imageUrl = club.logoUrl,
                        contentDescription = club.name,
                        useDefaultCrestDrawable = true,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { navigateTop(ROUTE_SETTINGS) }
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyColumn(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(allSections.size) { idx ->
                            val sec = allSections[idx]
                            val selected = currentRoute == sec.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(sec.route) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (sec.badgeCount > 0) {
                                                Badge { Text(sec.badgeCount.toString()) }
                                            }
                                        }
                                    ) {
                                        Icon(sec.icon, contentDescription = sec.label)
                                    }
                                },
                                label = { Text(sec.label, maxLines = 1) },
                                modifier = Modifier.testTag(sec.testTag)
                            )
                        }
                    }
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.navigationBars,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.clickable { navigateTop(ROUTE_SETTINGS) }
                            ) {
                                ClubImage(
                                    imageUrl = club.logoUrl,
                                    contentDescription = club.name,
                                    useDefaultCrestDrawable = true,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = club.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isGuestMode) "Ospite · Dati locali"
                                        else (actor?.roleEnum?.labelIt ?: club.seasonName),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isGuestMode) {
                                    StatusPill("OSPITE", MaterialTheme.colorScheme.primary)
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { navigateTop(ROUTE_COMMS) },
                                modifier = Modifier.testTag("topbar_comms_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (bundle.unreadCommunicationsCount > 0) {
                                            Badge { Text(bundle.unreadCommunicationsCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Campaign, contentDescription = "Comunicazioni")
                                }
                            }
                            IconButton(
                                onClick = { navigateTop(ROUTE_SETTINGS) },
                                modifier = Modifier.testTag("topbar_settings_button")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Impostazioni")
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_DASHBOARD,
                                onClick = { navigateTop(ROUTE_DASHBOARD) },
                                icon = { Icon(Icons.Rounded.Dashboard, contentDescription = "Dashboard") },
                                label = { Text("Home") },
                                modifier = Modifier.testTag("bottom_nav_dashboard")
                            )
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_SQUAD,
                                onClick = { navigateTop(ROUTE_SQUAD) },
                                icon = { Icon(Icons.Rounded.Groups, contentDescription = "Rosa") },
                                label = { Text("Rosa") },
                                modifier = Modifier.testTag("bottom_nav_squad")
                            )
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_CALENDAR,
                                onClick = { navigateTop(ROUTE_CALENDAR) },
                                icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = "Calendario") },
                                label = { Text("Calendario") },
                                modifier = Modifier.testTag("bottom_nav_calendar")
                            )
                            NavigationBarItem(
                                selected = currentRoute == ROUTE_COMMS,
                                onClick = { navigateTop(ROUTE_COMMS) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (bundle.unreadCommunicationsCount > 0) {
                                                Badge { Text(bundle.unreadCommunicationsCount.toString()) }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Campaign, contentDescription = "Bacheca")
                                    }
                                },
                                label = { Text("Bacheca") },
                                modifier = Modifier.testTag("bottom_nav_comms")
                            )
                            NavigationBarItem(
                                selected = isSecondaryHubRoute || showHubSheet,
                                onClick = { showHubSheet = true },
                                icon = { Icon(Icons.Rounded.Apps, contentDescription = "Menu Club") },
                                label = { Text("Club") },
                                modifier = Modifier.testTag("bottom_nav_club_hub")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_DASHBOARD,
                    enterTransition = {
                        fadeIn(animationSpec = tween(220)) +
                            slideInHorizontally(animationSpec = tween(220)) { it / 24 }
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(160))
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(220))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(160))
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable(ROUTE_DASHBOARD) {
                        DashboardScreen(
                            bundle = bundle,
                            currentUserId = currentUserId,
                            onNavigateToSquad = { navigateTop(ROUTE_SQUAD) },
                            onNavigateToCalendar = { navigateTop(ROUTE_CALENDAR) },
                            onNavigateToCallUps = { eventId ->
                                actions.selectEventForCallUps(eventId)
                                navigateTop(ROUTE_CALLUPS)
                            },
                            onNavigateToTactics = { navigateTop(ROUTE_TACTICS) },
                            onNavigateToFinanceKit = { navigateTop(ROUTE_FINANCE_KIT) },
                            onNavigateToStats = { navigateTop(ROUTE_STATS) },
                            onNavigateToComms = { navigateTop(ROUTE_COMMS) },
                            onNavigateToSponsors = { navigateTop(ROUTE_SPONSORS) },
                            onNavigateToSocial = { navigateTop(ROUTE_SOCIAL) },
                            onNavigateToTeam = { navigateTop(ROUTE_TEAM) },
                            onNavigateToSettings = { navigateTop(ROUTE_SETTINGS) }
                        )
                    }
                    composable(ROUTE_SQUAD) {
                        SquadScreen(
                            bundle = bundle,
                            isBusy = isBusy,
                            onSavePlayer = actions.savePlayer,
                            onDeletePlayer = actions.deletePlayer
                        )
                    }
                    composable(ROUTE_CALENDAR) {
                        CalendarScreen(
                            bundle = bundle,
                            isBusy = isBusy,
                            onSaveEvent = actions.saveEvent,
                            onDeleteEvent = actions.deleteEvent,
                            onSyncMatchStats = actions.syncMatchStats,
                            onOpenCallUps = { eventId ->
                                actions.selectEventForCallUps(eventId)
                                navigateTop(ROUTE_CALLUPS)
                            }
                        )
                    }
                    composable(ROUTE_CALLUPS) {
                        CallUpsScreen(
                            bundle = bundle,
                            preselectedEventId = selectedEventIdForCallUps,
                            isBusy = isBusy,
                            onSaveCallUps = actions.updateCallUps
                        )
                    }
                    composable(ROUTE_TACTICS) {
                        TacticsScreen(
                            bundle = bundle,
                            isBusy = isBusy,
                            onSaveTactic = actions.saveTactic,
                            onDeleteTactic = actions.deleteTactic
                        )
                    }
                    composable(ROUTE_FINANCE_KIT) {
                        FinanceKitScreen(
                            bundle = bundle,
                            isBusy = isBusy,
                            onSaveFinance = actions.saveFinanceEntry,
                            onDeleteFinance = actions.deleteFinanceEntry,
                            onSaveKitItem = actions.saveKitItem,
                            onDeleteKitItem = actions.deleteKitItem
                        )
                    }
                    composable(ROUTE_STATS) {
                        StatisticsScreen(bundle = bundle)
                    }
                    composable(ROUTE_COMMS) {
                        CommunicationsScreen(
                            bundle = bundle,
                            currentUserId = currentUserId,
                            isBusy = isBusy,
                            onSaveCommunication = actions.saveCommunication,
                            onMarkRead = actions.markCommunicationRead,
                            onMarkAllRead = actions.markAllCommunicationsRead,
                            onDeleteCommunication = actions.deleteCommunication
                        )
                    }
                    composable(ROUTE_SPONSORS) {
                        SponsorsScreen(
                            bundle = bundle,
                            isBusy = isBusy,
                            onSaveSponsor = actions.saveSponsor,
                            onDeleteSponsor = actions.deleteSponsor
                        )
                    }
                    composable(ROUTE_SOCIAL) {
                        SocialMediaScreen(
                            bundle = bundle,
                            isBusy = isBusy,
                            onSavePost = actions.saveSocialPost,
                            onUpdateStatus = actions.updateSocialStatus,
                            onDeletePost = actions.deleteSocialPost
                        )
                    }
                    composable(ROUTE_TEAM) {
                        TeamCollaboratorsScreen(
                            bundle = bundle,
                            currentUserId = currentUserId,
                            isBusy = isBusy,
                            onCreateInvite = actions.createInvite,
                            onRevokeInvite = actions.revokeInvite,
                            onUpdateMemberPermissions = actions.updateMemberPermissions,
                            onRemoveMember = actions.removeMember,
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }
                    composable(ROUTE_SETTINGS) {
                        SettingsClubScreen(
                            bundle = bundle,
                            memberships = memberships,
                            userDisplayName = userDisplayName,
                            userEmail = userEmail,
                            userPhotoUrl = userPhotoUrl,
                            darkThemeEnabled = darkThemeEnabled,
                            soundEnabled = soundEnabled,
                            hapticsEnabled = hapticsEnabled,
                            currentAccentId = currentAccentId,
                            invitePreview = invitePreview,
                            isBusy = isBusy,
                            isGuestMode = isGuestMode,
                            onToggleDarkTheme = onToggleDarkTheme,
                            onToggleSound = onToggleSound,
                            onToggleHaptics = onToggleHaptics,
                            onSelectAccent = onSelectAccent,
                            onUpdateClub = actions.updateClub,
                            onSelectClub = actions.selectClub,
                            onLookupInvite = actions.lookupInvite,
                            onAcceptInvite = actions.acceptInvite,
                            onClearInvitePreview = actions.clearInvitePreview,
                            onCreateNewClub = actions.createNewClub,
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }

    if (showHubSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHubSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Moduli Società",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val hubItems = listOf(
                    Triple("Lavagna Tattica", "Moduli, formazione interattiva e disegni", Icons.Rounded.Sports to ROUTE_TACTICS),
                    Triple("Tesoreria & Kit", "Bilancio, quote giocatori e magazzino", Icons.Rounded.AccountBalanceWallet to ROUTE_FINANCE_KIT),
                    Triple("Convocazioni", "Prepara liste e conferme gara", Icons.Rounded.Checklist to ROUTE_CALLUPS),
                    Triple("Statistiche", "Grafici stagione, marcatori e assist", Icons.Rounded.BarChart to ROUTE_STATS),
                    Triple("Collaboratori & Inviti", "Ruoli, permessi e registro attività", Icons.Rounded.ManageAccounts to ROUTE_TEAM),
                    Triple("Sponsor & Partner", "Galleria sponsor e contatti", Icons.Rounded.Handshake to ROUTE_SPONSORS),
                    Triple("Social Media", "Piano editoriale, idee e grafiche", Icons.Rounded.Share to ROUTE_SOCIAL),
                    Triple("Impostazioni Club", "Tema, audio, aptica, colori e account", Icons.Rounded.Settings to ROUTE_SETTINGS)
                )
                hubItems.forEach { (title, subtitle, pair) ->
                    val (icon, route) = pair
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hub_item_${title.lowercase().replace(" ", "_")}"),
                        onClick = {
                            showHubSheet = false
                            navigateTop(route)
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleMedium)
                                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun LoadingWorkspaceScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Caricamento società…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private data class WorkspaceActions(
    val selectEventForCallUps: (String?) -> Unit,
    val savePlayer: (Player, () -> Unit) -> Unit,
    val deletePlayer: (Player) -> Unit,
    val saveEvent: (ClubEvent, (String) -> Unit) -> Unit,
    val deleteEvent: (ClubEvent) -> Unit,
    val syncMatchStats: (ClubEvent) -> Unit,
    val updateCallUps: (ClubEvent, List<String>, Map<String, String>, Map<String, String>) -> Unit,
    val saveCommunication: (Communication, () -> Unit) -> Unit,
    val markCommunicationRead: (Communication) -> Unit,
    val markAllCommunicationsRead: (List<Communication>) -> Unit,
    val deleteCommunication: (Communication) -> Unit,
    val saveSponsor: (Sponsor, () -> Unit) -> Unit,
    val deleteSponsor: (Sponsor) -> Unit,
    val saveSocialPost: (SocialPost, () -> Unit) -> Unit,
    val updateSocialStatus: (SocialPost, SocialStatus) -> Unit,
    val deleteSocialPost: (SocialPost) -> Unit,
    val saveTactic: (TacticBoard, (String) -> Unit) -> Unit,
    val deleteTactic: (TacticBoard) -> Unit,
    val saveFinanceEntry: (FinanceEntry, () -> Unit) -> Unit,
    val deleteFinanceEntry: (FinanceEntry) -> Unit,
    val saveKitItem: (KitItem, () -> Unit) -> Unit,
    val deleteKitItem: (KitItem) -> Unit,
    val createInvite: (String, ClubRole, Map<String, Boolean>, (String) -> Unit) -> Unit,
    val revokeInvite: (Invite) -> Unit,
    val updateMemberPermissions: (ClubMember, ClubRole, Map<String, Boolean>, () -> Unit) -> Unit,
    val removeMember: (ClubMember) -> Unit,
    val updateClub: (String, String, String, String, String, String?, () -> Unit) -> Unit,
    val selectClub: (String) -> Unit,
    val lookupInvite: (String) -> Unit,
    val acceptInvite: (Invite, () -> Unit) -> Unit,
    val clearInvitePreview: () -> Unit,
    val createNewClub: (String, String, String, String, String, String?, () -> Unit) -> Unit
)

private data class NavSection(
    val label: String,
    val icon: ImageVector,
    val route: String,
    val testTag: String,
    val badgeCount: Int = 0
)
