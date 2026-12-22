package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.animation.AnimatedVisibility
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
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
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
            mapView.controller.setZoom(12.5)
        }
        valid.size == 1 -> {
            mapView.controller.animateTo(valid.first())
            mapView.controller.setZoom(14.5)
        }
        else -> {
            runCatching {
                val box = BoundingBox.fromGeoPointsSafe(valid)
                val latSpan = (box.latNorth - box.latSouth).coerceAtLeast(0.01)
                val lonSpan = (box.lonEast - box.lonWest).coerceAtLeast(0.01)
                val padded = BoundingBox(
                    (box.latNorth + latSpan * 0.25).coerceAtMost(85.0),
                    (box.lonEast + lonSpan * 0.25).coerceAtMost(180.0),
                    (box.latSouth - latSpan * 0.25).coerceAtLeast(-85.0),
                    (box.lonWest - lonSpan * 0.25).coerceAtLeast(-180.0)
                )
                if (mapView.width > 0 && mapView.height > 0) {
                    mapView.zoomToBoundingBox(padded, true, 120)
                } else {
                    mapView.controller.animateTo(padded.centerWithDateLine)
                    mapView.controller.setZoom(12.0)
                }
            }.onFailure {
                mapView.controller.animateTo(valid.first())
                mapView.controller.setZoom(12.5)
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
    var activeFilter by remember { mutableStateOf(MapFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showLegend by remember { mutableStateOf(false) }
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
    val filteredPlaces = remember(space.places, activeFilter) {
        val cat = activeFilter.placeCategory
        when {
            cat != null -> space.places.filter { it.categoryEnum() == cat }
            activeFilter == MapFilter.ALL -> space.places
            else -> emptyList()
        }
    }
    val showLiveFriends = activeFilter == MapFilter.ALL || activeFilter == MapFilter.FRIENDS
    val showHomes = activeFilter == MapFilter.ALL || activeFilter == MapFilter.FRIENDS || activeFilter == MapFilter.HOMES
    val showEvents = activeFilter == MapFilter.ALL || activeFilter == MapFilter.PLANS

    val visiblePoints = remember(showLiveFriends, showHomes, showEvents, sharingFriends, homePinMembers, filteredPlaces, pinnedEvents) {
        buildList {
            if (showLiveFriends) {
                sharingFriends.forEach { f ->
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

    val filterCounts = remember(sharingFriends, homePinMembers, space.places, pinnedEvents) {
        mapOf(
            MapFilter.ALL to (sharingFriends.size + homePinMembers.size + space.places.size + pinnedEvents.size),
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

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(12.5)
            controller.setCenter(initialCenter)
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
        }
    }

    val carouselFriends = if (showLiveFriends) sharingFriends else emptyList()
    val carouselHomes = if (activeFilter == MapFilter.HOMES) homePinMembers else emptyList()
    val carouselEvents = if (showEvents) pinnedEvents else emptyList()
    val hasBottomCarousel = carouselFriends.isNotEmpty() || carouselHomes.isNotEmpty() || filteredPlaces.isNotEmpty() || carouselEvents.isNotEmpty()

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
                AndroidView(
                    factory = { mapView },
                    update = { view ->
                        view.overlays.clear()

                        view.overlays.add(
                            MapEventsOverlay(object : MapEventsReceiver {
                                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                    if (showLegend) showLegend = false
                                    return false
                                }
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

                        if (showHomes) {
                            homePinMembers.forEach { member ->
                                val hLat = member.homeLat ?: return@forEach
                                val hLng = member.homeLng ?: return@forEach
                                val marker = Marker(view).apply {
                                    position = GeoPoint(hLat, hLng)
                                    title = "${member.displayName}'s home"
                                    snippet = member.homeAddressLabel
                                    icon = createPinDrawable(context, homePinColor, "H")
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    setOnMarkerClickListener { _, _ ->
                                        selectedFriend = member
                                        true
                                    }
                                }
                                view.overlays.add(marker)
                            }
                        }

                        if (showLiveFriends) {
                            sharingFriends.forEach { friend ->
                                val lat = friend.latitude ?: return@forEach
                                val lng = friend.longitude ?: return@forEach
                                val isFree = friend.isFreeNow()
                                val batteryLabel = if (friend.shareBattery && friend.batteryPercent != null) {
                                    "${friend.batteryPercent}%"
                                } else null
                                val marker = Marker(view).apply {
                                    position = GeoPoint(lat, lng)
                                    title = friend.displayName
                                    snippet = friend.locationLabel
                                    icon = createFriendAvatarPin(
                                        context = context,
                                        photoB64 = friend.avatarPhotoB64,
                                        fallbackInitial = friend.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "F",
                                        ringColorArgb = if (isFree) freeRingColor else defaultRingColor,
                                        batteryLabel = batteryLabel
                                    )
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    setOnMarkerClickListener { _, _ ->
                                        selectedFriend = friend
                                        true
                                    }
                                }
                                view.overlays.add(marker)
                            }
                        }

                        filteredPlaces.forEach { place ->
                            val marker = Marker(view).apply {
                                position = GeoPoint(place.latitude, place.longitude)
                                title = place.title
                                snippet = place.categoryEnum().label
                                icon = createPinDrawable(context, placePinColor, place.categoryEnum().label.firstOrNull()?.uppercase() ?: "S")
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
                                val lat = ev.latitude ?: return@forEach
                                val lng = ev.longitude ?: return@forEach
                                val marker = Marker(view).apply {
                                    position = GeoPoint(lat, lng)
                                    title = ev.title
                                    snippet = ev.locationName
                                    icon = createPinDrawable(context, eventPinColor, "P")
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    setOnMarkerClickListener { _, _ ->
                                        selectedEventPin = ev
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

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = { showLegend = !showLegend },
                            shape = CircleShape,
                            color = if (showLegend) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("map_legend_toggle")
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = "Pin legend",
                                    tint = if (showLegend) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showLegend,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 3.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MapLegendRow(color = Color(freeRingColor), label = "Free now")
                                    MapLegendRow(color = Color(defaultRingColor), label = "Saved spot / Live")
                                    MapLegendRow(color = Color(homePinColor), label = "Home (H)")
                                    MapLegendRow(color = Color(eventPinColor), label = "Plan (P)")
                                    Text(
                                        text = "Long-press map to pin",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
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
                                text = "Long-press anywhere on the map to drop a spot, or switch filters.",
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

                // Bottom floating controls: Check In / Save Spot (left) + Fit All & Recenter (right)
                val controlsBottomPad = if (hasBottomCarousel) 12.dp else 12.dp + LocalKithBottomNavPadding.current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = controlsBottomPad),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.EditLocationAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Check In",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false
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
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AddLocationAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Save Spot",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    softWrap = false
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

        // Bottom quick-jump carousel: live friends, homes, saved spots & plans
        val bottomNavPadding = LocalKithBottomNavPadding.current
        if (hasBottomCarousel) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp + bottomNavPadding)
            ) {
                items(carouselFriends, key = { "friend_${it.userId}" }) { friend ->
                    val batteryStr = if (friend.shareBattery && friend.batteryPercent != null) {
                        "${friend.batteryPercent}%"
                    } else null
                    val eta = if (friend.userId != currentUserId && myCoords != null && friend.latitude != null && friend.longitude != null) {
                        TravelTimeHelper.formatEta(myCoords.first, myCoords.second, friend.latitude, friend.longitude, defaultTravelMode)
                    } else null
                    KithSurfaceCard(
                        onClick = {
                            val lat = friend.latitude
                            val lng = friend.longitude
                            if (lat != null && lng != null) {
                                mapView.controller.animateTo(GeoPoint(lat, lng))
                                mapView.controller.setZoom(15.0)
                            }
                            selectedFriend = friend
                        },
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FriendAvatarBubble(
                                iconKey = friend.avatarEmoji,
                                photoB64 = friend.avatarPhotoB64,
                                size = 38.dp,
                                isFreeNow = friend.isFreeNow()
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = friend.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1
                                    )
                                    if (batteryStr != null) {
                                        Text(
                                            text = batteryStr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append(friend.locationLabel)
                                        append(" · ")
                                        append(eta ?: formatRelativeTime(friend.locationUpdatedAt))
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                items(carouselHomes, key = { "home_${it.userId}" }) { homeOwner ->
                    val eta = if (homeOwner.userId != currentUserId && myCoords != null && homeOwner.homeLat != null && homeOwner.homeLng != null) {
                        TravelTimeHelper.formatEta(myCoords.first, myCoords.second, homeOwner.homeLat, homeOwner.homeLng, defaultTravelMode)
                    } else null
                    KithSurfaceCard(
                        onClick = {
                            val lat = homeOwner.homeLat
                            val lng = homeOwner.homeLng
                            if (lat != null && lng != null) {
                                mapView.controller.animateTo(GeoPoint(lat, lng))
                                mapView.controller.setZoom(15.5)
                            }
                            selectedFriend = homeOwner
                        },
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Home,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${homeOwner.displayName}'s home",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = eta ?: homeOwner.homeAddressLabel.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                items(filteredPlaces, key = { "place_${it.id}" }) { place ->
                    val eta = if (myCoords != null) {
                        TravelTimeHelper.formatEta(myCoords.first, myCoords.second, place.latitude, place.longitude, defaultTravelMode)
                    } else null
                    KithSurfaceCard(
                        onClick = {
                            mapView.controller.animateTo(GeoPoint(place.latitude, place.longitude))
                            mapView.controller.setZoom(15.0)
                            selectedPlace = place
                        },
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!place.photoB64.isNullOrBlank()) {
                                Base64Photo(
                                    base64 = place.photoB64,
                                    contentDescription = place.title,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = KithIcons.placeIcon(place.category),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = place.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(place.categoryEnum().label)
                                        append(" · ")
                                        if (eta != null) append(eta) else append("${place.upvotedByUids.size} votes")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                items(carouselEvents, key = { "event_${it.id}" }) { ev ->
                    val eta = if (myCoords != null && ev.latitude != null && ev.longitude != null) {
                        TravelTimeHelper.formatEta(myCoords.first, myCoords.second, ev.latitude, ev.longitude, defaultTravelMode)
                    } else null
                    KithSurfaceCard(
                        onClick = {
                            val lat = ev.latitude
                            val lng = ev.longitude
                            if (lat != null && lng != null) {
                                mapView.controller.animateTo(GeoPoint(lat, lng))
                                mapView.controller.setZoom(15.0)
                            }
                            selectedEventPin = ev
                        },
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = extColors.sageBg,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = extColors.sageInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = ev.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = eta ?: ev.locationName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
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
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                        text = String.format(Locale.US, "Long-press map to pick exact coordinates (%.4f, %.4f)", draftPlaceLat, draftPlaceLng),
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
        val canManage = freshPlace.creatorId == currentUserId || isAdmin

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
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                    FriendAvatarBubble(
                        iconKey = freshFriend.avatarEmoji,
                        photoB64 = freshFriend.avatarPhotoB64,
                        size = 56.dp,
                        isFreeNow = freshFriend.isFreeNow()
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(freshFriend.displayName, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = if (freshFriend.locationSharing && !freshFriend.locationLabel.isNullOrBlank()) {
                                "${freshFriend.locationLabel} · ${formatRelativeTime(freshFriend.locationUpdatedAt)}"
                            } else {
                                freshFriend.handle
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (freshFriend.isFreeNow() || batteryLabel != null) {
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
                    }
                }

                if (!freshFriend.locationNote.isNullOrBlank()) {
                    Text("\"${freshFriend.locationNote}\"", style = MaterialTheme.typography.bodyLarge)
                }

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
                if (myCoords != null && friendCoords != null && freshFriend.userId != currentUserId) {
                    val eta = com.example.data.TravelTimeHelper.formatEta(
                        myCoords.first, myCoords.second, friendCoords.first, friendCoords.second, defaultTravelMode
                    )
                    Surface(
                        shape = CircleShape,
                        color = extColors.sageBg,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Directions, contentDescription = null, tint = extColors.sageInk, modifier = Modifier.size(14.dp))
                            Text(eta, style = MaterialTheme.typography.labelMedium, color = extColors.sageInk)
                        }
                    }
                }

                val history = remember(freshFriend.checkInHistory) {
                    freshFriend.parsedCheckInHistory().take(5)
                }
                if (history.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Recent check-ins", style = MaterialTheme.typography.labelLarge)
                        history.forEach { entry ->
                            Surface(
                                onClick = {
                                    DeviceContextHelper.openNavigation(
                                        context,
                                        entry.latitude,
                                        entry.longitude,
                                        entry.label
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.label,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val minsAgo = ((System.currentTimeMillis() - entry.epochMs) / 60_000L).coerceAtLeast(0L)
                                        val ago = when {
                                            minsAgo < 2 -> "just now"
                                            minsAgo < 60 -> "${minsAgo}m ago"
                                            minsAgo < 1440 -> "${minsAgo / 60}h ago"
                                            else -> "${minsAgo / 1440}d ago"
                                        }
                                        Text(
                                            text = if (entry.note.isNotBlank()) "$ago · ${entry.note}" else ago,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        Icons.Rounded.Directions,
                                        contentDescription = "Navigate to check-in",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (showHome) {
                    KithSurfaceCard(
                        onClick = {
                            DeviceContextHelper.openNavigation(
                                context,
                                freshFriend.homeLat ?: 0.0,
                                freshFriend.homeLng ?: 0.0,
                                freshFriend.homeAddressLabel.orEmpty()
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Home", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = freshFriend.homeAddressLabel.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.Directions, contentDescription = "Navigate to home")
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KithSecondaryButton(
                        text = "Profile",
                        icon = Icons.Rounded.Person,
                        onClick = {
                            selectedFriend = null
                            onOpenFriendProfile(freshFriend)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (freshFriend.userId != currentUserId) {
                        KithPrimaryButton(
                            text = "Message",
                            icon = Icons.AutoMirrored.Rounded.Chat,
                            onClick = {
                                selectedFriend = null
                                onStartDm(freshFriend)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (freshFriend.latitude != null && freshFriend.longitude != null) {
                    KithSecondaryButton(
                        text = "Navigate to check-in",
                        icon = Icons.Rounded.Directions,
                        onClick = {
                            DeviceContextHelper.openNavigation(
                                context,
                                freshFriend.latitude,
                                freshFriend.longitude,
                                freshFriend.locationLabel ?: freshFriend.displayName
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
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

@Composable
private fun MapLegendRow(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun createPinDrawable(
    context: Context,
    fillColorArgb: Int,
    badgeLetter: String
): BitmapDrawable {
    val sizePx = 92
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
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 30f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    canvas.drawCircle(cx, cy + 4f, 33f, shadowPaint)
    canvas.drawCircle(cx, cy, 32f, borderPaint)
    canvas.drawCircle(cx, cy, 26f, fillPaint)
    val yOffset = cy - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(badgeLetter, cx, yOffset, textPaint)
    return BitmapDrawable(context.resources, bitmap)
}

private fun createFriendAvatarPin(
    context: Context,
    photoB64: String?,
    fallbackInitial: String,
    ringColorArgb: Int,
    batteryLabel: String?
): BitmapDrawable {
    val widthPx = 112
    val heightPx = 128
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = widthPx / 2f
    val cy = 48f
    val outerRadius = 42f
    val innerRadius = 35f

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
