package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Diversity2
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Diversity2
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.KithNotificationHelper
import com.example.data.KithPlanningRepository
import com.example.data.KithRepository
import com.example.data.KithUserSettings
import com.example.data.NotificationCategory
import com.example.data.SettingsPreferences
import com.example.data.VoicePlayerManager
import com.example.data.VoiceRecorderManager
import com.example.ui.CircleSpaceData
import com.example.ui.GateState
import com.example.ui.KithViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.CircleGateScreen
import com.example.ui.auth.signOut
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.KithEmptyState
import com.example.ui.components.KithLoadingState
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.CircleSwitcherSheet
import com.example.ui.screens.ClubsScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.NotificationsSheet
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.PlansSection
import com.example.ui.screens.ProfileSheet
import com.example.ui.screens.SettingsSheet
import com.example.ui.theme.KithTheme
import com.example.ui.theme.LocalKithReducedMotion
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class KithTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    FEED("Feed", Icons.Filled.PhotoLibrary, Icons.Outlined.PhotoLibrary, "nav_feed"),
    CLUBS("Clubs", Icons.Filled.Diversity2, Icons.Outlined.Diversity2, "nav_clubs"),
    CHATS("Chats", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_chats"),
    MAP("Map", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_map"),
    PLANS("Plans", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_plans")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val settingsPreferences = remember(context) { SettingsPreferences(context.applicationContext) }
            val settings by settingsPreferences.settingsFlow.collectAsStateWithLifecycle(initialValue = KithUserSettings())

            KithTheme(settings = settings) {
                AppContent(
                    settingsPreferences = settingsPreferences,
                    settings = settings
                )
            }
        }
    }
}

@Composable
fun AppContent(
    settingsPreferences: SettingsPreferences,
    settings: KithUserSettings
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            KithAuthenticatedRoot(
                currentUserId = uid,
                settingsPreferences = settingsPreferences,
                settings = settings
            )
        }
    }
}

