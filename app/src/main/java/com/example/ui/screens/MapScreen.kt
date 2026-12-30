package com.example.ui.screens

import androidx.compose.foundation.layout.navigationBarsPadding

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.DeviceContextHelper
import com.example.data.TravelTimeHelper
import com.example.data.WeatherForecast
import com.example.data.model.ChatThread
import com.example.data.model.CheckInHistoryEntry
import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import com.example.data.model.CirclePlace
import com.example.data.model.EventStatus
import com.example.data.model.PlaceCategory
import com.example.ui.CircleSpaceData
import com.example.ui.components.Base64Photo
import com.example.ui.components.BatteryBadgePill
import com.example.ui.components.CropAspectPreset
import com.example.ui.components.FreeStatusPill
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.KithNoticeBus
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.KithSurfaceCard
import com.example.ui.components.KithTextField
import com.example.ui.components.KithTonalPill
import com.example.ui.components.LocationSearchField
import com.example.ui.components.PhotoCropDialog
import com.example.ui.components.WeatherBadgePill
import com.example.ui.components.formatEventDateTime
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons
import com.example.ui.theme.LocalKithBottomNavPadding
import com.example.ui.theme.LocalKithExtendedColors
import com.example.ui.theme.LocalKithReducedMotion
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File
import java.util.Locale

private enum class MapFilter(
    val label: String,
    val placeCategory: PlaceCategory? = null
) {
    ALL("All"),
    FREE("Free now"),
    FRIENDS("Friends"),
    HOMES("Homes"),
    SAVED("Saved", PlaceCategory.FAVORITE),
    FOOD("Food", PlaceCategory.RESTAURANT),
    VENUES("Venues", PlaceCategory.VENUE),
    TRIPS("Trips", PlaceCategory.HOLIDAY),
    WISHLIST("Wishlist", PlaceCategory.WISHLIST),
    PLANS("Plans")
}

private fun MapFilter.icon(): ImageVector = when (this) {
    MapFilter.ALL -> Icons.Rounded.Explore
    MapFilter.FREE -> Icons.Rounded.Bolt
    MapFilter.FRIENDS -> Icons.Rounded.People
    MapFilter.HOMES -> Icons.Rounded.Home
    MapFilter.PLANS -> Icons.Rounded.CalendarMonth
    else -> KithIcons.placeIcon(placeCategory?.name ?: "FAVORITE")
}

private sealed interface MapSearchEntry {
    val key: String
    val title: String
    val subtitle: String
    val latitude: Double?
    val longitude: Double?

    data class FriendEntry(val member: CircleMember, override val subtitle: String) : MapSearchEntry {
        override val key = "s_friend_${member.userId}"
        override val title = member.displayName
        override val latitude = member.latitude
        override val longitude = member.longitude
    }

    data class HomeEntry(val member: CircleMember) : MapSearchEntry {
        override val key = "s_home_${member.userId}"
        override val title = "${member.displayName}'s home"
        override val subtitle = member.homeAddressLabel.orEmpty()
        override val latitude = member.homeLat
        override val longitude = member.homeLng
    }

    data class PlaceEntry(val place: CirclePlace) : MapSearchEntry {
        override val key = "s_place_${place.id}"
        override val title = place.title
        override val subtitle = "${place.categoryEnum().label} · ${place.addressLabel}"
        override val latitude = place.latitude
        override val longitude = place.longitude
    }

    data class EventEntry(val event: CircleEvent) : MapSearchEntry {
        override val key = "s_event_${event.id}"
        override val title = event.title
        override val subtitle = if (event.statusEnum() == EventStatus.PROPOSED) {
            "Voting open · ${event.locationName}"
        } else {
            "${formatEventDateTime(event.eventDateEpochMs)} · ${event.locationName}"
        }
        override val latitude = event.latitude
        override val longitude = event.longitude
    }
}

