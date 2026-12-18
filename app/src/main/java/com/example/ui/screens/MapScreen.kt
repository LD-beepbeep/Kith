package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.LocationHelper
import com.example.data.model.ChatThread
import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import com.example.data.model.CirclePlace
import com.example.data.model.EventStatus
import com.example.data.model.PlaceCategory
import com.example.ui.CircleSpaceData
import com.example.ui.components.Base64Photo
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.formatEventDateTime
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File
import java.util.Locale

private enum class MapFilter(val label: String, val placeCategory: PlaceCategory? = null) {
    ALL("All"),
    FRIENDS("Friends"),
    FAVORITES("Favorites", PlaceCategory.FAVORITE),
    RESTAURANTS("Restaurants", PlaceCategory.RESTAURANT),
    VENUES("Venues", PlaceCategory.VENUE),
    HOLIDAYS("Holidays", PlaceCategory.HOLIDAY),
    WISHLIST("Want to Visit", PlaceCategory.WISHLIST),
    EVENTS("Plans")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MapScreen(
    space: CircleSpaceData,
    currentUserId: String,
    defaultGhostLocation: Boolean,
    isBusy: Boolean,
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
        category: PlaceCategory,
        addressLabel: String,
        lat: Double,
        lng: Double,
        photoUri: Uri?
    ) -> Unit,
    onTogglePlaceUpvote: (CirclePlace) -> Unit,
    onSharePlaceToThread: (ChatThread, CirclePlace) -> Unit,
    onSyncPinToEvent: (CircleEvent) -> Unit,
    onOpenPlansTab: () -> Unit,
    onStartDm: (CircleMember) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val me = space.currentMember

    // Configure osmdroid tile cache strictly inside app cacheDir (Play compliant, zero storage permissions)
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

    var activeFilter by remember { mutableStateOf(MapFilter.ALL) }
    var showCheckInSheet by remember { mutableStateOf(false) }
    var showAddPlaceSheet by remember { mutableStateOf(false) }
    var draftPlaceLat by remember { mutableDoubleStateOf(me?.latitude ?: 51.5074) }
    var draftPlaceLng by remember { mutableDoubleStateOf(me?.longitude ?: -0.1278) }

    var selectedFriend by remember { mutableStateOf<CircleMember?>(null) }
    var selectedPlace by remember { mutableStateOf<CirclePlace?>(null) }
    var selectedEventPin by remember { mutableStateOf<CircleEvent?>(null) }
    var shareTargetPlace by remember { mutableStateOf<CirclePlace?>(null) }
    var pendingGpsNote by remember { mutableStateOf("") }

    val sharingFriends = remember(space.members) {
        space.members.filter { it.locationSharing && !it.locationLabel.isNullOrBlank() }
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
    val showFriends = activeFilter == MapFilter.ALL || activeFilter == MapFilter.FRIENDS
    val showEvents = activeFilter == MapFilter.ALL || activeFilter == MapFilter.EVENTS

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

    val friendPinColor = MaterialTheme.colorScheme.primary.toArgb()
    val placePinColor = MaterialTheme.colorScheme.tertiary.toArgb()
    val eventPinColor = MaterialTheme.colorScheme.secondary.toArgb()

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
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onCheckInGps(pendingGpsNote)
            showCheckInSheet = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Bar: Check-In + Pin Place
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (me?.locationSharing == true && !me.locationLabel.isNullOrBlank()) {
                            me.locationLabel
                        } else {
                            "Location private"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tap the map to pin a favorite spot",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { showCheckInSheet = true },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("map_check_in_button")
                ) {
                    Icon(Icons.Rounded.EditLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Check In")
                }
                Button(
                    onClick = {
                        val c = mapView.mapCenter
                        draftPlaceLat = c.latitude
                        draftPlaceLng = c.longitude
                        showAddPlaceSheet = true
                    },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("pin_place_button")
                ) {
                    Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pin")
                }
            }
        }