@Composable
private fun KithAuthenticatedRoot(
    currentUserId: String,
    settingsPreferences: SettingsPreferences,
    settings: KithUserSettings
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
                    currentUserId = currentUserId
                )
            }
        }
    )

    val gateState by viewModel.gateState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val gateError by viewModel.gateError.collectAsStateWithLifecycle()

    when (val state = gateState) {
        is GateState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                KithLoadingState(message = "Opening your private circle…")
            }
        }

        is GateState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                KithEmptyState(
                    icon = Icons.Rounded.CloudOff,
                    title = "Could not load your circle",
                    subtitle = state.message,
                    actionLabel = "Sign Out",
                    onAction = { signOut(credentialManager, scope) },
                    modifier = Modifier.widthIn(max = 420.dp)
                )
            }
        }

        is GateState.NeedsCircle -> {
            CircleGateScreen(
                isBusy = isBusy,
                errorMessage = gateError,
                isAddingAdditionalCircle = false,
                onJoinWithInvite = { code, name, handle, iconKey, genres, artists ->
                    viewModel.joinWithInvite(code, name, handle, iconKey, genres, artists)
                },
                onCreateCircle = { cName, cDesc, name, handle, iconKey, genres, artists, seedClubs ->
                    viewModel.createCircle(cName, cDesc, name, handle, iconKey, genres, artists, seedClubs)
                },
                onBackOrSignOut = { signOut(credentialManager, scope) }
            )
        }

        is GateState.Active -> {
            KithMainShell(
                space = state.space,
                settings = settings,
                currentUserId = currentUserId,
                viewModel = viewModel,
                onSignOut = { signOut(credentialManager, scope) }
            )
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
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val userCircles by viewModel.userCircles.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val bucketPhotosState by viewModel.bucketPhotosState.collectAsStateWithLifecycle()
    val compressedMedia by viewModel.compressedMedia.collectAsStateWithLifecycle()
    val isCompressingMedia by viewModel.isCompressingMedia.collectAsStateWithLifecycle()
    val resolvedSpotify by viewModel.resolvedSpotifyTrack.collectAsStateWithLifecycle()
    val isResolvingSpotify by viewModel.isResolvingSpotify.collectAsStateWithLifecycle()
    val syncedProposalLocation by viewModel.syncedProposalLocation.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val gateError by viewModel.gateError.collectAsStateWithLifecycle()

    val voiceRecorder = remember(context) { VoiceRecorderManager(context.applicationContext) }
    val voicePlayer = remember(context) { VoicePlayerManager(context.applicationContext) }
    val isRecordingVoice by voiceRecorder.isRecording.collectAsStateWithLifecycle()
    val playingClipId by voicePlayer.playingClipId.collectAsStateWithLifecycle()

    DisposableEffect(voiceRecorder, voicePlayer) {
        onDispose {
            voiceRecorder.cancelRecording()
            voicePlayer.stop()
        }
    }

    var currentTab by remember { mutableStateOf(KithTab.FEED) }
    var plansInitialSection by remember { mutableStateOf(PlansSection.CALENDAR) }
    var selectedClubFilterId by remember { mutableStateOf<String?>(null) }
    var activeChatThreadId by remember { mutableStateOf<String?>(null) }

    var showProfileSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showCircleSwitcher by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showAddCircleFlow by remember { mutableStateOf(false) }

    val activityItems = remember(space) { viewModel.activityNotifications(space) }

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
            onJoinWithInvite = { code, name, handle, iconKey, genres, artists ->
                viewModel.joinWithInvite(
                    code = code,
                    displayName = name.ifBlank { me?.displayName ?: space.userAccount.displayName },
                    handle = handle.ifBlank { me?.handle ?: space.userAccount.handle },
                    emoji = me?.avatarEmoji ?: iconKey,
                    genres = genres.ifEmpty { me?.musicGenres ?: space.userAccount.musicGenres },
                    artists = artists.ifEmpty { me?.topArtists ?: space.userAccount.topArtists },
                    onSuccess = { showAddCircleFlow = false }
                )
            },
            onCreateCircle = { cName, cDesc, name, handle, iconKey, genres, artists, seedClubs ->
                viewModel.createCircle(
                    circleName = cName,
                    circleDesc = cDesc,
                    displayName = name.ifBlank { me?.displayName ?: space.userAccount.displayName },
                    handle = handle.ifBlank { me?.handle ?: space.userAccount.handle },
                    emoji = me?.avatarEmoji ?: iconKey,
                    genres = genres.ifEmpty { me?.musicGenres ?: space.userAccount.musicGenres },
                    artists = artists.ifEmpty { me?.topArtists ?: space.userAccount.topArtists },
                    seedStarterClubs = seedClubs,
                    onSuccess = { showAddCircleFlow = false }
                )
            },
            onBackOrSignOut = { showAddCircleFlow = false }
        )
        return
    }

    if (currentTab != KithTab.FEED && activeChatThreadId == null) {
        BackHandler { currentTab = KithTab.FEED }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Surface(
                                onClick = { showCircleSwitcher = true },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    0.8.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.testTag("circle_switcher_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = space.circle.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = "${space.members.size}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandMore,
                                        contentDescription = "Switch friend circle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showNotificationsSheet = true },
                                modifier = Modifier.testTag("notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (activityItems.isNotEmpty()) {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ) {
                                                Text(activityItems.size.coerceAtMost(9).toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = "Circle notifications"
                                    )
                                }
                            }

                            IconButton(
                                onClick = { showSettingsSheet = true },
                                modifier = Modifier.testTag("settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Settings and themes"
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(48.dp)
                                    .clickable { showProfileSheet = true }
                                    .testTag("profile_avatar_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                FriendAvatarBubble(
                                    iconKey = space.currentMember?.avatarEmoji ?: space.userAccount.avatarEmoji,
                                    photoB64 = space.currentMember?.avatarPhotoB64 ?: space.userAccount.avatarPhotoB64,
                                    size = 36.dp,
                                    highlightRing = !space.currentMember?.nowSpinningTitle.isNullOrBlank()
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                }
            },
            bottomBar = {
                if (!isWide) {
                    Column {
                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 0.dp
                        ) {
                            val navItemColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            KithTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    colors = navItemColors,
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
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        val railColors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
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
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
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
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                    ) { activeTab ->
                        when (activeTab) {
                            KithTab.FEED -> {
                                FeedScreen(
                                    space = space,
                                    currentUserId = currentUserId,
                                    commentsState = commentsState,
                                    compressedMedia = compressedMedia,
                                    isCompressingMedia = isCompressingMedia,
                                    resolvedSpotify = resolvedSpotify,
                                    isResolvingSpotify = isResolvingSpotify,
                                    isRecordingVoice = isRecordingVoice,
                                    playingClipId = playingClipId,
                                    isBusy = isBusy,
                                    showOverviewStrip = settings.startOnOverview,
                                    cardDensity = settings.cardDensity,
                                    selectedClubFilterId = selectedClubFilterId,
                                    onSelectClubFilter = { selectedClubFilterId = it },
                                    onPickPhoto = { uri -> viewModel.compressSelectedPhoto(context, uri) },
                                    onPickVideo = { uri -> viewModel.compressSelectedVideo(context, uri) },
                                    onClearMedia = { viewModel.clearCompressedMedia() },
                                    onResolveSpotify = { url -> viewModel.resolveSpotifyLink(url) },
                                    onClearSpotify = { viewModel.clearResolvedSpotify() },
                                    onStartVoiceRecord = { voiceRecorder.startRecording() },
                                    onStopVoiceRecord = { onClip ->
                                        voiceRecorder.stopRecording().onSuccess(onClip)
                                    },
                                    onTogglePlayAudio = { clipId, b64 ->
                                        voicePlayer.togglePlayback(clipId, b64)
                                    },
                                    onPublishPost = { club, type, caption, title, artist, url, art, loc, joke, sticker, quoted ->
                                        viewModel.publishPost(
                                            space = space,
                                            club = club,
                                            mediaType = type,
                                            caption = caption,
                                            trackTitle = title,
                                            trackArtist = artist,
                                            spotifyUrl = url,
                                            trackArtUrl = art,
                                            locationLabel = loc,
                                            insideJokeTag = joke,
                                            stickerKey = sticker,
                                            quotedPost = quoted
                                        )
                                    },
                                    onPublishMoment = { type, caption, photoB64, audioB64, audioMs, title, artist, url, loc ->
                                        viewModel.publishMoment(
                                            space = space,
                                            mediaType = type,
                                            caption = caption,
                                            mediaPreviewB64 = photoB64,
                                            audioB64 = audioB64,
                                            audioDurationMs = audioMs,
                                            trackTitle = title,
                                            trackArtist = artist,
                                            spotifyUrl = url,
                                            locationLabel = loc
                                        )
                                    },
                                    onMarkMomentViewed = { moment ->
                                        viewModel.markMomentViewed(space.circle.id, moment)
                                    },
                                    onToggleMomentReaction = { moment, key ->
                                        viewModel.toggleMomentReaction(space.circle.id, moment, key)
                                    },
                                    onToggleReaction = { post, key ->
                                        viewModel.toggleReaction(space.circle.id, post, key)
                                    },
                                    onTogglePinPost = { post ->
                                        viewModel.togglePinPost(space, post.id)
                                    },
                                    onSharePostToThread = { thread, post ->
                                        viewModel.sharePostToThread(space, thread, post)
                                    },
                                    onOpenComments = { post ->
                                        viewModel.openComments(space.circle.id, post.id)
                                    },
                                    onCloseComments = { viewModel.closeComments() },
                                    onSubmitComment = { post, text, type, sticker, audioB64, audioMs ->
                                        viewModel.submitComment(space, post, text, type, sticker, audioB64, audioMs)
                                    },
                                    onOpenPlansTab = {
                                        plansInitialSection = PlansSection.POLLS
                                        currentTab = KithTab.PLANS
                                    }
                                )
                            }

                            KithTab.CLUBS -> {
                                ClubsScreen(
                                    space = space,
                                    currentUserId = currentUserId,
                                    isBusy = isBusy,
                                    onCreateClub = { name, desc, iconKey, coverKey, memberUids ->
                                        viewModel.createClub(
                                            space = space,
                                            name = name,
                                            description = desc,
                                            iconKey = iconKey,
                                            coverKey = coverKey,
                                            accentHex = "#2E5C49",
                                            selectedMemberUids = memberUids
                                        )
                                    },
                                    onOpenClubFeed = { club ->
                                        selectedClubFilterId = club.id
                                        currentTab = KithTab.FEED
                                    },
                                    onOpenClubChat = { club ->
                                        val thread = space.threads.firstOrNull { it.clubId == club.id }
                                        if (thread != null) {
                                            activeChatThreadId = thread.id
                                            viewModel.openChatThread(space.circle.id, thread.id)
                                        }
                                        currentTab = KithTab.CHATS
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
                                    isRecordingVoice = isRecordingVoice,
                                    playingClipId = playingClipId,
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
                                        viewModel.startDm(space, friend) { threadId ->
                                            activeChatThreadId = threadId
                                        }
                                    },
                                    onCreateGroupChat = { title, iconKey, memberUids ->
                                        viewModel.createGroupChat(space, title, iconKey, memberUids) { threadId ->
                                            activeChatThreadId = threadId
                                        }
                                    },
                                    onStartVoiceRecord = { voiceRecorder.startRecording() },
                                    onStopVoiceRecord = { onClip ->
                                        voiceRecorder.stopRecording().onSuccess(onClip)
                                    },
                                    onTogglePlayAudio = { clipId, b64 ->
                                        voicePlayer.togglePlayback(clipId, b64)
                                    },
                                    onSendPhotoMessage = { thread, uri, caption, replyTo ->
                                        viewModel.sendPhotoMessage(context, space, thread, uri, caption, replyTo)
                                    },
                                    onToggleMessageReaction = { thread, msg, key ->
                                        viewModel.toggleMessageReaction(space.circle.id, thread.id, msg, key)
                                    },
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
                                    defaultGhostLocation = settings.defaultGhostLocation,
                                    isBusy = isBusy,
                                    onCheckInGps = { note ->
                                        viewModel.checkInWithGps(context, space.circle.id, note)
                                    },
                                    onCheckInManual = { sharing, spot, note, lat, lng ->
                                        viewModel.checkInManualSpot(space.circle.id, sharing, spot, note, lat, lng)
                                    },
                                    onCreatePlace = { title, note, cat, address, lat, lng, uri ->
                                        viewModel.createSharedPlace(context, space, title, note, cat, address, lat, lng, uri)
                                    },
                                    onTogglePlaceUpvote = { place ->
                                        viewModel.togglePlaceUpvote(space.circle.id, place)
                                    },
                                    onSharePlaceToThread = { thread, place ->
                                        viewModel.sharePlaceToThread(space, thread, place)
                                    },
                                    onSyncPinToEvent = { ev ->
                                        viewModel.syncMyPinToEvent(space.circle.id, ev)
                                    },
                                    onOpenPlansTab = {
                                        plansInitialSection = PlansSection.CALENDAR
                                        currentTab = KithTab.PLANS
                                    },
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
                                    isBusy = isBusy,
                                    initialSection = plansInitialSection,
                                    bucketPhotosState = bucketPhotosState,
                                    syncedProposalLocation = syncedProposalLocation,
                                    onResolveProposalGps = { viewModel.resolveGpsForProposal(context) },
                                    onClearProposalLocation = { viewModel.clearProposalLocation() },
                                    onCreateEvent = { club, title, desc, cat, status, dateMs, proposedDates, loc, lat, lng, checklist ->
                                        viewModel.createEvent(space, club, title, desc, cat, status, dateMs, proposedDates, loc, lat, lng, checklist)
                                    },
                                    onToggleDateVote = { event, epochMs ->
                                        viewModel.toggleDateVote(space.circle.id, event, epochMs)
                                    },
                                    onAddProposedDate = { event, newEpochMs ->
                                        viewModel.addProposedDateOption(space.circle.id, event, newEpochMs)
                                    },
                                    onConfirmWinningDate = { event, winningEpochMs ->
                                        viewModel.confirmWinningDate(space.circle.id, event, winningEpochMs)
                                    },
                                    onSyncEventGps = { event ->
                                        viewModel.syncEventLocationWithGps(context, space.circle.id, event)
                                    },
                                    onSyncMyPinToEvent = { event ->
                                        viewModel.syncMyPinToEvent(space.circle.id, event)
                                    },
                                    onOpenOnCircleMap = { currentTab = KithTab.MAP },
                                    onShareEventToThread = { thread, event, dateSummary ->
                                        viewModel.shareEventToThread(space, thread, event, dateSummary)
                                    },
                                    onRsvp = { event, status ->
                                        viewModel.setRsvp(space.circle.id, event, status)
                                    },
                                    onUpdateChecklist = { event, items ->
                                        viewModel.updateChecklist(space.circle.id, event, items)
                                    },
                                    onCreatePoll = { q, cat, opts, multi, deadline ->
                                        viewModel.createPoll(space, q, cat, opts, multi, deadline)
                                    },
                                    onTogglePollVote = { poll, optIdx ->
                                        viewModel.togglePollVote(space.circle.id, poll, optIdx)
                                    },
                                    onSharePollToThread = { thread, poll ->
                                        viewModel.sharePollToThread(space, thread, poll)
                                    },
                                    onCreateBucketItem = { title, desc, key ->
                                        viewModel.createBucketItem(space, title, desc, key)
                                    },
                                    onToggleBucketVote = { item ->
                                        viewModel.toggleBucketVote(space.circle.id, item)
                                    },
                                    onCompleteBucketItem = { item, note, uri ->
                                        viewModel.completeBucketItem(context, space, item, note, uri)
                                    },
                                    onOpenBucketPhotos = { item ->
                                        viewModel.openBucketPhotos(space.circle.id, item.id)
                                    },
                                    onCloseBucketPhotos = { viewModel.closeBucketPhotos() },
                                    onAddBucketPhoto = { item, caption, uri ->
                                        viewModel.addBucketPhoto(context, space, item, caption, uri)
                                    },
                                    onCreateCountdown = { title, cat, targetMs, note ->
                                        viewModel.createCountdown(space, title, cat, targetMs, note)
                                    },
                                    onDeleteCountdown = { cd ->
                                        viewModel.deleteCountdown(space.circle.id, cd.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProfileSheet) {
        ProfileSheet(
            space = space,
            currentUserId = currentUserId,
            resolvedSpotify = resolvedSpotify,
            isResolvingSpotify = isResolvingSpotify,
            isBusy = isBusy,
            onPrepareAvatarPhoto = { uri, onReady ->
                viewModel.prepareAvatarPhoto(context, uri, onReady)
            },
            onResolveSpotify = { url -> viewModel.resolveSpotifyLink(url) },
            onSaveProfile = { name, handle, bio, iconKey, photoB64, interests, genres, artists, sProfile, sTitle, sArtist, sUrl, sArt ->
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
                    nowSpinningArtUrl = sArt
                )
            },
            onTogglePinPost = { postId -> viewModel.togglePinPost(space, postId) },
            onAddCollectionPhoto = { album, caption, uri ->
                viewModel.addPhotoToCollection(context, space, album, caption, uri)
            },
            onDeleteCollectionPhoto = { photoId ->
                viewModel.deleteCollectionPhoto(space.circle.id, photoId)
            },
            onGenerateInviteCode = { onCreated ->
                viewModel.generateFreshInviteCode(space, onCreated)
            },
            onDismiss = {
                viewModel.clearResolvedSpotify()
                showProfileSheet = false
            }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = settings,
            onSetThemePreset = { viewModel.setThemePreset(it) },
            onSetAppearanceMode = { viewModel.setAppearanceMode(it) },
            onSetCornerStyle = { viewModel.setCornerStyle(it) },
            onSetCardDensity = { viewModel.setCardDensity(it) },
            onSetMediaQuality = { viewModel.setMediaQuality(it) },
            onSetStartOnOverview = { viewModel.setStartOnOverview(it) },
            onSetDefaultGhostLocation = { viewModel.setDefaultGhostLocation(it) },
            onSetNotificationToggle = { cat, enabled -> viewModel.setNotificationToggle(cat, enabled) },
            onOpenCircleManager = { showCircleSwitcher = true },
            onSignOut = onSignOut,
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showCircleSwitcher) {
        CircleSwitcherSheet(
            circles = userCircles.ifEmpty { listOf(space.circle) },
            activeCircleId = space.circle.id,
            onSelectCircle = { circle ->
                activeChatThreadId = null
                selectedClubFilterId = null
                viewModel.switchCircle(circle.id)
            },
            onAddAnotherCircle = { showAddCircleFlow = true },
            onDismiss = { showCircleSwitcher = false }
        )
    }

    if (showNotificationsSheet) {
        NotificationsSheet(
            items = activityItems,
            onSelectCategory = { category ->
                when (category) {
                    NotificationCategory.MESSAGES -> currentTab = KithTab.CHATS
                    NotificationCategory.MOMENTS -> currentTab = KithTab.FEED
                    NotificationCategory.POLLS -> {
                        plansInitialSection = PlansSection.POLLS
                        currentTab = KithTab.PLANS
                    }
                    NotificationCategory.EVENTS_COUNTDOWNS -> {
                        plansInitialSection = PlansSection.COUNTDOWNS
                        currentTab = KithTab.PLANS
                    }
                    NotificationCategory.BUCKET_LIST -> {
                        plansInitialSection = PlansSection.BUCKET
                        currentTab = KithTab.PLANS
                    }
                }
            },
            onOpenSettings = { showSettingsSheet = true },
            onDismiss = { showNotificationsSheet = false }
        )
    }
}
