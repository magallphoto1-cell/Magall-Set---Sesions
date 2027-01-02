package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GoogleDriveAuthHelper
import com.example.data.PhotoSession
import com.example.data.PinVerifyResult
import com.example.data.PresentationStyle
import com.example.data.StudioRepository
import com.example.data.ThemePreference
import com.example.data.ThemePreferences
import com.example.data.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.PinLockScreen
import com.example.ui.auth.WelcomeScreen
import com.example.ui.auth.signOutUser
import com.example.ui.client.ClientGalleryScreen
import com.example.ui.client.ShareCatalogDialog
import com.example.ui.client.StyleShowcaseScreen
import com.example.ui.client.shareClientCatalogLink
import com.example.ui.components.MagallSetLogo
import com.example.ui.components.StyleSelectorSheet
import com.example.ui.settings.LegalPoliciesScreen
import com.example.ui.settings.LegalPolicyTab
import com.example.ui.settings.StudioSettingsScreen
import com.example.ui.studio.SessionDetailScreen
import com.example.ui.studio.SessionEditorDialog
import com.example.ui.studio.StudioHomeScreen
import com.example.ui.studio.StudioViewModel
import com.example.ui.theme.MagallSetTheme
import com.google.android.gms.auth.api.identity.Identity
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class AppTab(val label: String) {
    STUDIO("Estudio"),
    STYLES("Estilos"),
    SETTINGS("Ajustes"),
}

private enum class ActiveOverlay {
    NONE,
    SESSION_DETAIL,
    CLIENT_GALLERY,
    LEGAL,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MagallSetRoot()
        }
    }
}