        // Layer Filter Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MapFilter.entries, key = { it.name }) { filter ->
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter },
                    label = { Text(filter.label) }
                )
            }
        }

        // Real OpenStreetMap (osmdroid) View
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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

                        if (showFriends) {
                            sharingFriends.forEach { friend ->
                                val lat = friend.latitude ?: return@forEach
                                val lng = friend.longitude ?: return@forEach
                                val marker = Marker(view).apply {
                                    position = GeoPoint(lat, lng)
                                    title = friend.displayName
                                    snippet = friend.locationLabel
                                    icon = createPinDrawable(context, friendPinColor, "F")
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
                                icon = createPinDrawable(context, placePinColor, "P")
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
                                    icon = createPinDrawable(context, eventPinColor, "E")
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

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Long-press map to pin a spot",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clickable {
                            mapView.controller.animateTo(initialCenter)
                            mapView.controller.setZoom(12.5)
                        }
                ) {
                    Text(
                        text = "Recenter",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Quick Bottom Carousel of Shared Places & Friends
        if (filteredPlaces.isNotEmpty() || sharingFriends.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 6.dp)
            ) {
                items(filteredPlaces, key = { "place_${it.id}" }) { place ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.clickable {
                            mapView.controller.animateTo(GeoPoint(place.latitude, place.longitude))
                            mapView.controller.setZoom(14.5)
                            selectedPlace = place
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = KithIcons.placeIcon(place.category),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Column {
                                Text(place.title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                Text(
                                    text = "${place.categoryEnum().label} • ${place.upvotedByUids.size} upvotes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(sharingFriends, key = { "friend_${it.userId}" }) { friend ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.clickable {
                            val lat = friend.latitude
                            val lng = friend.longitude
                            if (lat != null && lng != null) {
                                mapView.controller.animateTo(GeoPoint(lat, lng))
                                mapView.controller.setZoom(14.5)
                            }
                            selectedFriend = friend
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FriendAvatarBubble(
                                iconKey = friend.avatarEmoji,
                                photoB64 = friend.avatarPhotoB64,
                                size = 32.dp
                            )
                            Column {
                                Text(friend.displayName, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "${friend.locationLabel} • ${formatRelativeTime(friend.locationUpdatedAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Check-In Sheet
    if (showCheckInSheet) {
        var sharingEnabled by remember { mutableStateOf(me?.locationSharing ?: !defaultGhostLocation) }
        var spotLabel by remember { mutableStateOf(me?.locationLabel.orEmpty()) }
        var spotNote by remember { mutableStateOf(me?.locationNote.orEmpty()) }

        ModalBottomSheet(onDismissRequest = { showCheckInSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Check In on Circle Map", style = MaterialTheme.typography.headlineSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Visible to ${space.circle.name}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (sharingEnabled) "Friends can see your pin" else "Hidden mode",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = sharingEnabled, onCheckedChange = { sharingEnabled = it })
                }

                if (sharingEnabled) {
                    OutlinedTextField(
                        value = spotNote,
                        onValueChange = { spotNote = it },
                        label = { Text("Status note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onCheckInGps(spotNote)
                                showCheckInSheet = false
                            } else {
                                pendingGpsNote = spotNote
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Use Current Neighborhood (GPS)")
                    }
                    OutlinedTextField(
                        value = spotLabel,
                        onValueChange = { spotLabel = it },
                        label = { Text("Or enter a spot name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedButton(
                    onClick = {
                        onCheckInManual(
                            sharingEnabled,
                            spotLabel.ifBlank { "Around town" },
                            spotNote,
                            me?.latitude ?: mapView.mapCenter.latitude,
                            me?.longitude ?: mapView.mapCenter.longitude
                        )
                        showCheckInSheet = false
                    },
                    enabled = !sharingEnabled || spotLabel.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(if (sharingEnabled) "Save Check-In Pin" else "Hide My Location")
                }
            }
        }
    }

    // Add Shared Place Sheet
    if (showAddPlaceSheet) {
        var title by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var addressLabel by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(PlaceCategory.FAVORITE) }
        var photoUri by remember { mutableStateOf<Uri?>(null) }

        val placePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            photoUri = uri
        }

        ModalBottomSheet(
            onDismissRequest = { showAddPlaceSheet = false },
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
                Text("Pin a Shared Place", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Coordinates: ${String.format(Locale.US, "%.4f, %.4f", draftPlaceLat, draftPlaceLng)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Place Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlaceCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            leadingIcon = {
                                Icon(KithIcons.placeIcon(cat.name), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = addressLabel,
                    onValueChange = { addressLabel = it },
                    label = { Text("Neighborhood or City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Why the circle should go") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        placePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (photoUri != null) "Photo Attached (Change)" else "Attach Spot Photo (Optional)")
                }
                Button(
                    onClick = {
                        onCreatePlace(
                            title.trim(),
                            note.trim(),
                            category,
                            addressLabel.trim().ifBlank { "Shared Map Pin" },
                            draftPlaceLat,
                            draftPlaceLng,
                            photoUri
                        )
                        showAddPlaceSheet = false
                    },
                    enabled = !isBusy && title.trim().length >= 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Pin to Circle Map")
                }
            }
        }
    }

    // Selected Place Sheet
    selectedPlace?.let { p ->
        val freshPlace = space.places.firstOrNull { it.id == p.id } ?: p
        val upvoted = currentUserId in freshPlace.upvotedByUids
        ModalBottomSheet(onDismissRequest = { selectedPlace = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = KithIcons.placeIcon(freshPlace.category),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(freshPlace.title, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${freshPlace.categoryEnum().label} • ${freshPlace.addressLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (!freshPlace.photoB64.isNullOrBlank()) {
                    Base64Photo(
                        base64 = freshPlace.photoB64,
                        contentDescription = freshPlace.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                }
                if (freshPlace.note.isNotBlank()) {
                    Text(freshPlace.note, style = MaterialTheme.typography.bodyLarge)
                }
                Text(
                    text = "Pinned by ${freshPlace.creatorName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onTogglePlaceUpvote(freshPlace) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (upvoted) "Upvoted (${freshPlace.upvotedByUids.size})" else "Upvote (${freshPlace.upvotedByUids.size})")
                    }
                    Button(
                        onClick = {
                            LocationHelper.openInMapsApp(
                                context,
                                freshPlace.latitude,
                                freshPlace.longitude,
                                freshPlace.title
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Directions")
                    }
                }
                OutlinedButton(
                    onClick = {
                        shareTargetPlace = freshPlace
                        selectedPlace = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Place to Chat")
                }
            }
        }
    }

    shareTargetPlace?.let { place ->
        ModalBottomSheet(onDismissRequest = { shareTargetPlace = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Share \"${place.title}\" to Chat", style = MaterialTheme.typography.headlineSmall)
                space.threads.forEach { thread ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSharePlaceToThread(thread, place)
                                shareTargetPlace = null
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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

    // Selected Friend Sheet
    selectedFriend?.let { friend ->
        ModalBottomSheet(onDismissRequest = { selectedFriend = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FriendAvatarBubble(
                        iconKey = friend.avatarEmoji,
                        photoB64 = friend.avatarPhotoB64,
                        size = 50.dp
                    )
                    Column {
                        Text(friend.displayName, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${friend.locationLabel ?: "Nearby"} • ${formatRelativeTime(friend.locationUpdatedAt)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (!friend.locationNote.isNullOrBlank()) {
                    Text("\"${friend.locationNote}\"", style = MaterialTheme.typography.bodyLarge)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            LocationHelper.openInMapsApp(
                                context,
                                friend.latitude,
                                friend.longitude,
                                friend.locationLabel ?: friend.displayName
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Directions")
                    }
                    if (friend.userId != currentUserId) {
                        Button(
                            onClick = {
                                selectedFriend = null
                                onStartDm(friend)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Message")
                        }
                    }
                }
            }
        }
    }

    // Selected Event Pin Sheet
    selectedEventPin?.let { ev ->
        val cat = ev.categoryEnum()
        ModalBottomSheet(onDismissRequest = { selectedEventPin = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    Column {
                        Text(ev.title, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = if (ev.statusEnum() == EventStatus.PROPOSED) {
                                "Date voting open • ${ev.locationName}"
                            } else {
                                "${formatEventDateTime(ev.eventDateEpochMs)} • ${ev.locationName}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            LocationHelper.openInMapsApp(context, ev.latitude, ev.longitude, ev.locationName)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Directions")
                    }
                    Button(
                        onClick = {
                            onSyncPinToEvent(ev)
                            selectedEventPin = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PinDrop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sync My Pin")
                    }
                }
                OutlinedButton(
                    onClick = {
                        selectedEventPin = null
                        onOpenPlansTab()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open in Plans")
                }
            }
        }
    }
}

private fun createPinDrawable(
    context: Context,
    fillColorArgb: Int,
    badgeLetter: String
): BitmapDrawable {
    val sizePx = 88
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f - 4f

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

    canvas.drawCircle(cx, cy, 32f, borderPaint)
    canvas.drawCircle(cx, cy, 27f, fillPaint)
    val yOffset = cy - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(badgeLetter, cx, yOffset, textPaint)
    return BitmapDrawable(context.resources, bitmap)
}