private fun fitMapToPoints(mapView: MapView, points: List<GeoPoint>, fallback: GeoPoint) {
    val valid = points.filter { it.latitude.isFinite() && it.longitude.isFinite() && (it.latitude != 0.0 || it.longitude != 0.0) }
    when {
        valid.isEmpty() -> {
            mapView.controller.animateTo(fallback)
            mapView.controller.setZoom(13.2)
        }
        valid.size == 1 -> {
            mapView.controller.animateTo(valid.first())
            mapView.controller.setZoom(14.8)
        }
        else -> {
            runCatching {
                val box = BoundingBox.fromGeoPointsSafe(valid)
                val latSpan = (box.latNorth - box.latSouth)
                val lonSpan = (box.lonEast - box.lonWest)
                // If all pins are clustered in the same town/street, zoom right in cleanly
                if (latSpan < 0.008 && lonSpan < 0.008) {
                    mapView.controller.animateTo(box.centerWithDateLine)
                    mapView.controller.setZoom(14.6)
                    return@runCatching
                }
                val safeLatSpan = latSpan.coerceAtLeast(0.01)
                val safeLonSpan = lonSpan.coerceAtLeast(0.01)
                val padded = BoundingBox(
                    (box.latNorth + safeLatSpan * 0.28).coerceAtMost(85.0),
                    (box.lonEast + safeLonSpan * 0.28).coerceAtMost(180.0),
                    (box.latSouth - safeLatSpan * 0.28).coerceAtLeast(-85.0),
                    (box.lonWest - safeLonSpan * 0.28).coerceAtLeast(-180.0)
                )
                if (mapView.width > 0 && mapView.height > 0) {
                    mapView.zoomToBoundingBox(padded, true, 128)
                } else {
                    mapView.controller.animateTo(padded.centerWithDateLine)
                    mapView.controller.setZoom(13.2)
                }
            }.onFailure {
                mapView.controller.animateTo(valid.first())
                mapView.controller.setZoom(13.5)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MapScreen(
    space: CircleSpaceData,
    currentUserId: String,
    weatherByKey: Map<String, WeatherForecast>,
    defaultGhostLocation: Boolean,
    isBusy: Boolean,
    defaultTravelMode: String = "WALK",
    onCheckInGps: (note: String) -> Unit,
    onCheckInManual: (
        sharingEnabled: Boolean,
        spotLabel: String,
        note: String,
        lat: Double?,
        lng: Double?
    ) -> Unit,
    onCreatePlace: (
        title: String,
        note: String,
        recommendedDish: String,
        category: PlaceCategory,
        addressLabel: String,
        lat: Double,
        lng: Double,
        photoUri: Uri?,
        linkedThread: ChatThread?
    ) -> Unit,
    onEditPlace: (
        placeId: String,
        title: String,
        note: String,
        recommendedDish: String,
        category: PlaceCategory,
        addressLabel: String
    ) -> Unit,
    onDeletePlace: (placeId: String) -> Unit,
    onTogglePlaceUpvote: (CirclePlace) -> Unit,
    onSharePlaceToThread: (ChatThread, CirclePlace) -> Unit,
    onSyncPinToEvent: (CircleEvent) -> Unit,
    onOpenPlansTab: () -> Unit,
    onOpenFriendProfile: (CircleMember) -> Unit,
    onStartDm: (CircleMember) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val extColors = LocalKithExtendedColors.current
    val me = space.currentMember
    val isAdmin = space.circle.isAdmin(currentUserId)

    remember(context) {
        val baseDir = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        val tileDir = File(baseDir, "tiles").apply { mkdirs() }
        Configuration.getInstance().apply {
            osmdroidBasePath = baseDir
            osmdroidTileCache = tileDir
            userAgentValue = context.packageName
        }
        true
    }

    val focusManager = LocalFocusManager.current
    val reducedMotion = LocalKithReducedMotion.current
    var activeFilter by remember { mutableStateOf(MapFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var useTopoMap by remember { mutableStateOf(false) }
    val markerIconCache = remember {
        object : LinkedHashMap<String, BitmapDrawable>(64, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, BitmapDrawable>?): Boolean =
                size > 64
        }
    }
    var lastMarkerSignature by remember { mutableStateOf<Int?>(null) }
    var showCheckInSheet by remember { mutableStateOf(false) }
    var showAddPlaceSheet by remember { mutableStateOf(false) }
    var draftPlaceLat by remember { mutableDoubleStateOf(me?.latitude ?: 51.5074) }
    var draftPlaceLng by remember { mutableDoubleStateOf(me?.longitude ?: -0.1278) }

    var selectedFriend by remember { mutableStateOf<CircleMember?>(null) }
    var selectedPlace by remember { mutableStateOf<CirclePlace?>(null) }
    var editingPlace by remember { mutableStateOf<CirclePlace?>(null) }
    var deletingPlace by remember { mutableStateOf<CirclePlace?>(null) }
    var selectedEventPin by remember { mutableStateOf<CircleEvent?>(null) }
    var shareTargetPlace by remember { mutableStateOf<CirclePlace?>(null) }
    var pendingGpsNote by remember { mutableStateOf("") }

    val myCoords = remember(me) {
        val lat = me?.latitude ?: me?.homeLat
        val lng = me?.longitude ?: me?.homeLng
        if (lat != null && lng != null && (lat != 0.0 || lng != 0.0)) lat to lng else null
    }

    val sharingFriends = remember(space.members) {
        space.members.filter { it.locationSharing && !it.locationLabel.isNullOrBlank() }
    }
    val freeSharingFriends = remember(sharingFriends) {
        sharingFriends.filter { it.isFreeNow() }
    }
    val homePinMembers = remember(space.members) {
        space.members.filter {
            it.shareHomeAddress &&
                !it.homeAddressLabel.isNullOrBlank() &&
                (it.homeLat != null && it.homeLat != 0.0 || it.homeLng != null && it.homeLng != 0.0)
        }
    }
    val pinnedEvents = remember(space.events) {
        space.events.filter { it.locationName.isNotBlank() && it.latitude != null && it.longitude != null }
    }
    val filteredPlaces = remember(space.places, activeFilter, myCoords) {
        val cat = activeFilter.placeCategory
        val base = when {
            cat != null -> space.places.filter { it.categoryEnum() == cat }
            activeFilter == MapFilter.ALL -> space.places
            else -> emptyList()
        }
        if (myCoords != null) {
            base.sortedBy { TravelTimeHelper.distanceKm(myCoords.first, myCoords.second, it.latitude, it.longitude) }
        } else base
    }
    val showLiveFriends = activeFilter == MapFilter.ALL || activeFilter == MapFilter.FRIENDS || activeFilter == MapFilter.FREE
    val displayedLiveFriends = remember(activeFilter, sharingFriends, freeSharingFriends, myCoords) {
        val base = if (activeFilter == MapFilter.FREE) freeSharingFriends else sharingFriends
        if (myCoords != null) {
            base.sortedBy { f ->
                val lat = f.latitude
                val lng = f.longitude
                if (lat != null && lng != null) TravelTimeHelper.distanceKm(myCoords.first, myCoords.second, lat, lng)
                else Double.MAX_VALUE
            }
        } else base
    }
    val showHomes = activeFilter == MapFilter.ALL || activeFilter == MapFilter.FRIENDS || activeFilter == MapFilter.HOMES
    val showEvents = activeFilter == MapFilter.ALL || activeFilter == MapFilter.PLANS

    val visiblePoints = remember(showLiveFriends, showHomes, showEvents, displayedLiveFriends, homePinMembers, filteredPlaces, pinnedEvents) {
        buildList {
            if (showLiveFriends) {
                displayedLiveFriends.forEach { f ->
                    if (f.latitude != null && f.longitude != null) add(GeoPoint(f.latitude, f.longitude))
                }
            }
            if (showHomes) {
                homePinMembers.forEach { h ->
                    if (h.homeLat != null && h.homeLng != null) add(GeoPoint(h.homeLat, h.homeLng))
                }
            }
            filteredPlaces.forEach { add(GeoPoint(it.latitude, it.longitude)) }
            if (showEvents) {
                pinnedEvents.forEach { e ->
                    if (e.latitude != null && e.longitude != null) add(GeoPoint(e.latitude, e.longitude))
                }
            }
        }
    }

    val filterCounts = remember(sharingFriends, freeSharingFriends, homePinMembers, space.places, pinnedEvents) {
        mapOf(
            MapFilter.ALL to (sharingFriends.size + homePinMembers.size + space.places.size + pinnedEvents.size),
            MapFilter.FREE to freeSharingFriends.size,
            MapFilter.FRIENDS to sharingFriends.size,
            MapFilter.HOMES to homePinMembers.size,
            MapFilter.SAVED to space.places.count { it.categoryEnum() == PlaceCategory.FAVORITE },
            MapFilter.FOOD to space.places.count { it.categoryEnum() == PlaceCategory.RESTAURANT },
            MapFilter.VENUES to space.places.count { it.categoryEnum() == PlaceCategory.VENUE },
            MapFilter.TRIPS to space.places.count { it.categoryEnum() == PlaceCategory.HOLIDAY },
            MapFilter.WISHLIST to space.places.count { it.categoryEnum() == PlaceCategory.WISHLIST },
            MapFilter.PLANS to pinnedEvents.size
        )
    }

    val searchResults = remember(searchQuery, sharingFriends, homePinMembers, space.places, pinnedEvents) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) return@remember emptyList<MapSearchEntry>()
        buildList {
            sharingFriends.filter {
                it.displayName.lowercase(Locale.getDefault()).contains(q) ||
                    it.locationLabel.orEmpty().lowercase(Locale.getDefault()).contains(q) ||
                    it.locationNote.orEmpty().lowercase(Locale.getDefault()).contains(q)
            }.forEach { f ->
                add(MapSearchEntry.FriendEntry(f, "${f.locationLabel} · ${formatRelativeTime(f.locationUpdatedAt)}"))
            }
            homePinMembers.filter {
                it.displayName.lowercase(Locale.getDefault()).contains(q) ||
                    it.homeAddressLabel.orEmpty().lowercase(Locale.getDefault()).contains(q)
            }.forEach { h ->
                add(MapSearchEntry.HomeEntry(h))
            }
            space.places.filter {
                it.title.lowercase(Locale.getDefault()).contains(q) ||
                    it.addressLabel.lowercase(Locale.getDefault()).contains(q) ||
                    it.note.lowercase(Locale.getDefault()).contains(q) ||
                    it.recommendedDish.orEmpty().lowercase(Locale.getDefault()).contains(q) ||
                    it.categoryEnum().label.lowercase(Locale.getDefault()).contains(q)
            }.forEach { p ->
                add(MapSearchEntry.PlaceEntry(p))
            }
            pinnedEvents.filter {
                it.title.lowercase(Locale.getDefault()).contains(q) ||
                    it.locationName.lowercase(Locale.getDefault()).contains(q)
            }.forEach { e ->
                add(MapSearchEntry.EventEntry(e))
            }
        }.take(8)
    }

    val initialCenter = remember(me, space.places, sharingFriends, pinnedEvents) {
        val lat = me?.latitude
            ?: space.places.firstOrNull()?.latitude
            ?: sharingFriends.firstOrNull { it.latitude != null }?.latitude
            ?: pinnedEvents.firstOrNull()?.latitude
            ?: 51.5074
        val lng = me?.longitude
            ?: space.places.firstOrNull()?.longitude
            ?: sharingFriends.firstOrNull { it.longitude != null }?.longitude
            ?: pinnedEvents.firstOrNull()?.longitude
            ?: -0.1278
        GeoPoint(lat, lng)
    }

    val placePinColor = MaterialTheme.colorScheme.primary.toArgb()
    val eventPinColor = extColors.sageInk.toArgb()
    val homePinColor = MaterialTheme.colorScheme.onBackground.toArgb()
    val freeRingColor = extColors.freeInk.toArgb()
    val defaultRingColor = MaterialTheme.colorScheme.primary.toArgb()

    val mapBgColor = MaterialTheme.colorScheme.surfaceContainer.toArgb()
    val mapLineColor = MaterialTheme.colorScheme.outlineVariant.toArgb()

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            setTilesScaledToDpi(true)
            isHorizontalMapRepetitionEnabled = false
            setBackgroundColor(mapBgColor)
            overlayManager.tilesOverlay.loadingBackgroundColor = mapBgColor
            overlayManager.tilesOverlay.loadingLineColor = mapLineColor
            minZoomLevel = 3.0
            maxZoomLevel = 19.5
            controller.setZoom(13.8)
            controller.setCenter(initialCenter)
        }
    }

    var didInitialAutoFit by remember(space.circle.id) { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(visiblePoints.isNotEmpty(), space.circle.id) {
        if (!didInitialAutoFit && visiblePoints.isNotEmpty()) {
            mapView.post {
                fitMapToPoints(mapView, visiblePoints, initialCenter)
            }
            didInitialAutoFit = true
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onCheckInGps(pendingGpsNote)
            showCheckInSheet = false
        } else {
            KithNoticeBus.error("Location permission is needed to check in with GPS.")
        }
    }

    val bottomNavPadding = LocalKithBottomNavPadding.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Quick search bar across friends, homes, saved spots & plans
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("map_search_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search map",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search friends, homes, spots or plans",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("map_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            searchQuery = ""
                            focusManager.clearFocus()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Icon + live count filter pills
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            items(MapFilter.entries, key = { it.name }) { filter ->
                val count = filterCounts[filter] ?: 0
                val label = if (count > 0 && filter != MapFilter.ALL) "${filter.label} ($count)" else filter.label
                KithTonalPill(
                    text = label,
                    icon = filter.icon(),
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter }
                )
            }
        }

        // OpenStreetMap Canvas with bento framing, search overlay, legend & floating controls
        Surface(
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val markerSignature = remember(
                    showLiveFriends,
                    showHomes,
                    showEvents,
                    displayedLiveFriends,
                    homePinMembers,
                    filteredPlaces,
                    pinnedEvents,
                    placePinColor,
                    eventPinColor,
                    homePinColor,
                    freeRingColor,
                    defaultRingColor
                ) {
                    var h = 17
                    h = 31 * h + if (showLiveFriends) 1 else 0
                    h = 31 * h + if (showHomes) 1 else 0
                    h = 31 * h + if (showEvents) 1 else 0
                    h = 31 * h + placePinColor
                    h = 31 * h + eventPinColor
                    h = 31 * h + homePinColor
                    h = 31 * h + freeRingColor
                    h = 31 * h + defaultRingColor
                    displayedLiveFriends.forEach { f ->
                        h = 31 * h + f.userId.hashCode()
                        h = 31 * h + f.latitude.hashCode()
                        h = 31 * h + f.longitude.hashCode()
                        h = 31 * h + (f.avatarPhotoB64?.hashCode() ?: 0)
                        h = 31 * h + (f.locationNote?.hashCode() ?: 0)
                        h = 31 * h + (f.freeStatusNote?.hashCode() ?: 0)
                        h = 31 * h + (f.batteryPercent ?: -1)
                        h = 31 * h + if (f.isFreeNow()) 1 else 0
                        h = 31 * h + if (f.shareHomeAddress) 1 else 0
                    }
                    homePinMembers.forEach { m ->
                        h = 31 * h + m.userId.hashCode()
                        h = 31 * h + m.homeLat.hashCode()
                        h = 31 * h + m.homeLng.hashCode()
                    }
                    filteredPlaces.forEach { p ->
                        h = 31 * h + p.id.hashCode()
                        h = 31 * h + p.latitude.hashCode()
                        h = 31 * h + p.longitude.hashCode()
                        h = 31 * h + p.category.hashCode()
                        h = 31 * h + p.title.hashCode()
                    }
                    pinnedEvents.forEach { e ->
                        h = 31 * h + e.id.hashCode()
                        h = 31 * h + e.latitude.hashCode()
                        h = 31 * h + e.longitude.hashCode()
                        h = 31 * h + e.title.hashCode()
                    }
                    h
                }

                AndroidView(
                    factory = { mapView },
                    update = { view ->
                        view.zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                        if (lastMarkerSignature == markerSignature) return@AndroidView
                        lastMarkerSignature = markerSignature

                        view.overlays.clear()

                        view.overlays.add(
                            MapEventsOverlay(object : MapEventsReceiver {
                                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean = false
                                override fun longPressHelper(p: GeoPoint?): Boolean {
                                    if (p != null) {
                                        draftPlaceLat = p.latitude
                                        draftPlaceLng = p.longitude
                                        showAddPlaceSheet = true
                                    }
                                    return true
                                }
                            })
                        )

                        // Pre-detect when a friend is at a saved place, plan, or home so we merge the icon
                        // into a clean corner badge on the avatar pin instead of drawing overlapping markers.
                        data class MergedPinBadge(
                            val glyph: MapPinGlyph,
                            val colorArgb: Int,
                            val label: String
                        )
                        val mergedHomeUserIds = mutableSetOf<String>()
                        val mergedPlaceIds = mutableSetOf<String>()
                        val mergedEventIds = mutableSetOf<String>()
                        val badgeByFriendId = mutableMapOf<String, MergedPinBadge>()
                        val friendPositions = mutableListOf<Pair<Double, Double>>()

                        if (showLiveFriends) {
                            displayedLiveFriends.forEach { friend ->
                                val lat = friend.latitude ?: return@forEach
                                val lng = friend.longitude ?: return@forEach
                                friendPositions.add(lat to lng)

                                val nearbyPlace = filteredPlaces
                                    .mapNotNull { place ->
                                        val d = TravelTimeHelper.distanceKm(lat, lng, place.latitude, place.longitude)
                                        if (d <= 0.15) place to d else null
                                    }
                                    .minByOrNull { it.second }
                                    ?.first

                                val nearbyEvent = if (showEvents) {
                                    pinnedEvents
                                        .mapNotNull { ev ->
                                            val eLat = ev.latitude ?: return@mapNotNull null
                                            val eLng = ev.longitude ?: return@mapNotNull null
                                            val d = TravelTimeHelper.distanceKm(lat, lng, eLat, eLng)
                                            if (d <= 0.15) ev to d else null
                                        }
                                        .minByOrNull { it.second }
                                        ?.first
                                } else null

                                val atHome = friend.shareHomeAddress &&
                                    friend.homeLat != null && friend.homeLng != null &&
                                    TravelTimeHelper.distanceKm(lat, lng, friend.homeLat, friend.homeLng) <= 0.15

                                when {
                                    nearbyPlace != null -> {
                                        val placeGlyph = when (nearbyPlace.categoryEnum()) {
                                            PlaceCategory.RESTAURANT -> MapPinGlyph.FOOD
                                            PlaceCategory.VENUE -> MapPinGlyph.VENUE
                                            PlaceCategory.HOLIDAY -> MapPinGlyph.TRIP
                                            PlaceCategory.WISHLIST -> MapPinGlyph.WISHLIST
                                            PlaceCategory.FAVORITE -> MapPinGlyph.SAVED
                                        }
                                        mergedPlaceIds += nearbyPlace.id
                                        badgeByFriendId[friend.userId] = MergedPinBadge(
                                            glyph = placeGlyph,
                                            colorArgb = placePinColor,
                                            label = nearbyPlace.title
                                        )
                                    }
                                    nearbyEvent != null -> {
                                        mergedEventIds += nearbyEvent.id
                                        badgeByFriendId[friend.userId] = MergedPinBadge(
                                            glyph = MapPinGlyph.PLAN,
                                            colorArgb = eventPinColor,
                                            label = nearbyEvent.title
                                        )
                                    }
                                    atHome -> {
                                        mergedHomeUserIds += friend.userId
                                        badgeByFriendId[friend.userId] = MergedPinBadge(
                                            glyph = MapPinGlyph.HOME,
                                            colorArgb = homePinColor,
                                            label = "Home"
                                        )
                                    }
                                }
                                if (atHome) mergedHomeUserIds += friend.userId
                            }
                        }

                        if (showHomes) {
                            homePinMembers.forEach { member ->
                                if (member.userId in mergedHomeUserIds) return@forEach
                                val hLat = member.homeLat ?: return@forEach
                                val hLng = member.homeLng ?: return@forEach
                                val cacheKey = "p_HOME_$homePinColor"
                                val marker = Marker(view).apply {
                                    position = GeoPoint(hLat, hLng)
                                    title = "${member.displayName}'s home"
                                    snippet = member.homeAddressLabel
                                    icon = markerIconCache.getOrPut(cacheKey) {
                                        createVectorPinDrawable(context, homePinColor, MapPinGlyph.HOME)
                                    }
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    setOnMarkerClickListener { _, _ ->
                                        selectedFriend = member
                                        true
                                    }
                                }
                                view.overlays.add(marker)
                            }
                        }

                        filteredPlaces.forEach { place ->
                            if (place.id in mergedPlaceIds) return@forEach
                            val glyph = when (place.categoryEnum()) {
                                PlaceCategory.RESTAURANT -> MapPinGlyph.FOOD
                                PlaceCategory.VENUE -> MapPinGlyph.VENUE
                                PlaceCategory.HOLIDAY -> MapPinGlyph.TRIP
                                PlaceCategory.WISHLIST -> MapPinGlyph.WISHLIST
                                PlaceCategory.FAVORITE -> MapPinGlyph.SAVED
                            }
                            val cacheKey = "p_${glyph.name}_$placePinColor"
                            val marker = Marker(view).apply {
                                position = GeoPoint(place.latitude, place.longitude)
                                title = place.title
                                snippet = place.categoryEnum().label
                                icon = markerIconCache.getOrPut(cacheKey) {
                                    createVectorPinDrawable(context, placePinColor, glyph)
                                }
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                setOnMarkerClickListener { _, _ ->
                                    selectedPlace = place
                                    true
                                }
                            }
                            view.overlays.add(marker)
                        }

                        if (showEvents) {
                            pinnedEvents.forEach { ev ->
                                if (ev.id in mergedEventIds) return@forEach
                                val rawLat = ev.latitude ?: return@forEach
                                val rawLng = ev.longitude ?: return@forEach
                                val collides = friendPositions.any { (fLat, fLng) ->
                                    kotlin.math.abs(fLat - rawLat) < 0.0005 && kotlin.math.abs(fLng - rawLng) < 0.0005
                                }
                                val displayLat = if (collides) rawLat + 0.0008 else rawLat
                                val displayLng = if (collides) rawLng + 0.0011 else rawLng
                                val cacheKey = "p_PLAN_$eventPinColor"
                                val marker = Marker(view).apply {
                                    position = GeoPoint(displayLat, displayLng)
                                    title = ev.title
                                    snippet = ev.locationName
                                    icon = markerIconCache.getOrPut(cacheKey) {
                                        createVectorPinDrawable(context, eventPinColor, MapPinGlyph.PLAN)
                                    }
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    setOnMarkerClickListener { _, _ ->
                                        selectedEventPin = ev
                                        true
                                    }
                                }
                                view.overlays.add(marker)
                            }
                        }

                        // Always draw live friend avatars LAST so they remain clearly visible on top of all pins
                        if (showLiveFriends) {
                            displayedLiveFriends.forEach { friend ->
                                val lat = friend.latitude ?: return@forEach
                                val lng = friend.longitude ?: return@forEach
                                val mergedBadge = badgeByFriendId[friend.userId]
                                val isFree = friend.isFreeNow()
                                val batteryLabel = if (friend.shareBattery && friend.batteryPercent != null) {
                                    "${friend.batteryPercent}%"
                                } else null
                                val bubbleText = when {
                                    isFree && !friend.freeStatusNote.isNullOrBlank() -> friend.freeStatusNote!!.take(18)
                                    isFree -> "Free now"
                                    !friend.locationNote.isNullOrBlank() -> friend.locationNote!!.take(18)
                                    friend.locationUpdatedAt != null -> formatRelativeTime(friend.locationUpdatedAt).take(14)
                                    else -> null
                                }
                                val ringColor = if (isFree) freeRingColor else defaultRingColor
                                val cacheKey = "f_${friend.userId}_${friend.avatarPhotoB64?.hashCode() ?: 0}_${ringColor}_${batteryLabel}_${bubbleText}_${mergedBadge?.glyph?.name}_${mergedBadge?.colorArgb}"
                                val drawable = markerIconCache.getOrPut(cacheKey) {
                                    createFriendAvatarPin(
                                        context = context,
                                        photoB64 = friend.avatarPhotoB64,
                                        fallbackInitial = friend.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "F",
                                        ringColorArgb = ringColor,
                                        batteryLabel = batteryLabel,
                                        statusBubble = bubbleText,
                                        badgeGlyph = mergedBadge?.glyph,
                                        badgeColorArgb = mergedBadge?.colorArgb ?: homePinColor
                                    )
                                }
                                val marker = Marker(view).apply {
                                    position = GeoPoint(lat, lng)
                                    title = if (mergedBadge != null) "${friend.displayName} (${mergedBadge.label})" else friend.displayName
                                    snippet = buildString {
                                        append(friend.locationLabel.orEmpty())
                                        if (!bubbleText.isNullOrBlank()) {
                                            if (isNotEmpty()) append(" · ")
                                            append(bubbleText)
                                        }
                                    }
                                    icon = drawable
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    setOnMarkerClickListener { _, _ ->
                                        selectedFriend = friend
                                        true
                                    }
                                }
                                view.overlays.add(marker)
                            }
                        }
                        view.invalidate()
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Top row: Check-in status chip (tappable) + Legend toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        onClick = { if (!isBusy) showCheckInSheet = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Place,
                                contentDescription = null,
                                tint = if (me?.locationSharing == true) extColors.freeInk
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (me?.locationSharing == true && !me.locationLabel.isNullOrBlank()) {
                                    me.locationLabel
                                } else {
                                    "Check-in hidden"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        onClick = {
                            useTopoMap = !useTopoMap
                            mapView.setTileSource(if (useTopoMap) TileSourceFactory.OpenTopo else TileSourceFactory.MAPNIK)
                            mapView.invalidate()
                            KithNoticeBus.show(if (useTopoMap) "Topo map view" else "Street map view")
                        },
                        shape = CircleShape,
                        color = if (useTopoMap) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_style_toggle")
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (useTopoMap) Icons.Rounded.Terrain else Icons.Rounded.Map,
                                contentDescription = if (useTopoMap) "Switch to street map" else "Switch to topo map",
                                tint = if (useTopoMap) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Floating live search results panel
                androidx.compose.animation.AnimatedVisibility(
                    visible = searchQuery.isNotBlank(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(start = 12.dp, end = 12.dp, top = 62.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (searchResults.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No matching pins found",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                searchResults.forEachIndexed { idx, entry ->
                                    val etaText = if (myCoords != null && entry.latitude != null && entry.longitude != null) {
                                        TravelTimeHelper.formatEta(
                                            myCoords.first, myCoords.second, entry.latitude!!, entry.longitude!!, defaultTravelMode
                                        )
                                    } else null
                                    Surface(
                                        onClick = {
                                            val lat = entry.latitude
                                            val lng = entry.longitude
                                            if (lat != null && lng != null) {
                                                mapView.controller.animateTo(GeoPoint(lat, lng))
                                                mapView.controller.setZoom(15.5)
                                            }
                                            when (entry) {
                                                is MapSearchEntry.FriendEntry -> selectedFriend = entry.member
                                                is MapSearchEntry.HomeEntry -> selectedFriend = entry.member
                                                is MapSearchEntry.PlaceEntry -> selectedPlace = entry.place
                                                is MapSearchEntry.EventEntry -> selectedEventPin = entry.event
                                            }
                                            searchQuery = ""
                                            focusManager.clearFocus()
                                        },
                                        color = Color.Transparent,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            val icon = when (entry) {
                                                is MapSearchEntry.FriendEntry -> Icons.Rounded.Person
                                                is MapSearchEntry.HomeEntry -> Icons.Rounded.Home
                                                is MapSearchEntry.PlaceEntry -> KithIcons.placeIcon(entry.place.category)
                                                is MapSearchEntry.EventEntry -> Icons.Rounded.CalendarMonth
                                            }
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (etaText != null) "${entry.subtitle} · $etaText" else entry.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (idx < searchResults.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Helpful empty-filter banner so map never looks blank
                if (visiblePoints.isEmpty() && searchQuery.isBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No ${activeFilter.label.lowercase(Locale.getDefault())} pins yet",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Switch filters or save a new spot to see it here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (activeFilter != MapFilter.ALL) {
                                KithTonalPill(
                                    text = "Show all pins",
                                    icon = Icons.Rounded.Explore,
                                    selected = true,
                                    onClick = { activeFilter = MapFilter.ALL }
                                )
                            }
                        }
                    }
                }

                // Bottom floating controls: Check In / Save (left) + Fit All & Recenter (right)
                val controlsBottomPad = 12.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = controlsBottomPad),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { if (!isBusy) showCheckInSheet = true },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("map_check_in_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.EditLocationAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Check In",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                if (!isBusy) {
                                    val c = mapView.mapCenter
                                    draftPlaceLat = c.latitude
                                    draftPlaceLng = c.longitude
                                    showAddPlaceSheet = true
                                }
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pin_place_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AddLocationAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Save",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) {
                        if (visiblePoints.size >= 2) {
                            Surface(
                                onClick = { fitMapToPoints(mapView, visiblePoints, initialCenter) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("map_fit_all_button")
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FitScreen,
                                        contentDescription = "Fit all pins",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                mapView.controller.animateTo(initialCenter)
                                mapView.controller.setZoom(13.5)
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("map_recenter_button")
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = "Recenter map",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(bottomNavPadding + 8.dp))
    }

    // Check-In Sheet (city-level "I'm here right now")
    if (showCheckInSheet) {
        var sharingEnabled by remember { mutableStateOf(me?.locationSharing ?: !defaultGhostLocation) }
        var spotLabel by remember { mutableStateOf(me?.locationLabel.orEmpty()) }
        var spotNote by remember { mutableStateOf(me?.locationNote.orEmpty()) }
        var spotLat by remember { mutableStateOf(me?.latitude) }
        var spotLng by remember { mutableStateOf(me?.longitude) }

        ModalBottomSheet(
            onDismissRequest = { showCheckInSheet = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Check in right now", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "City-level presence for ${space.circle.name}. Keep hidden whenever you want.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Visible to friends", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (sharingEnabled) "Shows your avatar on the map" else "Hidden mode",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = sharingEnabled, onCheckedChange = { sharingEnabled = it })
                }

                if (sharingEnabled) {
                    KithTextField(
                        value = spotNote,
                        onValueChange = { spotNote = it },
                        label = "Short status",
                        placeholder = "Grabbing coffee nearby",
                        modifier = Modifier.fillMaxWidth()
                    )
                    KithPrimaryButton(
                        text = "Check in with exact location",
                        icon = Icons.Rounded.MyLocation,
                        onClick = {
                            val fineGranted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val coarseGranted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (fineGranted || coarseGranted) {
                                onCheckInGps(spotNote)
                                showCheckInSheet = false
                            } else {
                                pendingGpsNote = spotNote
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LocationSearchField(
                        value = spotLabel,
                        onValueChange = {
                            spotLabel = it
                            spotLat = null
                            spotLng = null
                        },
                        onLocationSelected = { resolved ->
                            spotLabel = resolved.label
                            spotLat = resolved.latitude
                            spotLng = resolved.longitude
                        },
                        label = "Or search a place or neighborhood",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                KithSecondaryButton(
                    text = if (sharingEnabled) "Save check-in" else "Hide my check-in",
                    enabled = !sharingEnabled || spotLabel.isNotBlank(),
                    onClick = {
                        onCheckInManual(
                            sharingEnabled,
                            spotLabel.ifBlank { "Around town" },
                            spotNote,
                            spotLat ?: me?.latitude ?: mapView.mapCenter.latitude,
                            spotLng ?: me?.longitude ?: mapView.mapCenter.longitude
                        )
                        showCheckInSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    // Save Spot Sheet ("Place to try together")
    if (showAddPlaceSheet) {
        var title by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var recommendedDish by remember { mutableStateOf("") }
        var addressLabel by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(PlaceCategory.FAVORITE) }
        var selectedGroup by remember { mutableStateOf<ChatThread?>(null) }
        var photoUri by remember { mutableStateOf<Uri?>(null) }
        var cropSourceUri by remember { mutableStateOf<Uri?>(null) }

        val placePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) cropSourceUri = uri
        }

        cropSourceUri?.let { src ->
            PhotoCropDialog(
                sourceUri = src,
                title = "Crop spot photo",
                initialAspect = CropAspectPreset.LANDSCAPE,
                onDismiss = { cropSourceUri = null },
                onCropped = { cropped ->
                    photoUri = cropped.cacheUri
                    cropSourceUri = null
                }
            )
        }

        ModalBottomSheet(
            onDismissRequest = { showAddPlaceSheet = false },
            containerColor = MaterialTheme.colorScheme.background,
            sheetState = com.example.ui.components.rememberKithLockedSheetState(),
            dragHandle = { com.example.ui.components.KithSheetDragHandle(onDismiss = { showAddPlaceSheet = false }) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Save a spot together", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = String.format(Locale.US, "Coordinates: %.4f, %.4f", draftPlaceLat, draftPlaceLng),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                KithTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Place name",
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlaceCategory.entries.forEach { cat ->
                        KithTonalPill(
                            text = cat.label,
                            selected = category == cat,
                            icon = KithIcons.placeIcon(cat.name),
                            onClick = { category = cat }
                        )
                    }
                }
                LocationSearchField(
                    value = addressLabel,
                    onValueChange = { addressLabel = it },
                    onLocationSelected = { resolved ->
                        addressLabel = resolved.label
                        draftPlaceLat = resolved.latitude
                        draftPlaceLng = resolved.longitude
                        if (title.isBlank()) title = resolved.label.substringBefore(",")
                    },
                    label = "Search address or neighborhood",
                    modifier = Modifier.fillMaxWidth()
                )
                if (category == PlaceCategory.RESTAURANT || category == PlaceCategory.FAVORITE) {
                    KithTextField(
                        value = recommendedDish,
                        onValueChange = { recommendedDish = it },
                        label = "Must-try dish or drink (optional)",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                KithTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Why go here",
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (space.groupThreads.isNotEmpty()) {
                    Text("Link to group space (optional)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KithTonalPill(
                            text = "Everyone",
                            selected = selectedGroup == null,
                            onClick = { selectedGroup = null }
                        )
                        space.groupThreads.forEach { group ->
                            KithTonalPill(
                                text = group.title,
                                selected = selectedGroup?.id == group.id,
                                icon = KithIcons.resolveIcon(group.emoji),
                                onClick = { selectedGroup = group }
                            )
                        }
                    }
                }
                KithSecondaryButton(
                    text = if (photoUri != null) "Change photo" else "Add photo (optional)",
                    icon = Icons.Rounded.PhotoCamera,
                    onClick = {
                        placePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                KithPrimaryButton(
                    text = "Save spot",
                    isLoading = isBusy,
                    enabled = !isBusy && title.trim().length >= 2,
                    onClick = {
                        onCreatePlace(
                            title.trim(),
                            note.trim(),
                            recommendedDish.trim(),
                            category,
                            addressLabel.trim().ifBlank { "Saved spot" },
                            draftPlaceLat,
                            draftPlaceLng,
                            photoUri,
                            selectedGroup
                        )
                        showAddPlaceSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    // Selected Place Sheet
    selectedPlace?.let { p ->
        val freshPlace = space.places.firstOrNull { it.id == p.id } ?: p
        val upvoted = currentUserId in freshPlace.upvotedByUids
        val canManage = freshPlace.creatorId == currentUserId

        ModalBottomSheet(
            onDismissRequest = { selectedPlace = null },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = KithIcons.placeIcon(freshPlace.category),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(freshPlace.title, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = buildString {
                                append(freshPlace.categoryEnum().label)
                                append(" · ")
                                append(freshPlace.addressLabel)
                                if (!freshPlace.threadTitle.isNullOrBlank()) {
                                    append(" · ")
                                    append(freshPlace.threadTitle)
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (canManage) {
                        IconButton(onClick = {
                            editingPlace = freshPlace
                            selectedPlace = null
                        }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit spot")
                        }
                        IconButton(onClick = {
                            deletingPlace = freshPlace
                            selectedPlace = null
                        }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete spot",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                if (!freshPlace.photoB64.isNullOrBlank()) {
                    Base64Photo(
                        base64 = freshPlace.photoB64,
                        contentDescription = freshPlace.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                }
                if (!freshPlace.recommendedDish.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Restaurant,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Try: ${freshPlace.recommendedDish}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                if (freshPlace.note.isNotBlank()) {
                    Text(freshPlace.note, style = MaterialTheme.typography.bodyLarge)
                }
                Text(
                    text = "Saved by ${freshPlace.creatorName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KithSecondaryButton(
                        text = if (upvoted) "Voted (${freshPlace.upvotedByUids.size})" else "Vote (${freshPlace.upvotedByUids.size})",
                        icon = Icons.Rounded.ThumbUp,
                        onClick = { onTogglePlaceUpvote(freshPlace) },
                        modifier = Modifier.weight(1f)
                    )
                    KithPrimaryButton(
                        text = "Navigate",
                        icon = Icons.Rounded.Directions,
                        onClick = {
                            DeviceContextHelper.openNavigation(
                                context,
                                freshPlace.latitude,
                                freshPlace.longitude,
                                freshPlace.title
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                KithSecondaryButton(
                    text = "Share to chat",
                    icon = Icons.AutoMirrored.Rounded.Send,
                    onClick = {
                        shareTargetPlace = freshPlace
                        selectedPlace = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    // Edit Place Sheet
    editingPlace?.let { target ->
        var title by remember(target.id) { mutableStateOf(target.title) }
        var note by remember(target.id) { mutableStateOf(target.note) }
        var dish by remember(target.id) { mutableStateOf(target.recommendedDish.orEmpty()) }
        var address by remember(target.id) { mutableStateOf(target.addressLabel) }
        var cat by remember(target.id) { mutableStateOf(target.categoryEnum()) }

        ModalBottomSheet(
            onDismissRequest = { editingPlace = null },
            containerColor = MaterialTheme.colorScheme.background,
            sheetState = com.example.ui.components.rememberKithLockedSheetState(),
            dragHandle = { com.example.ui.components.KithSheetDragHandle(onDismiss = { editingPlace = null }) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Edit spot", style = MaterialTheme.typography.headlineSmall)
                KithTextField(value = title, onValueChange = { title = it }, label = "Place name", modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlaceCategory.entries.forEach { option ->
                        KithTonalPill(
                            text = option.label,
                            selected = cat == option,
                            icon = KithIcons.placeIcon(option.name),
                            onClick = { cat = option }
                        )
                    }
                }
                LocationSearchField(
                    value = address,
                    onValueChange = { address = it },
                    onLocationSelected = { resolved -> address = resolved.label },
                    label = "Search address or neighborhood",
                    modifier = Modifier.fillMaxWidth()
                )
                KithTextField(value = dish, onValueChange = { dish = it }, label = "Must-try dish or drink", modifier = Modifier.fillMaxWidth())
                KithTextField(value = note, onValueChange = { note = it }, label = "Note", singleLine = false, maxLines = 3, modifier = Modifier.fillMaxWidth())
                KithPrimaryButton(
                    text = "Save changes",
                    enabled = title.trim().length >= 2,
                    onClick = {
                        onEditPlace(target.id, title.trim(), note.trim(), dish.trim(), cat, address.trim())
                        editingPlace = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    deletingPlace?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingPlace = null },
            title = { Text("Delete spot?") },
            text = { Text("Remove \"${target.title}\" from the shared map.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePlace(target.id)
                    deletingPlace = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingPlace = null }) { Text("Cancel") }
            }
        )
    }

    shareTargetPlace?.let { place ->
        ModalBottomSheet(
            onDismissRequest = { shareTargetPlace = null },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Share \"${place.title}\"", style = MaterialTheme.typography.headlineSmall)
                space.threads.forEach { thread ->
                    KithSurfaceCard(
                        onClick = {
                            onSharePlaceToThread(thread, place)
                            shareTargetPlace = null
                        },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(KithIcons.resolveIcon(thread.emoji), contentDescription = null)
                            Text(thread.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                        }
                    }
                }
            }
        }
    }

    // Selected Friend Sheet (with Profile Picture, Free status, Battery, Home Address & Profile link)
    selectedFriend?.let { friend ->
        val freshFriend = space.members.firstOrNull { it.userId == friend.userId } ?: friend
        val batteryLabel = if (freshFriend.shareBattery) {
            DeviceContextHelper.formatBatteryFreshness(
                freshFriend.batteryPercent,
                freshFriend.batteryUpdatedAtMs ?: 0L
            )
        } else null
        val showHome = freshFriend.shareHomeAddress && !freshFriend.homeAddressLabel.isNullOrBlank()

        ModalBottomSheet(
            onDismissRequest = { selectedFriend = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val myCoords = remember(space.currentMember) {
                    val m = space.currentMember
                    val lat = m?.latitude ?: m?.homeLat
                    val lng = m?.longitude ?: m?.homeLng
                    if (lat != null && lng != null) lat to lng else null
                }
                val friendCoords = remember(freshFriend) {
                    val lat = if (freshFriend.locationSharing) freshFriend.latitude else null
                    val lng = if (freshFriend.locationSharing) freshFriend.longitude else null
                    if (lat != null && lng != null) lat to lng else null
                }
                val etaText = remember(myCoords, friendCoords, freshFriend.userId, currentUserId, defaultTravelMode) {
                    if (myCoords != null && friendCoords != null && freshFriend.userId != currentUserId) {
                        TravelTimeHelper.formatEta(
                            myCoords.first, myCoords.second, friendCoords.first, friendCoords.second, defaultTravelMode
                        )
                    } else null
                }
                val customLocationNote = remember(freshFriend.locationNote) {
                    freshFriend.locationNote
                        ?.trim()
                        ?.takeIf { it.isNotBlank() && !it.equals("Checked in nearby", ignoreCase = true) }
                }

                // Refined Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FriendAvatarBubble(
                        iconKey = freshFriend.avatarEmoji,
                        photoB64 = freshFriend.avatarPhotoB64,
                        size = 58.dp,
                        isFreeNow = freshFriend.isFreeNow()
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = freshFriend.displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (freshFriend.locationSharing && !freshFriend.locationLabel.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(extColors.sageInk)
                                )
                                Text(
                                    text = freshFriend.locationLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            Text(
                                text = "Updated ${formatRelativeTime(freshFriend.locationUpdatedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                maxLines = 1
                            )
                        } else {
                            Text(
                                text = freshFriend.handle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Compact Status Pills (Free / Battery / ETA)
                if (freshFriend.isFreeNow() || batteryLabel != null || etaText != null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (freshFriend.isFreeNow()) {
                            FreeStatusPill(
                                label = freshFriend.freeStatusNote?.takeIf { it.isNotBlank() } ?: "Free now"
                            )
                        }
                        if (batteryLabel != null) {
                            BatteryBadgePill(label = batteryLabel)
                        }
                        if (etaText != null) {
                            Surface(
                                shape = CircleShape,
                                color = extColors.sageBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Directions,
                                        contentDescription = null,
                                        tint = extColors.sageInk,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = etaText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extColors.sageInk,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Custom status note card (suppresses generic default "Checked in nearby")
                if (customLocationNote != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "\"$customLocationNote\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                // Non-truncating icon-above-label quick-action tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (freshFriend.latitude != null && freshFriend.longitude != null) {
                        Surface(
                            onClick = {
                                DeviceContextHelper.openNavigation(
                                    context,
                                    freshFriend.latitude,
                                    freshFriend.longitude,
                                    freshFriend.locationLabel ?: freshFriend.displayName
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .testTag("location_sheet_directions_button")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Directions",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    if (freshFriend.userId != currentUserId) {
                        Surface(
                            onClick = {
                                selectedFriend = null
                                onStartDm(freshFriend)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .testTag("location_sheet_message_button")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Message",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            selectedFriend = null
                            onOpenFriendProfile(freshFriend)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .testTag("location_sheet_profile_button")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Profile",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Unified check-in timeline (always surfaces live automatic check-in at top)
                val timelineEntries = remember(
                    freshFriend.checkInHistory,
                    freshFriend.locationSharing,
                    freshFriend.locationLabel,
                    freshFriend.latitude,
                    freshFriend.longitude,
                    freshFriend.locationUpdatedAt
                ) {
                    val saved = freshFriend.parsedCheckInHistory()
                    val liveLabel = freshFriend.locationLabel?.trim().orEmpty()
                    val liveLat = freshFriend.latitude
                    val liveLng = freshFriend.longitude
                    val liveEpoch = freshFriend.locationUpdatedAt?.toDate()?.time
                    val merged = if (freshFriend.locationSharing && liveLabel.isNotBlank() && liveLat != null && liveLng != null && liveEpoch != null) {
                        val alreadyTop = saved.firstOrNull()?.let { top ->
                            top.label.equals(liveLabel, ignoreCase = true) &&
                                kotlin.math.abs(top.epochMs - liveEpoch) < 10 * 60_000L
                        } == true
                        if (alreadyTop) saved
                        else listOf(
                            CheckInHistoryEntry(
                                label = liveLabel,
                                latitude = liveLat,
                                longitude = liveLng,
                                epochMs = liveEpoch,
                                note = CheckInHistoryEntry.AUTO_CHECKIN_NOTE
                            )
                        ) + saved
                    } else {
                        saved
                    }
                    merged.take(5)
                }

                if (timelineEntries.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("location_checkin_timeline")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Recent check-ins",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${timelineEntries.size} saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                timelineEntries.forEachIndexed { idx, entry ->
                                    val isLatest = idx == 0
                                    val isAutoEntry = entry.isAuto()
                                    val cleanNote = entry.displayNote()
                                    val minsAgo = ((System.currentTimeMillis() - entry.epochMs) / 60_000L).coerceAtLeast(0L)
                                    val ago = when {
                                        minsAgo < 2 -> "Just now"
                                        minsAgo < 60 -> "${minsAgo}m ago"
                                        minsAgo < 1440 -> "${minsAgo / 60}h ago"
                                        else -> "${minsAgo / 1440}d ago"
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                DeviceContextHelper.openNavigation(
                                                    context,
                                                    entry.latitude,
                                                    entry.longitude,
                                                    entry.label
                                                )
                                            }
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                            .testTag("checkin_row_$idx"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // Timeline indicator
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isLatest) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isAutoEntry) Icons.Rounded.MyLocation else Icons.Rounded.Place,
                                                contentDescription = null,
                                                tint = if (isLatest) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = entry.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isLatest) FontWeight.SemiBold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = ago,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isLatest) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isAutoEntry) extColors.sageBg
                                                    else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                                ) {
                                                    Text(
                                                        text = if (isAutoEntry) "Auto" else "Check-in",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isAutoEntry) extColors.sageInk
                                                        else MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                        maxLines = 1
                                                    )
                                                }
                                                if (!isAutoEntry && cleanNote.isNotBlank()) {
                                                    Text(
                                                        text = cleanNote,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        Icon(
                                            Icons.Rounded.Directions,
                                            contentDescription = "Directions to ${entry.label}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (idx < timelineEntries.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 54.dp, end = 14.dp),
                                            thickness = 0.6.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (showHome) {
                    Surface(
                        onClick = {
                            DeviceContextHelper.openNavigation(
                                context,
                                freshFriend.homeLat ?: 0.0,
                                freshFriend.homeLng ?: 0.0,
                                freshFriend.homeAddressLabel.orEmpty()
                            )
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Home,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Home", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = freshFriend.homeAddressLabel.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                Icons.Rounded.Directions,
                                contentDescription = "Navigate to home",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Selected Event Pin Sheet
    selectedEventPin?.let { ev ->
        val cat = ev.categoryEnum()
        val forecast = weatherByKey["ev_${ev.id}"]
        ModalBottomSheet(
            onDismissRequest = { selectedEventPin = null },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = KithIcons.resolveIcon(cat.iconKey),
                                contentDescription = cat.label,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(ev.title, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = if (ev.statusEnum() == EventStatus.PROPOSED) {
                                "Date voting open · ${ev.locationName}"
                            } else {
                                "${formatEventDateTime(ev.eventDateEpochMs)} · ${ev.locationName}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (forecast != null) {
                    WeatherBadgePill(forecast = forecast)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KithSecondaryButton(
                        text = "Navigate",
                        icon = Icons.Rounded.Directions,
                        onClick = {
                            DeviceContextHelper.openNavigation(
                                context,
                                ev.latitude ?: 0.0,
                                ev.longitude ?: 0.0,
                                ev.locationName
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    KithPrimaryButton(
                        text = "Sync pin",
                        icon = Icons.Rounded.PinDrop,
                        onClick = {
                            onSyncPinToEvent(ev)
                            selectedEventPin = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                KithSecondaryButton(
                    text = "Open in Plans",
                    icon = Icons.Rounded.CalendarMonth,
                    onClick = {
                        selectedEventPin = null
                        onOpenPlansTab()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private enum class MapPinGlyph { HOME, FOOD, VENUE, TRIP, WISHLIST, SAVED, PLAN }

private fun drawPinGlyph(canvas: Canvas, glyph: MapPinGlyph, cx: Float, cy: Float, r: Float, colorArgb: Int) {
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = Paint.Style.FILL
    }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = Paint.Style.STROKE
        strokeWidth = r * 0.19f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    when (glyph) {
        MapPinGlyph.HOME -> {
            val house = Path().apply {
                moveTo(cx, cy - r * 0.85f)
                lineTo(cx + r * 0.90f, cy - r * 0.05f)
                lineTo(cx + r * 0.62f, cy - r * 0.05f)
                lineTo(cx + r * 0.62f, cy + r * 0.78f)
                lineTo(cx + r * 0.18f, cy + r * 0.78f)
                lineTo(cx + r * 0.18f, cy + r * 0.25f)
                lineTo(cx - r * 0.18f, cy + r * 0.25f)
                lineTo(cx - r * 0.18f, cy + r * 0.78f)
                lineTo(cx - r * 0.62f, cy + r * 0.78f)
                lineTo(cx - r * 0.62f, cy - r * 0.05f)
                lineTo(cx - r * 0.90f, cy - r * 0.05f)
                close()
            }
            canvas.drawPath(house, fill)
        }
        MapPinGlyph.FOOD -> {
            // Fork (left)
            canvas.drawLine(cx - r * 0.42f, cy - r * 0.78f, cx - r * 0.42f, cy + r * 0.78f, stroke)
            canvas.drawLine(cx - r * 0.68f, cy - r * 0.78f, cx - r * 0.68f, cy - r * 0.22f, stroke)
            canvas.drawLine(cx - r * 0.16f, cy - r * 0.78f, cx - r * 0.16f, cy - r * 0.22f, stroke)
            canvas.drawLine(cx - r * 0.68f, cy - r * 0.22f, cx - r * 0.16f, cy - r * 0.22f, stroke)
            // Knife (right)
            canvas.drawLine(cx + r * 0.42f, cy - r * 0.72f, cx + r * 0.42f, cy + r * 0.78f, stroke)
            val blade = Path().apply {
                moveTo(cx + r * 0.42f, cy - r * 0.80f)
                quadTo(cx + r * 0.85f, cy - r * 0.30f, cx + r * 0.42f, cy + r * 0.08f)
                close()
            }
            canvas.drawPath(blade, fill)
        }
        MapPinGlyph.VENUE -> {
            // Eighth-note music icon
            canvas.drawCircle(cx - r * 0.35f, cy + r * 0.46f, r * 0.28f, fill)
            canvas.drawCircle(cx + r * 0.42f, cy + r * 0.30f, r * 0.28f, fill)
            canvas.drawLine(cx - r * 0.12f, cy + r * 0.44f, cx - r * 0.12f, cy - r * 0.56f, stroke)
            canvas.drawLine(cx + r * 0.65f, cy + r * 0.28f, cx + r * 0.65f, cy - r * 0.72f, stroke)
            val beam = Path().apply {
                moveTo(cx - r * 0.18f, cy - r * 0.56f)
                lineTo(cx + r * 0.72f, cy - r * 0.74f)
                lineTo(cx + r * 0.72f, cy - r * 0.44f)
                lineTo(cx - r * 0.18f, cy - r * 0.26f)
                close()
            }
            canvas.drawPath(beam, fill)
        }
        MapPinGlyph.TRIP -> {
            // Simple crisp airplane silhouette
            val plane = Path().apply {
                moveTo(cx, cy - r * 0.85f)
                lineTo(cx + r * 0.18f, cy - r * 0.20f)
                lineTo(cx + r * 0.85f, cy + r * 0.15f)
                lineTo(cx + r * 0.85f, cy + r * 0.34f)
                lineTo(cx + r * 0.16f, cy + r * 0.14f)
                lineTo(cx + r * 0.16f, cy + r * 0.56f)
                lineTo(cx + r * 0.44f, cy + r * 0.76f)
                lineTo(cx + r * 0.44f, cy + r * 0.90f)
                lineTo(cx, cy + r * 0.76f)
                lineTo(cx - r * 0.44f, cy + r * 0.90f)
                lineTo(cx - r * 0.44f, cy + r * 0.76f)
                lineTo(cx - r * 0.16f, cy + r * 0.56f)
                lineTo(cx - r * 0.16f, cy + r * 0.14f)
                lineTo(cx - r * 0.85f, cy + r * 0.34f)
                lineTo(cx - r * 0.85f, cy + r * 0.15f)
                lineTo(cx - r * 0.18f, cy - r * 0.20f)
                close()
            }
            canvas.drawPath(plane, fill)
        }
        MapPinGlyph.WISHLIST -> {
            val heart = Path().apply {
                moveTo(cx, cy + r * 0.74f)
                cubicTo(cx - r * 1.15f, cy + r * 0.08f, cx - r * 0.82f, cy - r * 0.92f, cx, cy - r * 0.26f)
                cubicTo(cx + r * 0.82f, cy - r * 0.92f, cx + r * 1.15f, cy + r * 0.08f, cx, cy + r * 0.74f)
                close()
            }
            canvas.drawPath(heart, fill)
        }
        MapPinGlyph.SAVED -> {
            // Five-point star
            val star = Path()
            for (i in 0 until 10) {
                val angle = Math.toRadians(-90.0 + i * 36.0)
                val rad = if (i % 2 == 0) r * 0.86f else r * 0.38f
                val px = cx + (Math.cos(angle) * rad).toFloat()
                val py = cy + (Math.sin(angle) * rad).toFloat()
                if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
            }
            star.close()
            canvas.drawPath(star, fill)
        }
        MapPinGlyph.PLAN -> {
            // Crisp calendar icon
            val rect = RectF(cx - r * 0.68f, cy - r * 0.50f, cx + r * 0.68f, cy + r * 0.70f)
            canvas.drawRoundRect(rect, r * 0.18f, r * 0.18f, stroke)
            canvas.drawLine(cx - r * 0.68f, cy - r * 0.14f, cx + r * 0.68f, cy - r * 0.14f, stroke)
            canvas.drawLine(cx - r * 0.34f, cy - r * 0.78f, cx - r * 0.34f, cy - r * 0.42f, stroke)
            canvas.drawLine(cx + r * 0.34f, cy - r * 0.78f, cx + r * 0.34f, cy - r * 0.42f, stroke)
            canvas.drawCircle(cx, cy + r * 0.28f, r * 0.15f, fill)
        }
    }
}

private fun createVectorPinDrawable(
    context: Context,
    fillColorArgb: Int,
    glyph: MapPinGlyph
): BitmapDrawable {
    val sizePx = 96
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f - 4f

    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(45, 24, 24, 27)
        style = Paint.Style.FILL
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColorArgb
        style = Paint.Style.FILL
    }

    canvas.drawCircle(cx, cy + 4f, 34f, shadowPaint)
    canvas.drawCircle(cx, cy, 33f, borderPaint)
    canvas.drawCircle(cx, cy, 27f, fillPaint)
    drawPinGlyph(canvas, glyph, cx, cy, 15.5f, android.graphics.Color.WHITE)
    return BitmapDrawable(context.resources, bitmap)
}

private fun createFriendAvatarPin(
    context: Context,
    photoB64: String?,
    fallbackInitial: String,
    ringColorArgb: Int,
    batteryLabel: String?,
    statusBubble: String? = null,
    badgeGlyph: MapPinGlyph? = null,
    badgeColorArgb: Int = android.graphics.Color.rgb(24, 24, 27)
): BitmapDrawable {
    val hasBubble = !statusBubble.isNullOrBlank()
    val widthPx = if (hasBubble) 216 else 124
    val topOffset = if (hasBubble) 44f else 0f
    val heightPx = (128f + topOffset).toInt()
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = widthPx / 2f
    val cy = 48f + topOffset
    val outerRadius = 42f
    val innerRadius = 35f

    if (hasBubble && statusBubble != null) {
        val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ringColorArgb
            style = Paint.Style.FILL
        }
        val bubbleTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 22f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val textWidth = bubbleTextPaint.measureText(statusBubble)
        val halfW = (textWidth / 2f + 16f).coerceIn(48f, widthPx / 2f - 6f)
        val rect = RectF(cx - halfW, 4f, cx + halfW, 38f)
        canvas.drawRoundRect(rect, 17f, 17f, bubblePaint)
        val textY = rect.centerY() - (bubbleTextPaint.descent() + bubbleTextPaint.ascent()) / 2f
        canvas.drawText(statusBubble, cx, textY, bubbleTextPaint)
    }

    // Subtle pointer triangle at bottom
    val pointer = Path().apply {
        moveTo(cx - 10f, cy + outerRadius - 6f)
        lineTo(cx + 10f, cy + outerRadius - 6f)
        lineTo(cx, cy + outerRadius + 10f)
        close()
    }
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ringColorArgb
        style = Paint.Style.FILL
    }
    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }

    canvas.drawPath(pointer, ringPaint)
    canvas.drawCircle(cx, cy, outerRadius, ringPaint)
    canvas.drawCircle(cx, cy, innerRadius + 2.5f, whitePaint)

    val decoded = if (!photoB64.isNullOrBlank()) {
        runCatching {
            val bytes = Base64.decode(photoB64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    } else null

    if (decoded != null) {
        val diameter = (innerRadius * 2).toInt()
        val scaled = Bitmap.createScaledBitmap(decoded, diameter, diameter, true)
        val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val matrix = android.graphics.Matrix().apply {
            setTranslate(cx - innerRadius, cy - innerRadius)
        }
        shader.setLocalMatrix(matrix)
        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.shader = shader
        }
        canvas.drawCircle(cx, cy, innerRadius, imgPaint)
    } else {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(239, 236, 229)
            style = Paint.Style.FILL
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(24, 24, 27)
            textSize = 30f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawCircle(cx, cy, innerRadius, bgPaint)
        val yOffset = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(fallbackInitial, cx, yOffset, textPaint)
    }

    // Merged Home / Saved Place / Plan icon badge neatly tucked on the bottom-right rim
    if (badgeGlyph != null) {
        val bx = cx + outerRadius * 0.78f
        val by = cy + outerRadius * 0.62f
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgeColorArgb
            style = Paint.Style.FILL
        }
        canvas.drawCircle(bx, by, 15.5f, whitePaint)
        canvas.drawCircle(bx, by, 12.5f, badgeFill)
        drawPinGlyph(canvas, badgeGlyph, bx, by, 7.4f, android.graphics.Color.WHITE)
    }

    if (!batteryLabel.isNullOrBlank()) {
        val pillRect = RectF(cx - 28f, heightPx - 28f, cx + 28f, heightPx - 4f)
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(24, 24, 27)
            style = Paint.Style.FILL
        }
        val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 18f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawRoundRect(pillRect, 12f, 12f, pillBg)
        val textY = pillRect.centerY() - (pillText.descent() + pillText.ascent()) / 2f
        canvas.drawText(batteryLabel, cx, textY, pillText)
    }

    return BitmapDrawable(context.resources, bitmap)
}
