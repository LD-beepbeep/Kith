package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DeviceContextHelper
import com.example.data.model.CircleEvent
import com.example.data.model.TripItineraryStop
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripItinerarySheet(
    event: CircleEvent,
    currentUserId: String,
    onSaveStops: (List<TripItineraryStop>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val stops = remember(event.itineraryEntries) { event.parsedItineraryStops() }
    val grouped = remember(stops) { stops.groupBy { it.dayNumber }.toSortedMap() }
    var dayNumber by remember { mutableIntStateOf((stops.maxOfOrNull { it.dayNumber } ?: 1).coerceIn(1, 14)) }
    var timeLabel by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("trip_itinerary_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Trip itinerary", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close trip itinerary")
                }
            }

            if (grouped.isEmpty()) {
                KithSurfaceCard(
                    contentPadding = PaddingValues(16.dp),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No stops yet. Add day-by-day stops with optional times and map links below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                grouped.forEach { (day, dayStops) ->
                    KithSurfaceCard(
                        contentPadding = PaddingValues(14.dp),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Day $day",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            dayStops.forEachIndexed { idx, stop ->
                                if (idx > 0) {
                                    HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = stop.timeLabel.ifBlank { "Any" },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stop.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (stop.locationLabel.isNotBlank()) {
                                            Text(
                                                text = stop.locationLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (stop.locationLabel.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                DeviceContextHelper.openNavigation(context, 0.0, 0.0, stop.locationLabel)
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Navigation,
                                                contentDescription = "Open stop in Maps",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (stop.addedByUid == currentUserId || event.creatorId == currentUserId) {
                                        IconButton(
                                            onClick = { onSaveStops(stops.filterNot { it.id == stop.id }) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Remove stop",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            KithSurfaceCard(
                contentPadding = PaddingValues(14.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Add stop", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((1..7).toList(), key = { it }) { d ->
                            KithTonalPill(
                                text = "Day $d",
                                selected = dayNumber == d,
                                onClick = { dayNumber = d }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KithTextField(
                            value = timeLabel,
                            onValueChange = { timeLabel = it },
                            label = "Time",
                            modifier = Modifier
                                .width(104.dp)
                                .testTag("itinerary_time_input")
                        )
                        KithTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = "Stop (e.g. Check-in)",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("itinerary_title_input")
                        )
                    }
                    KithTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = "Place for Maps (optional)",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("itinerary_location_input")
                    )
                    KithPrimaryButton(
                        text = "Add to Day $dayNumber",
                        icon = Icons.Rounded.Add,
                        enabled = title.trim().length >= 2 && stops.size < 60,
                        onClick = {
                            val next = stops + TripItineraryStop(
                                id = UUID.randomUUID().toString().take(8),
                                dayNumber = dayNumber,
                                timeLabel = timeLabel.trim(),
                                title = title.trim(),
                                locationLabel = location.trim(),
                                addedByUid = currentUserId
                            )
                            timeLabel = ""
                            title = ""
                            location = ""
                            onSaveStops(next)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("itinerary_add_button")
                    )
                }
            }
        }
    }
}
