package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.KithNotificationHelper
import com.example.data.KithPlanningRepository
import com.example.data.KithRepository
import com.example.data.KithUserSettings
import com.example.data.SettingsPreferences
import com.example.data.VoicePlayerManager
import com.example.data.VoiceRecorderManager
import com.example.data.model.CircleMember
import com.example.ui.CircleSpaceData
import com.example.ui.GateState
import com.example.ui.KithViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.CircleGateScreen
import com.example.ui.auth.OnboardingScreen
import com.example.ui.auth.signOut
import com.example.ui.components.FloatingDarkNavBar
import com.example.ui.components.FloatingNavItem
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.KithEmptyState
import com.example.ui.components.KithLoadingState
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.CircleSwitcherSheet
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.FreePingSheet
import com.example.ui.screens.FriendProfileSheet
import com.example.ui.screens.MapScreen
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.PlansSection
import com.example.ui.screens.ProfileSheet
import com.example.ui.screens.SettingsSheet
import com.example.ui.theme.KithTheme
import com.example.ui.theme.LocalKithBottomNavPadding
import com.example.ui.theme.LocalKithExtendedColors
import com.example.ui.theme.LocalKithReducedMotion
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private enum class KithTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    FEED("Feed", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary, "nav_feed"),
    CHATS("Chats", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_chats"),
    MAP("Map", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_map"),
    PLANS("Plans", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_plans")
}

private data class PendingDeepLink(
    val tab: String? = null,
    val dmUid: String? = null,
    val threadId: String? = null,
    val circleId: String? = null,
    val plansSection: String? = null,
    val inviteCode: String? = null,
    val nonce: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {
    private val pendingDeepLinkState = mutableStateOf<PendingDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck()
        com.example.data.VideoUploadBridge.provider = com.example.data.CloudinaryUploader
        com.example.data.KithDiagnostics.installUncaughtHook()
        com.example.data.KithDiagnostics.recordEvent("App", "MainActivity created")
        enableEdgeToEdge()
        captureDeepLink(intent)
        setContent {
            val context = LocalContext.current
            val settingsPreferences = remember(context) { SettingsPreferences(context.applicationContext) }
            val settings by settingsPreferences.settingsFlow.collectAsStateWithLifecycle(initialValue = KithUserSettings())
            val deepLink by pendingDeepLinkState

            KithTheme(settings = settings) {
                val view = LocalView.current
                val isDark = LocalKithExtendedColors.current.isDark
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }
                AppContent(
                    settingsPreferences = settingsPreferences,
                    settings = settings,
                    deepLink = deepLink,
                    onConsumeDeepLink = { pendingDeepLinkState.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureDeepLink(intent)
    }

    private fun captureDeepLink(intent: Intent?) {
        if (intent == null) return
        val tab = intent.getStringExtra(KithNotificationHelper.EXTRA_OPEN_TAB)
            ?: intent.getStringExtra("tab")
        val dmUid = intent.getStringExtra(KithNotificationHelper.EXTRA_OPEN_DM_UID)
            ?: intent.getStringExtra("dmUid")
        val threadId = intent.getStringExtra(KithNotificationHelper.EXTRA_OPEN_THREAD_ID)
            ?: intent.getStringExtra("threadId")
        val circleId = intent.getStringExtra(KithNotificationHelper.EXTRA_OPEN_CIRCLE_ID)
            ?: intent.getStringExtra("circleId")
        val rawSection = intent.getStringExtra(KithNotificationHelper.EXTRA_OPEN_PLANS_SECTION)
            ?: intent.getStringExtra("plansSection")
            ?: intent.getStringExtra("category")
        val mappedSection = when (rawSection?.lowercase()) {
            "polls" -> "POLLS"
            "bucket", "list" -> "BUCKET"
            "countdowns", "countdown" -> "COUNTDOWNS"
            "calendar", "events", "events_countdowns" -> "CALENDAR"
            else -> null
        }
        val uriInviteCode = intent.data?.takeIf {
            it.scheme.equals("kith", ignoreCase = true) && it.host.equals("join", ignoreCase = true)
        }?.getQueryParameter("code")?.trim()?.uppercase()?.takeIf { it.isNotBlank() }

        if (!tab.isNullOrBlank() || !dmUid.isNullOrBlank() || !threadId.isNullOrBlank() || !circleId.isNullOrBlank() || mappedSection != null || uriInviteCode != null) {
            pendingDeepLinkState.value = PendingDeepLink(
                tab = tab,
                dmUid = dmUid,
                threadId = threadId,
                circleId = circleId,
                plansSection = mappedSection,
                inviteCode = uriInviteCode
            )
        }
    }

    private fun configureAppCheck() {
        runCatching {
            val appCheck = com.google.firebase.appcheck.FirebaseAppCheck.getInstance()
            val factory = if (BuildConfig.DEBUG) {
                com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory.getInstance()
            } else {
                com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory.getInstance()
            }
            appCheck.installAppCheckProviderFactory(factory)
        }.onFailure { err ->
            com.example.data.KithDiagnostics.recordError("AppCheck", "Init skipped", err)
        }
    }
}

@Composable
private fun AppContent(
    settingsPreferences: SettingsPreferences,
    settings: KithUserSettings,
    deepLink: PendingDeepLink?,
    onConsumeDeepLink: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(550L)
        showSplash = false
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
            com.example.data.MusicPreviewPlayer.stop()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        } else {
            val uid = user.uid
            key(uid) {
                KithAuthenticatedRoot(
                    currentUserId = uid,
                    settingsPreferences = settingsPreferences,
                    settings = settings,
                    deepLink = deepLink,
                    onConsumeDeepLink = onConsumeDeepLink
                )
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(340))
        ) {
            KithWarmSplashOverlay()
        }
    }
}

@Composable
private fun KithWarmSplashOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onBackground,
                shadowElevation = 6.dp,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = "Kith",
                        tint = MaterialTheme.colorScheme.background,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Text(
                text = "Kith",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Your close circle, quietly connected",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun KithAuthenticatedRoot(
    currentUserId: String,
    settingsPreferences: SettingsPreferences,
    settings: KithUserSettings,
    deepLink: PendingDeepLink?,
    onConsumeDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: KithViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val coreRepo = KithRepository(db)
                KithViewModel(
                    repository = coreRepo,
                    planningRepository = KithPlanningRepository(coreRepo),
                    settingsPreferences = settingsPreferences,
                    notificationHelper = KithNotificationHelper(app),
                    appContext = app.applicationContext,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val gateState by viewModel.gateState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val gateError by viewModel.gateError.collectAsStateWithLifecycle()
    val pendingOnboardingCircleId by viewModel.pendingOnboardingCircleId.collectAsStateWithLifecycle()

    when (val state = gateState) {
        is GateState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                KithLoadingState(message = "Opening your circle…")
            }
        }

        is GateState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.widthIn(max = 420.dp)
                ) {
                    KithEmptyState(
                        icon = Icons.Rounded.CloudOff,
                        title = "Could not load your circle",
                        subtitle = state.message,
                        actionLabel = "Retry",
                        onAction = { viewModel.retryLoadCircle() }
                    )
                    androidx.compose.material3.TextButton(
                        onClick = { signOut(credentialManager, scope) }
                    ) {
                        Text("Sign out", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        is GateState.NeedsCircle -> {
            CircleGateScreen(
                isBusy = isBusy,
                errorMessage = gateError,
                isAddingAdditionalCircle = false,
                initialInviteCode = deepLink?.inviteCode.orEmpty(),
                onJoinWithInvite = { code, name, handle, iconKey, genres, artists ->
                    if (!deepLink?.inviteCode.isNullOrBlank()) onConsumeDeepLink()
                    viewModel.joinWithInvite(code, name, handle, iconKey, genres, artists)
                },
                onCreateCircle = { cName, cDesc, name, handle, iconKey, genres, artists, seedStarter, circleType ->
                    viewModel.createCircle(
                        circleName = cName,
                        circleDesc = cDesc,
                        displayName = name,
                        handle = handle,
                        emoji = iconKey,
                        genres = genres,
                        artists = artists,
                        seedStarterSpaces = seedStarter,
                        circleType = circleType
                    )
                },
                onBackOrSignOut = { signOut(credentialManager, scope) }
            )
        }

        is GateState.Active -> {
            val space = state.space
            if ((!space.userAccount.onboardingDone && !settings.onboardingCompleted) || pendingOnboardingCircleId == space.circle.id) {
                OnboardingScreen(
                    space = space,
                    initialShareBattery = settings.shareBattery,
                    initialShowCalendarBusy = settings.showCalendarBusy,
                    hasExistingCircle = space.userAccount.circleIds.size > 1 || space.userAccount.onboardingDone,
                    onSaveProfileBasics = { dName, dHandle, dEmoji, bio, interests, genres, artists, homeLabel, homeLat, homeLng, shareHome, shareBattery ->
                        val me = space.currentMember
                        viewModel.updateProfileAndMusic(
                            space = space,
                            displayName = dName,
                            handle = dHandle,
                            bio = bio,
                            avatarEmoji = dEmoji,
                            avatarPhotoB64 = me?.avatarPhotoB64 ?: space.userAccount.avatarPhotoB64,
                            interests = interests,
                            musicGenres = genres,
                            topArtists = artists,
                            spotifyProfileUrl = space.userAccount.spotifyProfileUrl,
                            nowSpinningTitle = me?.nowSpinningTitle,
                            nowSpinningArtist = me?.nowSpinningArtist,
                            nowSpinningUrl = me?.nowSpinningUrl,
                            nowSpinningArtUrl = me?.nowSpinningArtUrl,
                            homeAddressLabel = homeLabel,
                            homeLat = homeLat,
                            homeLng = homeLng,
                            shareHomeAddress = shareHome,
                            shareBattery = shareBattery
                        )
                    },
                    onToggleCalendarBusy = { viewModel.setShowCalendarBusy(it) },
                    onFinish = { viewModel.completeOnboarding(space.circle.id) }
                )
            } else {
                KithMainShell(
                    space = space,
                    settings = settings,
                    currentUserId = currentUserId,
                    viewModel = viewModel,
                    deepLink = deepLink,
                    onConsumeDeepLink = onConsumeDeepLink,
                    onSignOut = { signOut(credentialManager, scope) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KithMainShell(
    space: CircleSpaceData,
    settings: KithUserSettings,
    currentUserId: String,
    viewModel: KithViewModel,
    deepLink: PendingDeepLink?,
    onConsumeDeepLink: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val userCircles by viewModel.userCircles.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val bucketPhotosState by viewModel.bucketPhotosState.collectAsStateWithLifecycle()
    val weatherByKey by viewModel.weatherByKey.collectAsStateWithLifecycle()
    val busyBlocks by viewModel.busyBlocks.collectAsStateWithLifecycle()
    val personalCalendarEvents by viewModel.personalCalendarEvents.collectAsStateWithLifecycle()
    val compressedMedia by viewModel.compressedMedia.collectAsStateWithLifecycle()
    val isCompressingMedia by viewModel.isCompressingMedia.collectAsStateWithLifecycle()
    val videoUploadProgress by viewModel.videoUploadProgress.collectAsStateWithLifecycle()
    val videoUploadLabel by viewModel.videoUploadLabel.collectAsStateWithLifecycle()
    val resolvedSpotify by viewModel.resolvedSpotifyTrack.collectAsStateWithLifecycle()
    val isResolvingSpotify by viewModel.isResolvingSpotify.collectAsStateWithLifecycle()
    val syncedProposalLocation by viewModel.syncedProposalLocation.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val gateError by viewModel.gateError.collectAsStateWithLifecycle()
    val postLimit by viewModel.postLimit.collectAsStateWithLifecycle()
    val pendingLocalVideos by viewModel.pendingLocalVideos.collectAsStateWithLifecycle()

    LaunchedEffect(settings.showPersonalCalendar) {
        if (settings.showPersonalCalendar) {
            viewModel.refreshPersonalCalendarEvents()
        }
    }

    val voiceRecorder = remember(context) { VoiceRecorderManager(context.applicationContext) }
    val voicePlayer = remember(context) { VoicePlayerManager(context.applicationContext) }
    val isRecordingVoice by voiceRecorder.isRecording.collectAsStateWithLifecycle()
    val voiceElapsedMs by voiceRecorder.elapsedMs.collectAsStateWithLifecycle()
    val voiceAmplitudes by voiceRecorder.liveAmplitudes.collectAsStateWithLifecycle()
    val playingClipId by voicePlayer.playingClipId.collectAsStateWithLifecycle()
    val voicePlaybackState by voicePlayer.playbackState.collectAsStateWithLifecycle()

    DisposableEffect(voiceRecorder, voicePlayer) {
        onDispose {
            voiceRecorder.cancelRecording()
            voicePlayer.stop()
        }
    }

    var currentTab by remember { mutableStateOf(KithTab.FEED) }
    var plansInitialSection by remember { mutableStateOf(PlansSection.CALENDAR) }
    var activeChatThreadId by remember { mutableStateOf<String?>(null) }

    var showProfileSheet by remember { mutableStateOf(false) }
    var viewingFriend by remember { mutableStateOf<CircleMember?>(null) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var openSettingsToCircle by remember { mutableStateOf(false) }
    var showCircleSwitcher by remember { mutableStateOf(false) }
    var showAddCircleFlow by remember { mutableStateOf(false) }
    var showAnnualRecap by remember { mutableStateOf(false) }
    var showTopBarFreeSheet by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var pendingEventFromChat by remember { mutableStateOf<com.example.data.PlanDraft?>(null) }
    var pendingInviteCode by remember { mutableStateOf("") }

    // Update battery percentage the instant the app opens or resumes
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(space.circle.id, settings.shareBattery) {
        if (settings.shareBattery) {
            viewModel.refreshBatteryIfOptedIn(space.circle.id, true, force = true)
        }
    }
    DisposableEffect(lifecycleOwner, space.circle.id, settings.shareBattery) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && settings.shareBattery) {
                viewModel.refreshBatteryIfOptedIn(space.circle.id, true, force = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val freeFriendsCount = remember(space.members, currentUserId) {
        space.freeFriends(currentUserId).size
    }
    val inFullScreenChat = currentTab == KithTab.CHATS && activeChatThreadId != null

    // Handle notification & widget deep links (including switching circle first if needed)
    LaunchedEffect(deepLink, space.circle.id, space.members.size) {
        val link = deepLink ?: return@LaunchedEffect
        if (!link.circleId.isNullOrBlank() && link.circleId != space.circle.id) {
            viewModel.switchCircle(link.circleId)
            return@LaunchedEffect
        }
        when {
            !link.inviteCode.isNullOrBlank() -> {
                pendingInviteCode = link.inviteCode
                showAddCircleFlow = true
            }
            !link.dmUid.isNullOrBlank() -> {
                val friend = space.members.firstOrNull { it.userId == link.dmUid }
                if (friend != null) {
                    currentTab = KithTab.CHATS
                    viewModel.startDm(space, friend) { threadId -> activeChatThreadId = threadId }
                } else {
                    currentTab = KithTab.CHATS
                }
            }
            !link.threadId.isNullOrBlank() -> {
                currentTab = KithTab.CHATS
                activeChatThreadId = link.threadId
                viewModel.openChatThread(space.circle.id, link.threadId)
            }
            link.tab == "chats" -> currentTab = KithTab.CHATS
            link.tab == "map" -> currentTab = KithTab.MAP
            link.tab == "plans" || link.plansSection != null -> {
                plansInitialSection = when (link.plansSection) {
                    "POLLS" -> PlansSection.POLLS
                    "BUCKET" -> PlansSection.BUCKET
                    "COUNTDOWNS" -> PlansSection.COUNTDOWNS
                    else -> PlansSection.CALENDAR
                }
                currentTab = KithTab.PLANS
            }
            link.tab == "feed" -> currentTab = KithTab.FEED
        }
        onConsumeDeepLink()
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearActionMessage()
    }

    if (showAddCircleFlow) {
        BackHandler { showAddCircleFlow = false }
        val me = space.currentMember
        CircleGateScreen(
            isBusy = isBusy,
            errorMessage = gateError,
            isAddingAdditionalCircle = true,
            initialDisplayName = me?.displayName ?: space.userAccount.displayName,
            initialHandle = me?.handle ?: space.userAccount.handle,
            initialIconKey = me?.avatarEmoji ?: space.userAccount.avatarEmoji,
            initialGenres = (me?.musicGenres ?: space.userAccount.musicGenres).distinct(),
            initialArtists = (me?.topArtists ?: space.userAccount.topArtists).distinct(),
            initialInviteCode = pendingInviteCode,
            onJoinWithInvite = { code, name, handle, iconKey, genres, artists ->
                pendingInviteCode = ""
                viewModel.joinWithInvite(
                    code = code,
                    displayName = name.ifBlank { me?.displayName ?: space.userAccount.displayName },
                    handle = handle.ifBlank { me?.handle ?: space.userAccount.handle },
                    emoji = me?.avatarEmoji ?: iconKey,
                    genres = genres,
                    artists = artists,
                    onSuccess = { showAddCircleFlow = false }
                )
            },
            onCreateCircle = { cName, cDesc, name, handle, iconKey, genres, artists, seedStarter, circleType ->
                viewModel.createCircle(
                    circleName = cName,
                    circleDesc = cDesc,
                    displayName = name.ifBlank { me?.displayName ?: space.userAccount.displayName },
                    handle = handle.ifBlank { me?.handle ?: space.userAccount.handle },
                    emoji = me?.avatarEmoji ?: iconKey,
                    genres = genres,
                    artists = artists,
                    seedStarterSpaces = seedStarter,
                    circleType = circleType,
                    onSuccess = { showAddCircleFlow = false }
                )
            },
            onBackOrSignOut = { showAddCircleFlow = false }
        )
        return
    }

    if (currentTab != KithTab.FEED && !inFullScreenChat) {
        BackHandler { currentTab = KithTab.FEED }
    }

    val navItems = remember(freeFriendsCount) {
        KithTab.entries.map { tab ->
            FloatingNavItem(
                value = tab,
                label = tab.label,
                selectedIcon = tab.selectedIcon,
                unselectedIcon = tab.unselectedIcon,
                testTag = tab.testTag,
                badgeCount = if (tab == KithTab.CHATS) freeFriendsCount else 0
            )
        }
    }

    val density = LocalDensity.current
    var measuredNavBarHeight by remember { mutableStateOf(88.dp) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        val showFloatingNav = !isWide && !inFullScreenChat
        val effectiveBottomNavPadding = if (showFloatingNav) measuredNavBarHeight else 0.dp

        CompositionLocalProvider(LocalKithBottomNavPadding provides effectiveBottomNavPadding) {
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = if (inFullScreenChat) {
                        WindowInsets(0, 0, 0, 0)
                    } else if (showFloatingNav) {
                        // Exclude bottom inset so scrollable pages run edge-to-edge under the transparent floating nav bar
                        WindowInsets(0, 0, 0, 0)
                    } else {
                        WindowInsets.safeDrawing
                    },
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = effectiveBottomNavPadding)
                        )
                    },
            topBar = {
                if (!inFullScreenChat) {
                    TopAppBar(
                        title = {
                            Surface(
                                onClick = { showCircleSwitcher = true },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .testTag("circle_switcher_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                                ) {
                                    Text(
                                        text = space.circle.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer) {
                                        Text(
                                            text = "${space.members.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandMore,
                                        contentDescription = "Switch friend circle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showGlobalSearch = true },
                                modifier = Modifier.testTag("global_search_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = "Search circle",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(48.dp)
                                    .clickable { showProfileSheet = true }
                                    .testTag("profile_avatar_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                FriendAvatarBubble(
                                    iconKey = space.currentMember?.avatarEmoji ?: space.userAccount.avatarEmoji,
                                    photoB64 = space.currentMember?.avatarPhotoB64 ?: space.userAccount.avatarPhotoB64,
                                    size = 38.dp,
                                    isFreeNow = space.currentMember?.isFreeNow() == true,
                                    highlightRing = !space.currentMember?.nowSpinningTitle.isNullOrBlank()
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (inFullScreenChat) Modifier else Modifier.padding(top = innerPadding.calculateTopPadding()))
            ) {
                if (isWide && !inFullScreenChat) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        val railColors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.onBackground,
                            indicatorColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        KithTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                colors = railColors,
                                onClick = {
                                    if (tab != KithTab.CHATS) {
                                        activeChatThreadId = null
                                        viewModel.closeChatThread()
                                    }
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    VerticalDivider(
                        thickness = 0.6.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val reducedMotion = LocalKithReducedMotion.current
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            val dur = if (reducedMotion) 0 else 170
                            fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                        },
                        label = "kith_tab_transition",
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                    ) { activeTab ->
                        when (activeTab) {
                            KithTab.FEED -> {
                                FeedScreen(
                                    space = space,
                                    currentUserId = currentUserId,
                                    commentsState = commentsState,
                                    weatherByKey = weatherByKey,
                                    lastSeenFeedEpochMs = settings.lastSeenFeedEpochMs,
                                    compressedMedia = compressedMedia,
                                    isCompressingMedia = isCompressingMedia,
                                    videoUploadProgress = videoUploadProgress,
                                    videoUploadLabel = videoUploadLabel,
                                    resolvedSpotify = resolvedSpotify,
                                    isResolvingSpotify = isResolvingSpotify,
                                    isRecordingVoice = isRecordingVoice,
                                    playingClipId = playingClipId,
                                    isBusy = isBusy,
                                    onMarkFeedSeen = { viewModel.markFeedSeen(it) },
                                    onToggleFreeStatus = { freeNow, note, hours ->
                                        viewModel.toggleFreeStatus(space, freeNow, note, hours)
                                    },
                                    onOpenFriendProfile = { viewingFriend = it },
                                    onOpenGroupChat = { threadId ->
                                        activeChatThreadId = threadId
                                        viewModel.openChatThread(space.circle.id, threadId)
                                        currentTab = KithTab.CHATS
                                    },
                                    onPickPhoto = { uri -> viewModel.compressSelectedPhoto(context, uri) },
                                    onPickVideo = { uri -> viewModel.compressSelectedVideo(context, uri) },
                                    onClearMedia = { viewModel.clearCompressedMedia() },
                                    onResolveSpotify = { url -> viewModel.resolveSpotifyLink(url) },
                                    onClearSpotify = { viewModel.clearResolvedSpotify() },
                                    onStartVoiceRecord = { voiceRecorder.startRecording() },
                                    onStopVoiceRecord = { onClip -> voiceRecorder.stopRecording().onSuccess(onClip) },
                                    onTogglePlayAudio = { clipId, b64 -> voicePlayer.togglePlayback(clipId, b64) },
                                    onPublishPost = { group, type, caption, title, artist, url, art, loc, editedB64, evId, evTitle, expMs ->
                                        viewModel.publishPost(space, group, type, caption, title, artist, url, art, loc, editedB64, evId, evTitle, expMs)
                                    },
                                    onEditPost = { postId, caption, loc ->
                                        viewModel.editPost(space.circle.id, postId, caption, loc)
                                    },
                                    onDeletePost = { postId -> viewModel.deletePost(space.circle.id, postId) },
                                    onPublishMoment = { type, caption, photoB64, audioB64, audioMs, title, artist, url, loc ->
                                        viewModel.publishMoment(space, type, caption, photoB64, audioB64, audioMs, title, artist, url, loc)
                                    },
                                    onEditMoment = { momentId, caption ->
                                        viewModel.editMomentCaption(space.circle.id, momentId, caption)
                                    },
                                    onDeleteMoment = { momentId -> viewModel.deleteMoment(space.circle.id, momentId) },
                                    onMarkMomentViewed = { moment -> viewModel.markMomentViewed(space.circle.id, moment) },
                                    onToggleMomentReaction = { moment, key -> viewModel.toggleMomentReaction(space.circle.id, moment, key) },
                                    onToggleReaction = { post, key -> viewModel.toggleReaction(space.circle.id, post, key) },
                                    onTogglePinPost = { post -> viewModel.togglePinPost(space, post.id) },
                                    onSharePostToThread = { thread, post -> viewModel.sharePostToThread(space, thread, post) },
                                    onOpenComments = { post -> viewModel.openComments(space.circle.id, post.id) },
                                    onCloseComments = { viewModel.closeComments() },
                                    onSubmitComment = { post, text, type, audioB64, audioMs ->
                                        viewModel.submitComment(space, post, text, type, audioB64, audioMs)
                                    },
                                    onDeleteComment = { post, commentId ->
                                        viewModel.deleteComment(space.circle.id, post, commentId)
                                    },
                                    onToggleCommentLike = { post, comment ->
                                        viewModel.toggleCommentLike(space.circle.id, post, comment)
                                    },
                                    onEditComment = { post, commentId, newText ->
                                        viewModel.editComment(space.circle.id, post, commentId, newText)
                                    },
                                    defaultPhotoFilter = settings.defaultPhotoFilter,
                                    showDecemberRecap = settings.showDecemberRecap,
                                    onOpenAnnualRecap = { showAnnualRecap = true },
                                    onOpenPlansTab = {
                                        plansInitialSection = PlansSection.CALENDAR
                                        currentTab = KithTab.PLANS
                                    },
                                    onOpenPlansSection = { section ->
                                        plansInitialSection = when (section) {
                                            "POLLS" -> PlansSection.POLLS
                                            "BUCKET" -> PlansSection.BUCKET
                                            "COUNTDOWNS" -> PlansSection.COUNTDOWNS
                                            else -> PlansSection.CALENDAR
                                        }
                                        currentTab = KithTab.PLANS
                                    },
                                    pendingLocalVideos = pendingLocalVideos,
                                    postLimit = postLimit,
                                    onLoadMorePosts = { viewModel.loadMorePosts() },
                                    onQueueLocalVideo = { uri, cap, loc, evId, evTitle, expMs ->
                                        viewModel.queueLocalVideoPost(context, space, uri, cap, loc, evId, evTitle, expMs)
                                    },
                                    onRetryPendingVideo = { localId ->
                                        viewModel.retryPendingVideo(context, space, localId)
                                    },
                                    onDiscardPendingVideo = { localId ->
                                        viewModel.discardPendingVideo(localId)
                                    },
                                    onStartDm = { friend ->
                                        viewModel.startDm(space, friend) { threadId ->
                                            activeChatThreadId = threadId
                                            currentTab = KithTab.CHATS
                                        }
                                    }
                                )
                            }

                            KithTab.CHATS -> {
                                ChatsScreen(
                                    space = space,
                                    currentUserId = currentUserId,
                                    activeThreadId = activeChatThreadId,
                                    messagesState = messagesState,
                                    weatherByKey = weatherByKey,
                                    isRecordingVoice = isRecordingVoice,
                                    playingClipId = playingClipId,
                                    voiceElapsedMs = voiceElapsedMs,
                                    voiceAmplitudes = voiceAmplitudes,
                                    voicePlaybackState = voicePlaybackState,
                                    isBusy = isBusy,
                                    onSelectThread = { thread ->
                                        activeChatThreadId = thread.id
                                        viewModel.openChatThread(space.circle.id, thread.id)
                                    },
                                    onCloseThread = {
                                        activeChatThreadId = null
                                        viewModel.closeChatThread()
                                    },
                                    onStartDm = { friend ->
                                        viewModel.startDm(space, friend) { threadId -> activeChatThreadId = threadId }
                                    },
                                    onCreateGroupChat = { title, desc, iconKey, coverB64, memberUids ->
                                        viewModel.createGroupChat(space, title, desc, iconKey, coverB64, memberUids) { threadId ->
                                            activeChatThreadId = threadId
                                        }
                                    },
                                    onUpdateGroup = { threadId, title, desc, iconKey, coverB64, memberUids ->
                                        viewModel.updateGroupThread(space, threadId, title, desc, iconKey, coverB64, memberUids)
                                    },
                                    onDeleteGroup = { threadId ->
                                        viewModel.deleteGroupThread(space, threadId) { activeChatThreadId = null }
                                    },
                                    onPrepareCoverPhoto = { uri, onReady ->
                                        viewModel.prepareAvatarPhoto(context, uri, onReady)
                                    },
                                    onStartVoiceRecord = { voiceRecorder.startRecording() },
                                    onStopVoiceRecord = { onClip -> voiceRecorder.stopRecording().onSuccess(onClip) },
                                    onCancelVoiceRecord = { voiceRecorder.cancelRecording() },
                                    onTogglePlayAudio = { clipId, b64 -> voicePlayer.togglePlayback(clipId, b64) },
                                    onSeekAudio = { clipId, b64, frac -> voicePlayer.seekTo(clipId, b64, frac) },
                                    onCycleAudioSpeed = { voicePlayer.cycleSpeed() },
                                    onSendPhotoMessage = { thread, uri, caption, replyTo ->
                                        viewModel.sendPhotoMessage(context, space, thread, uri, caption, replyTo)
                                    },
                                    onToggleMessageReaction = { thread, msg, key ->
                                        viewModel.toggleMessageReaction(space.circle.id, thread.id, msg, key)
                                    },
                                    onTogglePinMessage = { thread, msgId ->
                                        viewModel.togglePinMessage(space.circle.id, thread, msgId)
                                    },
                                    onEditMessage = { thread, msgId, newText ->
                                        viewModel.editMessage(space.circle.id, thread.id, msgId, newText)
                                    },
                                    onDeleteMessage = { thread, msgId ->
                                        viewModel.deleteMessage(space.circle.id, thread.id, msgId)
                                    },
                                    onOpenFriendProfile = { viewingFriend = it },
                                    onOpenPlansTab = {
                                        activeChatThreadId = null
                                        plansInitialSection = PlansSection.CALENDAR
                                        currentTab = KithTab.PLANS
                                    },
                                    onOpenMapTab = {
                                        activeChatThreadId = null
                                        currentTab = KithTab.MAP
                                    },
                                    onCreatePollInThread = { thread, q, opts, multi ->
                                        viewModel.createPoll(
                                            space = space,
                                            question = q,
                                            category = "General",
                                            options = opts,
                                            allowMultiple = multi,
                                            deadlineEpochMs = 0L,
                                            linkedThread = if (thread.isGroup()) thread else null
                                        )
                                    },
                                    onCreateEventFromMessage = { thread, msg ->
                                        val cleanTitle = msg.text.ifBlank { msg.attachmentTitle.orEmpty() }
                                            .trim()
                                            .take(48)
                                        pendingEventFromChat = com.example.data.PlanDraft(
                                            title = cleanTitle,
                                            description = "From chat message by ${msg.senderName}",
                                            linkedThreadId = if (thread.isGroup()) thread.id else null
                                        )
                                        activeChatThreadId = null
                                        plansInitialSection = PlansSection.CALENDAR
                                        currentTab = KithTab.PLANS
                                    },
                                    onSendFileMessage = { thread, uri, replyTo ->
                                        viewModel.sendFileMessage(context, space, thread, uri, replyTo)
                                    },
                                    onMarkThreadRead = { thread, readAtMs ->
                                        viewModel.markThreadRead(space.circle.id, thread, readAtMs)
                                    },
                                    onSetThreadTyping = { thread, typing ->
                                        viewModel.setThreadTyping(space.circle.id, thread, typing)
                                    },
                                    showReadReceipts = settings.showReadReceipts,
                                    showTypingIndicator = settings.showTypingIndicator,
                                    onSendMessage = { thread, text, type, title, sub, url, audioB64, audioMs, replyTo ->
                                        viewModel.sendChatMessage(
                                            space = space,
                                            thread = thread,
                                            text = text,
                                            messageType = type,
                                            attachmentTitle = title,
                                            attachmentSubtitle = sub,
                                            attachmentUrl = url,
                                            audioB64 = audioB64,
                                            audioDurationMs = audioMs,
                                            replyTo = replyTo
                                        )
                                    }
                                )
                            }

                            KithTab.MAP -> {
                                MapScreen(
                                    space = space,
                                    currentUserId = currentUserId,
                                    weatherByKey = weatherByKey,
                                    defaultGhostLocation = settings.defaultGhostLocation,
                                    isBusy = isBusy,
                                    defaultTravelMode = settings.defaultTravelMode,
                                    onCheckInGps = { note -> viewModel.checkInWithGps(context, space.circle.id, note) },
                                    onCheckInManual = { sharing, spot, note, lat, lng ->
                                        viewModel.checkInManualSpot(space.circle.id, sharing, spot, note, lat, lng)
                                    },
                                    onCreatePlace = { title, note, dish, cat, address, lat, lng, uri, group ->
                                        viewModel.createSharedPlace(context, space, title, note, dish, cat, address, lat, lng, uri, group)
                                    },
                                    onEditPlace = { placeId, title, note, dish, cat, address ->
                                        viewModel.editSharedPlace(space, placeId, title, note, dish, cat, address)
                                    },
                                    onDeletePlace = { placeId -> viewModel.deleteSharedPlace(space.circle.id, placeId) },
                                    onTogglePlaceUpvote = { place -> viewModel.togglePlaceUpvote(space.circle.id, place) },
                                    onSharePlaceToThread = { thread, place -> viewModel.sharePlaceToThread(space, thread, place) },
                                    onSyncPinToEvent = { ev -> viewModel.syncMyPinToEvent(space.circle.id, ev) },
                                    onOpenPlansTab = {
                                        plansInitialSection = PlansSection.CALENDAR
                                        currentTab = KithTab.PLANS
                                    },
                                    onOpenFriendProfile = { viewingFriend = it },
                                    onStartDm = { friend ->
                                        viewModel.startDm(space, friend) { threadId ->
                                            activeChatThreadId = threadId
                                            currentTab = KithTab.CHATS
                                        }
                                    }
                                )
                            }

                            KithTab.PLANS -> {
                                PlansScreen(
                                    space = space,
                                    currentUserId = currentUserId,
                                    weatherByKey = weatherByKey,
                                    busyBlocks = busyBlocks,
                                    personalCalendarEvents = personalCalendarEvents,
                                    showPersonalCalendar = settings.showPersonalCalendar,
                                    onSetShowPersonalCalendar = { viewModel.setShowPersonalCalendar(it) },
                                    isBusy = isBusy,
                                    initialSection = plansInitialSection,
                                    bucketPhotosState = bucketPhotosState,
                                    syncedProposalLocation = syncedProposalLocation,
                                    onResolveProposalGps = { viewModel.resolveGpsForProposal(context) },
                                    onClearProposalLocation = { viewModel.clearProposalLocation() },
                                    onCreateEvent = { group, title, desc, cat, status, dateMs, proposedDates, loc, lat, lng, checklist, recurrence, invited ->
                                        viewModel.createEvent(space, group, title, desc, cat, status, dateMs, proposedDates, loc, lat, lng, checklist, recurrence, invited)
                                    },
                                    onEditEvent = { eventId, title, desc, cat, loc, recurrence ->
                                        viewModel.editEvent(space.circle.id, eventId, title, desc, cat, loc, recurrence)
                                    },
                                    onDeleteEvent = { eventId -> viewModel.deleteEvent(space.circle.id, eventId) },
                                    onWrapUpEventMemory = { ev, note, uri, shareToFeed ->
                                        viewModel.wrapUpEventMemory(context, space, ev, note, uri, shareToFeed)
                                    },
                                    onToggleDateVote = { event, epochMs -> viewModel.toggleDateVote(space.circle.id, event, epochMs) },
                                    onAddProposedDate = { event, newEpochMs -> viewModel.addProposedDateOption(space.circle.id, event, newEpochMs) },
                                    onConfirmWinningDate = { event, winningEpochMs -> viewModel.confirmWinningDate(space.circle.id, event, winningEpochMs) },
                                    onSyncEventGps = { event -> viewModel.syncEventLocationWithGps(context, space.circle.id, event) },
                                    onSyncMyPinToEvent = { event -> viewModel.syncMyPinToEvent(space.circle.id, event) },
                                    onOpenOnCircleMap = { currentTab = KithTab.MAP },
                                    onShareEventToThread = { thread, event, dateSummary -> viewModel.shareEventToThread(space, thread, event, dateSummary) },
                                    onRsvp = { event, status -> viewModel.setRsvp(space.circle.id, event, status) },
                                    onUpdateChecklist = { event, items -> viewModel.updateChecklist(space.circle.id, event, items) },
                                    onCreatePoll = { q, cat, opts, multi, deadline, group -> viewModel.createPoll(space, q, cat, opts, multi, deadline, group) },
                                    onEditPoll = { pollId, q, cat -> viewModel.editPoll(space.circle.id, pollId, q, cat) },
                                    onDeletePoll = { pollId -> viewModel.deletePoll(space.circle.id, pollId) },
                                    onTogglePollVote = { poll, optIdx -> viewModel.togglePollVote(space.circle.id, poll, optIdx) },
                                    onSharePollToThread = { thread, poll -> viewModel.sharePollToThread(space, thread, poll) },
                                    onCreateBucketItem = { title, desc, key, loc, group -> viewModel.createBucketItem(space, title, desc, key, loc, group) },
                                    onEditBucketItem = { itemId, title, desc, key -> viewModel.editBucketItem(space.circle.id, itemId, title, desc, key) },
                                    onDeleteBucketItem = { itemId -> viewModel.deleteBucketItem(space.circle.id, itemId) },
                                    onToggleBucketVote = { item -> viewModel.toggleBucketVote(space.circle.id, item) },
                                    onCompleteBucketItemWithMemory = { item, note, uri, shareToFeed ->
                                        viewModel.completeBucketItemWithMemory(context, space, item, note, uri, shareToFeed)
                                    },
                                    onOpenBucketPhotos = { item -> viewModel.openBucketPhotos(space.circle.id, item.id) },
                                    onCloseBucketPhotos = { viewModel.closeBucketPhotos() },
                                    onAddBucketPhoto = { item, caption, uri -> viewModel.addBucketPhoto(context, space, item, caption, uri) },
                                    onCreateCountdown = { title, cat, targetMs, note, group -> viewModel.createCountdown(space, title, cat, targetMs, note, group) },
                                    onEditCountdown = { cdId, title, cat, note -> viewModel.editCountdown(space.circle.id, cdId, title, cat, note) },
                                    onDeleteCountdown = { cd -> viewModel.deleteCountdown(space.circle.id, cd.id) },
                                    defaultTravelMode = settings.defaultTravelMode,
                                    onUpdateEventExpenses = { ev, next, toast ->
                                        viewModel.updateEventExpenses(space.circle.id, ev.id, next, toast)
                                    },
                                    onSettleDebt = { bal ->
                                        viewModel.settleAllWithMember(space, bal.otherUid, bal.otherName)
                                    },
                                    onSendDebtReminder = { bal ->
                                        viewModel.sendDebtReminder(
                                            space = space,
                                            recipientUid = bal.otherUid,
                                            recipientName = bal.otherName,
                                            amountCents = kotlin.math.abs(bal.netCents)
                                        )
                                    },
                                    onSendExpenseReminder = { ev, recUid, recName, cents, expTitle ->
                                        viewModel.sendDebtReminder(
                                            space = space,
                                            recipientUid = recUid,
                                            recipientName = recName,
                                            amountCents = cents,
                                            eventId = ev.id,
                                            eventTitle = "$expTitle (${ev.title})"
                                        )
                                    },
                                    planDraft = remember(settings.planDraftRaw) { com.example.data.PlanDraft.decode(settings.planDraftRaw) },
                                    onSavePlanDraft = { viewModel.savePlanDraft(it) },
                                    onClearPlanDraft = { viewModel.clearPlanDraft() },
                                    customTemplates = remember(settings.customPlanTemplatesRaw) {
                                        com.example.data.ChecklistTemplate.decodeList(settings.customPlanTemplatesRaw)
                                    },
                                    onSaveCustomTemplate = { viewModel.saveCustomPlanTemplate(it) },
                                    onDeleteCustomTemplate = { viewModel.deleteCustomPlanTemplate(it) },
                                    onStartDm = { friend ->
                                        viewModel.startDm(space, friend) { threadId ->
                                            activeChatThreadId = threadId
                                            currentTab = KithTab.CHATS
                                        }
                                    },
                                    onAddEventCameraRollShot = { ev, caption, uri ->
                                        viewModel.addPhotoToCollection(
                                            context = context,
                                            space = space,
                                            albumTitle = ev.title.take(40),
                                            caption = caption,
                                            uri = uri,
                                            linkedEventId = ev.id
                                        )
                                    },
                                    onDeleteEventCameraRollShot = { photoId ->
                                        viewModel.deleteCollectionPhoto(space.circle.id, photoId)
                                    },
                                    prefillEventDraft = pendingEventFromChat,
                                    onConsumePrefillEventDraft = { pendingEventFromChat = null }
                                )
                            }
                        }
                    }
                }
            }
                }

                if (showFloatingNav) {
                    FloatingDarkNavBar(
                        items = navItems,
                        selected = currentTab,
                        onSelect = { tab ->
                            if (tab != KithTab.CHATS) {
                                activeChatThreadId = null
                                viewModel.closeChatThread()
                            }
                            currentTab = tab
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .onSizeChanged { size ->
                                val h = with(density) { size.height.toDp() }
                                if (h > 0.dp) measuredNavBarHeight = h
                            }
                    )
                }
            }
        }
    }

    viewingFriend?.let { friend ->
        val freshFriend = space.members.firstOrNull { it.userId == friend.userId } ?: friend
        FriendProfileSheet(
            member = freshFriend,
            space = space,
            currentUserId = currentUserId,
            onStartDm = { target ->
                viewModel.startDm(space, target) { threadId ->
                    activeChatThreadId = threadId
                    currentTab = KithTab.CHATS
                }
            },
            onDismiss = { viewingFriend = null }
        )
    }

    if (showProfileSheet) {
        ProfileSheet(
            space = space,
            currentUserId = currentUserId,
            customInterestsLibrary = settings.customInterests,
            customGenresLibrary = settings.customGenres,
            shareBatteryInitial = settings.shareBattery,
            resolvedSpotify = resolvedSpotify,
            isResolvingSpotify = isResolvingSpotify,
            isBusy = isBusy,
            onPrepareAvatarPhoto = { uri, onReady -> viewModel.prepareAvatarPhoto(context, uri, onReady) },
            onResolveSpotify = { url -> viewModel.resolveSpotifyLink(url) },
            autoSaveProfile = settings.autoSaveProfile,
            onSaveProfile = { name, handle, bio, iconKey, photoB64, interests, genres, artists, sProfile, sTitle, sArtist, sUrl, sArt, homeLabel, homeLat, homeLng, shareHome, shareBattery, tracks, bMonth, bDay, quiet ->
                viewModel.updateProfileAndMusic(
                    space = space,
                    displayName = name,
                    handle = handle,
                    bio = bio,
                    avatarEmoji = iconKey,
                    avatarPhotoB64 = photoB64,
                    interests = interests,
                    musicGenres = genres,
                    topArtists = artists,
                    spotifyProfileUrl = sProfile,
                    nowSpinningTitle = sTitle,
                    nowSpinningArtist = sArtist,
                    nowSpinningUrl = sUrl,
                    nowSpinningArtUrl = sArt,
                    homeAddressLabel = homeLabel,
                    homeLat = homeLat,
                    homeLng = homeLng,
                    shareHomeAddress = shareHome,
                    shareBattery = shareBattery,
                    spinningTracks = tracks,
                    birthdayMonth = bMonth,
                    birthdayDay = bDay,
                    updateBirthday = true,
                    quiet = quiet
                )
            },
            onTogglePinPost = { postId -> viewModel.togglePinPost(space, postId) },
            onAddCollectionPhoto = { album, caption, uri -> viewModel.addPhotoToCollection(context, space, album, caption, uri) },
            onDeleteCollectionPhoto = { photoId -> viewModel.deleteCollectionPhoto(space.circle.id, photoId) },
            onToggleFree = {
                val amFree = space.currentMember?.isFreeNow() == true
                showProfileSheet = false
                if (amFree) viewModel.toggleFreeStatus(space, false)
                else showTopBarFreeSheet = true
            },
            onOpenSettings = {
                showProfileSheet = false
                showSettingsSheet = true
            },
            onDismiss = {
                viewModel.clearResolvedSpotify()
                showProfileSheet = false
            }
        )
    }

    if (showGlobalSearch) {
        com.example.ui.components.KithGlobalSearchSheet(
            space = space,
            onOpenFeed = { currentTab = KithTab.FEED },
            onOpenChatThread = { threadId ->
                activeChatThreadId = threadId
                viewModel.openChatThread(space.circle.id, threadId)
                currentTab = KithTab.CHATS
            },
            onOpenPlansSection = { section ->
                plansInitialSection = when (section) {
                    "POLLS" -> PlansSection.POLLS
                    "BUCKET" -> PlansSection.BUCKET
                    "COUNTDOWNS" -> PlansSection.COUNTDOWNS
                    "DEBTS" -> PlansSection.DEBTS
                    else -> PlansSection.CALENDAR
                }
                currentTab = KithTab.PLANS
            },
            onOpenFriend = { friend -> viewingFriend = friend },
            onDismiss = { showGlobalSearch = false }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            space = space,
            currentUserId = currentUserId,
            settings = settings,
            isBusy = isBusy,
            initialExpandCircle = openSettingsToCircle,
            onSetThemeId = { viewModel.setThemeId(it) },
            onSetNavBarStyle = { viewModel.setNavBarStyle(it) },
            onSetShareBattery = { viewModel.setShareBattery(space.circle.id, it) },
            onSetDefaultGhostLocation = { viewModel.setDefaultGhostLocation(it) },
            onSetShowCalendarBusy = { viewModel.setShowCalendarBusy(it) },
            onSetShowPersonalCalendar = { viewModel.setShowPersonalCalendar(it) },
            onSetShareNowSpinning = { viewModel.setShareNowSpinning(it) },
            onSetMediaDataSaver = { viewModel.setMediaDataSaver(it) },
            onSetShowReadReceipts = { viewModel.setShowReadReceipts(it) },
            onSetShowTypingIndicator = { viewModel.setShowTypingIndicator(it) },
            onSetDefaultPhotoFilter = { viewModel.setDefaultPhotoFilter(it) },
            onSetDefaultTravelMode = { viewModel.setDefaultTravelMode(it) },
            onSetHapticsEnabled = { viewModel.setHapticsEnabled(it) },
            onSetAutoSaveProfile = { viewModel.setAutoSaveProfile(it) },
            onResyncPushNotifications = { viewModel.resyncPushNotifications() },
            onClearPlanDraft = { viewModel.clearPlanDraft() },
            onSetShowDecemberRecap = { viewModel.setShowDecemberRecap(it) },
            onOpenAnnualRecap = { showAnnualRecap = true },
            onRestartOnboarding = { viewModel.restartOnboarding(space.circle.id) },
            onShowMessage = { viewModel.reportActionMessage(it) },
            onSetNotificationToggle = { cat, enabled -> viewModel.setNotificationToggle(cat, enabled) },
            onSaveHomeSettings = { label, lat, lng, shareHome ->
                val me = space.currentMember
                viewModel.updateProfileAndMusic(
                    space = space,
                    displayName = me?.displayName ?: space.userAccount.displayName,
                    handle = me?.handle ?: space.userAccount.handle,
                    bio = me?.bio ?: space.userAccount.bio,
                    avatarEmoji = me?.avatarEmoji ?: space.userAccount.avatarEmoji,
                    avatarPhotoB64 = me?.avatarPhotoB64 ?: space.userAccount.avatarPhotoB64,
                    interests = me?.interests ?: space.userAccount.interests,
                    musicGenres = me?.musicGenres ?: space.userAccount.musicGenres,
                    topArtists = me?.topArtists ?: space.userAccount.topArtists,
                    spotifyProfileUrl = space.userAccount.spotifyProfileUrl,
                    nowSpinningTitle = me?.nowSpinningTitle,
                    nowSpinningArtist = me?.nowSpinningArtist,
                    nowSpinningUrl = me?.nowSpinningUrl,
                    nowSpinningArtUrl = me?.nowSpinningArtUrl,
                    homeAddressLabel = label,
                    homeLat = lat,
                    homeLng = lng,
                    shareHomeAddress = shareHome,
                    shareBattery = settings.shareBattery
                )
            },
            onPrepareCoverPhoto = { uri, onReady -> viewModel.prepareAvatarPhoto(context, uri, onReady) },
            onUpdateCircleIdentity = { name, desc, coverB64 ->
                viewModel.updateCircleIdentity(space, name, desc, coverB64)
            },
            onToggleCircleAdmin = { targetUid, makeAdmin ->
                viewModel.toggleCircleAdmin(space, targetUid, makeAdmin)
            },
            onRemoveCircleMember = { targetUid ->
                viewModel.removeCircleMember(space, targetUid)
            },
            onGenerateInviteCode = { onCreated -> viewModel.generateFreshInviteCode(space, onCreated) },
            onDeleteCircle = {
                viewModel.deleteCircle(
                    space = space,
                    allCircleIds = userCircles.map { it.id }.ifEmpty { listOf(space.circle.id) }
                )
            },
            onOpenFriendProfile = { viewingFriend = it },
            onOpenCircleManager = { showCircleSwitcher = true },
            onSignOut = onSignOut,
            onDismiss = {
                showSettingsSheet = false
                openSettingsToCircle = false
            }
        )
    }

    if (showCircleSwitcher) {
        CircleSwitcherSheet(
            circles = userCircles.ifEmpty { listOf(space.circle) },
            activeCircleId = space.circle.id,
            onSelectCircle = { circle ->
                activeChatThreadId = null
                viewModel.switchCircle(circle.id)
            },
            onOpenCircleSettings = {
                openSettingsToCircle = true
                showSettingsSheet = true
            },
            onAddAnotherCircle = { showAddCircleFlow = true },
            onDismiss = { showCircleSwitcher = false }
        )
    }

    if (showTopBarFreeSheet) {
        FreePingSheet(
            onConfirm = { note, hours ->
                viewModel.toggleFreeStatus(space, true, note, hours)
                showTopBarFreeSheet = false
            },
            onDismiss = { showTopBarFreeSheet = false }
        )
    }

    if (showAnnualRecap) {
        val recapStats = remember(space) { com.example.data.AnnualRecapHelper.computeAnnualRecap(space) }
        val shareTargetThread = remember(space.groupThreads, space.threads) {
            space.groupThreads.firstOrNull() ?: space.threads.firstOrNull()
        }
        com.example.ui.components.AnnualRecapSheet(
            stats = recapStats,
            onShareToChat = shareTargetThread?.let { target ->
                { summaryText ->
                    viewModel.sendChatMessage(
                        space = space,
                        thread = target,
                        text = summaryText,
                        messageType = com.example.data.model.ChatMessageType.TEXT
                    )
                    viewModel.reportActionMessage("Posted recap to ${target.title}")
                }
            },
            onDismiss = { showAnnualRecap = false }
        )
    }
}