@Composable
private fun MagallSetRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themePrefs = remember(context) { ThemePreferences(context.applicationContext) }
    val startupPrefs by themePrefs.startupPreferences.collectAsStateWithLifecycle(initialValue = null)

    val loadedPrefs = startupPrefs
    val savedTheme = loadedPrefs?.themePreference ?: ThemePreference.SYSTEM
    val savedStyle = loadedPrefs?.presentationStyle ?: PresentationStyle.MINIMALISTA

    if (loadedPrefs == null) {
        MagallSetTheme(
            themePreference = savedTheme,
            presentationStyle = savedStyle,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize(),
            ) {}
        }
        return
    }

    val firebaseReady = remember(context) {
        try {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        } catch (_: Exception) {
            false
        }
    }

    val systemDark = isSystemInDarkTheme()
    val resolvedDark = when (savedTheme) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> systemDark
    }
    val toggleLocalTheme: () -> Unit = {
        val next = if (resolvedDark) ThemePreference.LIGHT else ThemePreference.DARK
        scope.launch { themePrefs.setThemePreference(next) }
    }

    // Show friendly photographer-to-photographer welcome message once on first launch
    if (!loadedPrefs.hasSeenWelcome) {
        MagallSetTheme(
            themePreference = savedTheme,
            presentationStyle = savedStyle,
        ) {
            WelcomeScreen(
                themePreference = savedTheme,
                onToggleTheme = toggleLocalTheme,
                onGetStarted = {
                    scope.launch { themePrefs.setHasSeenWelcome(true) }
                },
            )
        }
        return
    }

    if (!firebaseReady) {
        MagallSetTheme(
            themePreference = savedTheme,
            presentationStyle = savedStyle,
        ) {
            Scaffold { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Modo vista previa: agrega app/google-services.json para activar Google Sign-In y Drive.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = toggleLocalTheme) {
                                Icon(
                                    imageVector = if (resolvedDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                    contentDescription = "Cambiar modo claro u oscuro",
                                )
                            }
                        }
                    }
                    StyleShowcaseScreen(
                        currentStyle = savedStyle,
                        currentTheme = savedTheme,
                        onSelectStyle = { style ->
                            scope.launch { themePrefs.setPresentationStyle(style) }
                        },
                        onSelectTheme = { pref ->
                            scope.launch { themePrefs.setThemePreference(pref) }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        return
    }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authLegalTab by remember { mutableStateOf<LegalPolicyTab?>(null) }
    val user = currentUser
    if (user == null) {
        MagallSetTheme(
            themePreference = savedTheme,
            presentationStyle = savedStyle,
        ) {
            val openTab = authLegalTab
            if (openTab != null) {
                LegalPoliciesScreen(
                    initialTab = openTab,
                    onBack = { authLegalTab = null },
                )
            } else {
                AuthScreen(
                    themePreference = savedTheme,
                    onToggleTheme = toggleLocalTheme,
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                    lastAccount = loadedPrefs.lastAccount,
                    lastAccountHasPin = loadedPrefs.lastAccount?.let { loadedPrefs.isPinEnabledFor(it.uid) } == true,
                    onOpenLegal = { tab -> authLegalTab = tab },
                )
            }
        }
    } else {
        LaunchedEffect(user.uid, user.displayName, user.email, user.photoUrl) {
            themePrefs.saveLastAccount(
                uid = user.uid,
                displayName = user.displayName,
                email = user.email,
                photoUrl = user.photoUrl?.toString(),
            )
        }
        key(user.uid) {
            val pinEnabledForUser = loadedPrefs.isPinEnabledFor(user.uid)
            var isPinUnlocked by rememberSaveable(user.uid) { mutableStateOf(false) }

            if (pinEnabledForUser && !isPinUnlocked) {
                MagallSetTheme(
                    themePreference = savedTheme,
                    presentationStyle = savedStyle,
                ) {
                    PinLockScreen(
                        userDisplayName = user.displayName,
                        userEmail = user.email,
                        userPhotoUrl = user.photoUrl?.toString(),
                        onVerifyPin = { pin -> themePrefs.verifyPin(user.uid, pin) },
                        onUnlocked = { isPinUnlocked = true },
                        onUseOtherAccount = {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onComplete = {
                                    scope.launch { themePrefs.clearPin() }
                                },
                            )
                        },
                    )
                }
            } else {
                AuthenticatedStudioApp(
                    currentUserId = user.uid,
                    userDisplayName = user.displayName,
                    userEmail = user.email,
                    userPhotoUrl = user.photoUrl?.toString(),
                    fallbackTheme = savedTheme,
                    fallbackStyle = savedStyle,
                    pinEnabled = pinEnabledForUser,
                    onVerifyPin = { pin -> themePrefs.verifyPin(user.uid, pin) },
                    onSavePin = { pin ->
                        isPinUnlocked = true
                        themePrefs.savePin(user.uid, pin)
                    },
                    onDisablePin = {
                        themePrefs.clearPin()
                    },
                    onLockNow = {
                        isPinUnlocked = false
                    },
                    themePreferences = themePrefs,
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedStudioApp(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
    userPhotoUrl: String?,
    fallbackTheme: ThemePreference,
    fallbackStyle: PresentationStyle,
    pinEnabled: Boolean,
    onVerifyPin: suspend (String) -> PinVerifyResult,
    onSavePin: suspend (String) -> Unit,
    onDisablePin: suspend () -> Unit,
    onLockNow: () -> Unit,
    themePreferences: ThemePreferences,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val authorizationClient = remember(context) { Identity.getAuthorizationClient(context) }

    val viewModel: StudioViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbIdRes = app.resources.getIdentifier("firestore_database_id", "string", app.packageName)
                val dbId = if (dbIdRes != 0) app.getString(dbIdRes) else ""
                check(dbId.isNotBlank()) { "Falta configurar firestore_database_id en firebase_applet_config.xml." }
                val db = FirebaseFirestore.getInstance(dbId)
                StudioViewModel(
                    repository = StudioRepository(db),
                    currentUserId = currentUserId,
                    themePreferences = themePreferences,
                )
            }
        },
    )

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            try {
                val authResult = authorizationClient.getAuthorizationResultFromIntent(result.data!!)
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    viewModel.onDriveAuthorized(token, notifyUser = true)
                } else {
                    viewModel.onDriveAuthCancelledOrFailed("No se obtuvo permiso de Google Drive.")
                }
            } catch (e: Exception) {
                viewModel.onDriveAuthCancelledOrFailed(e.localizedMessage ?: "No se pudo autorizar Google Drive.")
            }
        } else {
            viewModel.onDriveAuthCancelledOrFailed("Autorización de Google Drive cancelada.")
        }
    }

    val startDriveAuthorization: (Boolean) -> Unit = { notifyIfImmediate ->
        authorizationClient.authorize(GoogleDriveAuthHelper.buildAuthorizationRequest())
            .addOnSuccessListener { authResult ->
                if (authResult.hasResolution()) {
                    val pendingIntent = authResult.pendingIntent
                    if (pendingIntent != null) {
                        driveAuthLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
                    } else {
                        viewModel.onDriveAuthCancelledOrFailed("No se pudo abrir la autorización de Google Drive.")
                    }
                } else {
                    val token = authResult.accessToken
                    if (!token.isNullOrBlank()) {
                        viewModel.onDriveAuthorized(token, notifyUser = notifyIfImmediate)
                    } else {
                        viewModel.onDriveAuthCancelledOrFailed("No se obtuvo acceso a Google Drive.")
                    }
                }
            }
            .addOnFailureListener { err ->
                if (notifyIfImmediate) {
                    viewModel.onDriveAuthCancelledOrFailed(err.localizedMessage ?: "No se pudo conectar con Google Drive.")
                }
            }
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val photosState by viewModel.photosState.collectAsStateWithLifecycle()
    val selectedSessionId by viewModel.selectedSessionId.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()
    val driveConnected by viewModel.driveConnected.collectAsStateWithLifecycle()
    val driveAbout by viewModel.driveAbout.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val sessions = (sessionsState as? UiState.Success)?.data ?: emptyList()
    val selectedSession = remember(sessions, selectedSessionId) {
        sessions.firstOrNull { it.id == selectedSessionId }
    }

    var currentTab by remember { mutableStateOf(AppTab.STUDIO) }
    var overlay by remember { mutableStateOf(ActiveOverlay.NONE) }
    var selectedLegalTab by remember { mutableStateOf(LegalPolicyTab.SECURITY) }
    var showStyleSheet by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<PhotoSession?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val activeTheme = profile?.themeEnum ?: fallbackTheme
    val activeStyle = if (overlay == ActiveOverlay.CLIENT_GALLERY && selectedSession != null) {
        selectedSession.styleEnum
    } else {
        profile?.styleEnum ?: fallbackStyle
    }
    val systemDark = isSystemInDarkTheme()
    val resolvedDark = when (activeTheme) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> systemDark
    }
    val studioName = profile?.studioName?.ifBlank { userDisplayName?.ifBlank { "MagallSet" } ?: "MagallSet" }
        ?: userDisplayName?.ifBlank { "MagallSet" }
        ?: "MagallSet"

    // Attempt silent Drive token restoration if the user already granted drive.file previously.
    LaunchedEffect(currentUserId) {
        authorizationClient.authorize(GoogleDriveAuthHelper.buildAuthorizationRequest())
            .addOnSuccessListener { authResult ->
                if (!authResult.hasResolution()) {
                    val token = authResult.accessToken
                    if (!token.isNullOrBlank()) {
                        viewModel.onDriveAuthorized(token, notifyUser = false)
                    }
                }
            }
    }

    LaunchedEffect(Unit) {
        viewModel.driveAuthRequests.collect {
            startDriveAuthorization(true)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(sessionsState, selectedSessionId, overlay) {
        if (sessionsState is UiState.Success &&
            (overlay == ActiveOverlay.SESSION_DETAIL || overlay == ActiveOverlay.CLIENT_GALLERY) &&
            selectedSession == null
        ) {
            overlay = ActiveOverlay.NONE
            showShareDialog = false
            viewModel.selectSession(null)
        }
    }

    val toggleThemeQuick: () -> Unit = {
        val next = if (resolvedDark) ThemePreference.LIGHT else ThemePreference.DARK
        viewModel.setThemePreference(next, profile)
    }

    MagallSetTheme(
        themePreference = activeTheme,
        presentationStyle = activeStyle,
    ) {
        when {
            overlay == ActiveOverlay.LEGAL -> {
                LegalPoliciesScreen(
                    initialTab = selectedLegalTab,
                    studioName = studioName,
                    contactEmail = profile?.contactEmail ?: userEmail,
                    onBack = { overlay = ActiveOverlay.NONE },
                )
            }
            overlay == ActiveOverlay.CLIENT_GALLERY && selectedSession != null -> {
                val photos = (photosState as? UiState.Success)?.data ?: emptyList()
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                ) { innerPadding ->
                    ClientGalleryScreen(
                        session = selectedSession,
                        photos = photos,
                        studioName = studioName,
                        activeStyle = selectedSession.styleEnum,
                        onBack = { overlay = ActiveOverlay.SESSION_DETAIL },
                        onOpenStylePicker = { showStyleSheet = true },
                        onToggleTheme = toggleThemeQuick,
                        onShareCatalog = { showShareDialog = true },
                        onToggleFavorite = { photo ->
                            viewModel.togglePhotoFavorite(selectedSession.id, photo)
                        },
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
            overlay == ActiveOverlay.SESSION_DETAIL && selectedSession != null -> {
                Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
                    SessionDetailScreen(
                        session = selectedSession,
                        photosState = photosState,
                        uploadProgress = uploadProgress,
                        driveConnected = driveConnected,
                        onBack = {
                            overlay = ActiveOverlay.NONE
                            viewModel.selectSession(null)
                        },
                        onEditSession = {
                            editingSession = selectedSession
                            showEditorDialog = true
                        },
                        onDeleteSession = {
                            viewModel.deleteSession(selectedSession.id) {
                                overlay = ActiveOverlay.NONE
                            }
                        },
                        onOpenClientView = { overlay = ActiveOverlay.CLIENT_GALLERY },
                        onShareCatalog = { showShareDialog = true },
                        onAddPickedPhotos = { uris, setName, size ->
                            viewModel.addPickedLocalPhotos(context, selectedSession, uris, setName, size)
                        },
                        onAddUrlPhoto = { title, setName, url, aspect, camera, size ->
                            viewModel.addPhoto(selectedSession, title, setName, url, aspect, null, camera, size)
                        },
                        onToggleFavorite = { photo, _ ->
                            viewModel.togglePhotoFavorite(selectedSession.id, photo)
                        },
                        onDeletePhoto = { photo, _ ->
                            viewModel.deletePhoto(selectedSession.id, photo)
                        },
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
            else -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ) {
                                    AppTab.entries.forEach { tab ->
                                        val selected = tab == currentTab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                            icon = {
                                                Icon(
                                                    imageVector = when (tab) {
                                                        AppTab.STUDIO -> if (selected) Icons.Filled.PhotoLibrary else Icons.Outlined.PhotoLibrary
                                                        AppTab.STYLES -> if (selected) Icons.Filled.Palette else Icons.Outlined.Palette
                                                        AppTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
                                                    },
                                                    contentDescription = tab.label,
                                                )
                                            },
                                            label = { Text(tab.label) },
                                        )
                                    }
                                }
                            }
                        },
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    header = {
                                        MagallSetLogo(
                                            tint = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier
                                                .padding(vertical = 12.dp)
                                                .size(28.dp),
                                        )
                                    },
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ) {
                                    AppTab.entries.forEach { tab ->
                                        val selected = tab == currentTab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = when (tab) {
                                                        AppTab.STUDIO -> if (selected) Icons.Filled.PhotoLibrary else Icons.Outlined.PhotoLibrary
                                                        AppTab.STYLES -> if (selected) Icons.Filled.Palette else Icons.Outlined.Palette
                                                        AppTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
                                                    },
                                                    contentDescription = tab.label,
                                                )
                                            },
                                            label = { Text(tab.label) },
                                        )
                                    }
                                }
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                when (currentTab) {
                                    AppTab.STUDIO -> StudioHomeScreen(
                                        sessionsState = sessionsState,
                                        profile = profile,
                                        themePreference = activeTheme,
                                        driveConnected = driveConnected,
                                        driveAbout = driveAbout,
                                        isBusy = isBusy,
                                        onConnectDrive = {
                                            if (driveConnected) viewModel.refreshDriveQuota(notifyOnSuccess = true)
                                            else startDriveAuthorization(true)
                                        },
                                        onToggleTheme = toggleThemeQuick,
                                        onOpenStylePicker = { showStyleSheet = true },
                                        onCreateSession = {
                                            editingSession = null
                                            showEditorDialog = true
                                        },
                                        onLoadSample = { viewModel.loadSampleCollection() },
                                        onOpenSession = { session ->
                                            viewModel.selectSession(session.id)
                                            overlay = ActiveOverlay.SESSION_DETAIL
                                        },
                                        onPreviewClient = { session ->
                                            viewModel.selectSession(session.id)
                                            overlay = ActiveOverlay.CLIENT_GALLERY
                                        },
                                    )
                                    AppTab.STYLES -> StyleShowcaseScreen(
                                        currentStyle = activeStyle,
                                        currentTheme = activeTheme,
                                        onSelectStyle = { style ->
                                            viewModel.setDefaultPresentationStyle(style, profile)
                                        },
                                        onSelectTheme = { pref ->
                                            viewModel.setThemePreference(pref, profile)
                                        },
                                    )
                                    AppTab.SETTINGS -> StudioSettingsScreen(
                                        profile = profile,
                                        userDisplayName = userDisplayName,
                                        userEmail = userEmail,
                                        userPhotoUrl = userPhotoUrl,
                                        driveConnected = driveConnected,
                                        driveAbout = driveAbout,
                                        currentTheme = activeTheme,
                                        currentStyle = activeStyle,
                                        isBusy = isBusy,
                                        onConnectDrive = { startDriveAuthorization(true) },
                                        onRefreshDriveQuota = { viewModel.refreshDriveQuota(notifyOnSuccess = true) },
                                        onSelectTheme = { pref ->
                                            viewModel.setThemePreference(pref, profile)
                                        },
                                        onSaveProfile = { name, tagline, email, ig, web, style, theme, exists ->
                                            viewModel.saveProfile(name, tagline, email, ig, web, style, theme, exists)
                                        },
                                        pinEnabled = pinEnabled,
                                        onVerifyPin = onVerifyPin,
                                        onSavePin = onSavePin,
                                        onDisablePin = onDisablePin,
                                        onLockNow = onLockNow,
                                        onPinFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                        onOpenLegal = { tab ->
                                            selectedLegalTab = tab
                                            overlay = ActiveOverlay.LEGAL
                                        },
                                        onSignOut = {
                                            viewModel.clearDriveSession()
                                            signOutUser(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showStyleSheet) {
            StyleSelectorSheet(
                currentStyle = activeStyle,
                currentTheme = activeTheme,
                onSelectStyle = { style ->
                    if (overlay == ActiveOverlay.CLIENT_GALLERY && selectedSession != null) {
                        viewModel.updateSessionStyle(selectedSession.id, style)
                    } else {
                        viewModel.setDefaultPresentationStyle(style, profile)
                    }
                    showStyleSheet = false
                },
                onSelectTheme = { pref ->
                    viewModel.setThemePreference(pref, profile)
                },
                onDismiss = { showStyleSheet = false },
            )
        }

        if (showEditorDialog) {
            SessionEditorDialog(
                existing = editingSession,
                defaultStyle = activeStyle,
                onDismiss = { showEditorDialog = false },
                onSave = { title, client, cat, style, date, desc, cover, extUrl, sets, share, pub ->
                    val existing = editingSession
                    if (existing == null) {
                        viewModel.createSession(
                            title = title,
                            clientName = client,
                            category = cat,
                            style = style,
                            sessionDate = date,
                            description = desc,
                            coverImageUrl = cover,
                            externalCatalogUrl = extUrl,
                            sets = sets,
                            shareCode = share,
                            published = pub,
                            onCreated = { newId ->
                                showEditorDialog = false
                                viewModel.selectSession(newId)
                                overlay = ActiveOverlay.SESSION_DETAIL
                            },
                        )
                    } else {
                        viewModel.updateSession(
                            sessionId = existing.id,
                            title = title,
                            clientName = client,
                            category = cat,
                            style = style,
                            sessionDate = date,
                            description = desc,
                            coverImageUrl = cover,
                            externalCatalogUrl = extUrl,
                            sets = sets,
                            shareCode = share,
                            published = pub,
                            onUpdated = { showEditorDialog = false },
                        )
                    }
                },
            )
        }

        if (showShareDialog && selectedSession != null) {
            val photos = (photosState as? UiState.Success)?.data ?: emptyList()
            ShareCatalogDialog(
                session = selectedSession,
                photos = photos,
                studioName = studioName,
                activeStyle = selectedSession.styleEnum,
                isDark = resolvedDark,
                driveConnected = driveConnected,
                onPublishToDrive = {
                    val sessionSnapshot = selectedSession
                    val photoCount = photos.size
                    val styleSnapshot = selectedSession.styleEnum
                    viewModel.publishCatalogToDrive(
                        context = context,
                        session = sessionSnapshot,
                        photos = photos,
                        studioName = studioName,
                        style = styleSnapshot,
                        isDark = resolvedDark,
                        onPublished = { directCatalogUrl ->
                            shareClientCatalogLink(
                                context = context,
                                session = sessionSnapshot,
                                catalogUrl = directCatalogUrl,
                                studioName = studioName,
                                activeStyle = styleSnapshot,
                                photoCount = photoCount,
                            )
                        },
                    )
                },
                onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                onDismiss = { showShareDialog = false },
            )
        }
    }
}
