package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MusicTrack
import com.example.data.OnThisDaySummary
import com.example.data.model.CircleMember
import com.example.data.model.DailySongEntry
import com.example.ui.theme.LocalKithExtendedColors
import com.example.ui.theme.LocalKithReducedMotion
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun OnThisDayBanner(
    summary: OnThisDaySummary,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extColors = LocalKithExtendedColors.current
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        color = extColors.amberBg.copy(alpha = 0.65f),
        border = BorderStroke(0.8.dp, extColors.amberInk.copy(alpha = 0.22f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("on_this_day_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = extColors.amberBg,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = extColors.amberInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "On this day · ${summary.dateLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = extColors.amberInk.copy(alpha = 0.8f)
                )
                Text(
                    text = "${summary.headline} · ${summary.items.size} ${if (summary.items.size == 1) "memory" else "memories"}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = extColors.amberInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Open",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = extColors.amberInk
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnThisDaySheet(
    summary: OnThisDaySummary,
    onDismiss: () -> Unit
) {
    val extColors = LocalKithExtendedColors.current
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
                .testTag("on_this_day_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("On this day", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${summary.dateLabel} · ${summary.headline}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close flashbacks")
                }
            }

            summary.items.forEach { item ->
                KithSurfaceCard(
                    contentPadding = PaddingValues(14.dp),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!item.photoB64.isNullOrBlank()) {
                            Base64Photo(
                                base64 = item.photoB64,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = extColors.amberBg,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = extColors.amberInk,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = item.kind.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.subtitle,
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

fun songOfTheDayUsesAccent(hasMineToday: Boolean, hasOthersToday: Boolean): Boolean =
    !hasMineToday || hasOthersToday

@Composable
fun SongOfTheDayIconButton(
    hasMineToday: Boolean,
    hasOthersToday: Boolean,
    songCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val useAccent = songOfTheDayUsesAccent(hasMineToday, hasOthersToday)
    val iconTint = if (useAccent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .testTag("song_of_the_day_icon_button")
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = when {
                hasOthersToday -> "Song of the day ($songCount shared today)"
                hasMineToday -> "Song of the day (shared)"
                else -> "Song of the day (add today's song)"
            },
            tint = iconTint,
            modifier = Modifier
                .size(20.dp)
                .testTag(if (useAccent) "sotd_icon_accent" else "sotd_icon_muted")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongOfTheDaySheet(
    todaySongs: List<Pair<CircleMember, DailySongEntry>>,
    currentUserId: String,
    isBusy: Boolean,
    onSaveSong: (DailySongEntry?) -> Unit,
    onDismiss: () -> Unit,
    recentSongsByDay: List<Pair<String, List<Pair<CircleMember, DailySongEntry>>>> = emptyList()
) {
    val context = LocalContext.current
    val reducedMotion = LocalKithReducedMotion.current
    val todayKey = remember { DailySongEntry.todayKey() }
    val dayKeys = remember { DailySongEntry.recentDayKeys(3).reversed() } // 2 days ago, Yesterday, Today
    val songsByDay = remember(recentSongsByDay, todaySongs, todayKey) {
        buildMap<String, List<Pair<CircleMember, DailySongEntry>>> {
            recentSongsByDay.forEach { (k, list) -> put(k, list) }
            if (todaySongs.isNotEmpty() || !containsKey(todayKey)) {
                put(todayKey, todaySongs)
            }
        }
    }
    var selectedDayKey by remember { mutableStateOf(todayKey) }
    var showDropForm by remember { mutableStateOf(todaySongs.none { it.first.userId == currentUserId }) }
    var selectedTrack by remember { mutableStateOf<MusicTrack?>(null) }
    var note by remember { mutableStateOf("") }
    val mySong = todaySongs.firstOrNull { it.first.userId == currentUserId }?.second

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
                .testTag("song_of_the_day_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Song of the day", style = MaterialTheme.typography.headlineSmall)
                    val selectedLabel = DailySongEntry.daySectionLabel(selectedDayKey)
                    val selectedDateText = remember(selectedDayKey) { formatSongShortDate(selectedDayKey) }
                    Text(
                        text = if (selectedDayKey == todayKey) {
                            "$selectedLabel · $selectedDateText"
                        } else {
                            "$selectedLabel · $selectedDateText"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close song of the day")
                }
            }

            // Top 3-day nav bar: 2 days ago · Yesterday · Today
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sotd_day_nav_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    dayKeys.forEach { dayKey ->
                        val isSelected = selectedDayKey == dayKey
                        val hasSongs = songsByDay[dayKey].orEmpty().isNotEmpty()
                        val tabTitle = DailySongEntry.daySectionLabel(dayKey)
                        val tabDate = remember(dayKey) { formatSongShortDate(dayKey) }
                        Surface(
                            onClick = { selectedDayKey = dayKey },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerLowest
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = if (isSelected) BorderStroke(
                                0.8.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            ) else null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sotd_day_tab_$dayKey")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                                modifier = Modifier
                                    .padding(vertical = 8.dp, horizontal = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = tabTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (hasSongs) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                )
                                        )
                                    }
                                }
                                Text(
                                    text = tabDate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = selectedDayKey,
                transitionSpec = {
                    if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    else fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                },
                label = "sotd_day_content"
            ) { activeDayKey ->
                val isToday = activeDayKey == todayKey
                val songsForDay = songsByDay[activeDayKey].orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (songsForDay.isNotEmpty()) {
                        KithSurfaceCard(
                            contentPadding = PaddingValues(14.dp),
                            shape = RoundedCornerShape(20.dp),
                            containerColor = if (isToday) MaterialTheme.colorScheme.surfaceContainerLowest
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sotd_day_header_$activeDayKey")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                songsForDay.forEachIndexed { idx, (member, song) ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            thickness = 0.6.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = song.spotifyUrl.isNotBlank()) {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(song.spotifyUrl))
                                                    )
                                                }
                                            }
                                    ) {
                                        if (song.artUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = song.artUrl,
                                                contentDescription = song.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.size(46.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Rounded.MusicNote,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                text = song.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    if (song.artist.isNotBlank()) {
                                                        append(song.artist)
                                                        append(" · ")
                                                    }
                                                    append(member.displayName)
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (song.note.isNotBlank()) {
                                                Text(
                                                    text = song.note,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (isToday && member.userId == currentUserId) {
                                            IconButton(
                                                onClick = { onSaveSong(null) },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("sotd_remove_mine_button")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove my song",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else if (song.spotifyUrl.isNotBlank()) {
                                            Icon(
                                                Icons.Rounded.OpenInNew,
                                                contentDescription = "Open track",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (!isToday) {
                        KithSurfaceCard(
                            contentPadding = PaddingValues(16.dp),
                            shape = RoundedCornerShape(20.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sotd_empty_day_$activeDayKey")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "No songs dropped on ${formatSongShortDate(activeDayKey)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = { selectedDayKey = todayKey }) {
                                    Text("Jump to Today")
                                }
                            }
                        }
                    }

                    if (!isToday && songsForDay.isNotEmpty()) {
                        KithSecondaryButton(
                            text = "Jump to Today",
                            icon = Icons.Rounded.MusicNote,
                            onClick = { selectedDayKey = todayKey },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (isToday && !showDropForm) {
                        KithSecondaryButton(
                            text = if (mySong != null) "Change my song" else "Drop my song",
                            icon = Icons.Rounded.MusicNote,
                            onClick = { showDropForm = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (isToday) {
                        KithSurfaceCard(
                            contentPadding = PaddingValues(14.dp),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (mySong != null) "Replace your track" else "Drop today's track",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                DeezerMusicSearchPicker(
                                    onTrackSelected = { track -> selectedTrack = track },
                                    selectedTrackTitle = selectedTrack?.title,
                                    label = "Search song or artist"
                                )
                        selectedTrack?.let { track ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sotd_selected_track")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!track.coverUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = track.coverUrl,
                                            contentDescription = track.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Rounded.LibraryMusic,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { selectedTrack = null },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Clear track",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        KithTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = "Why this song? (optional)",
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sotd_note_input")
                        )
                        val pick = selectedTrack
                        KithPrimaryButton(
                            text = if (mySong != null) "Update my song" else "Share for today",
                            isLoading = isBusy,
                            enabled = !isBusy && pick != null,
                            onClick = {
                                val track = pick ?: return@KithPrimaryButton
                                val trackUrl = track.externalUrl.ifBlank {
                                    if (track.id.isNotBlank()) "https://www.deezer.com/track/${track.id}" else ""
                                }
                                onSaveSong(
                                    DailySongEntry(
                                        dayKey = DailySongEntry.todayKey(),
                                        title = track.title,
                                        artist = track.artist,
                                        spotifyUrl = trackUrl,
                                        artUrl = track.coverUrl.orEmpty(),
                                        note = note.trim()
                                    )
                                )
                                selectedTrack = null
                                note = ""
                                showDropForm = false
                            },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sotd_save_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatSongShortDate(dayKey: String): String {
    val parts = dayKey.split("-")
    if (parts.size == 3) {
        val year = parts[0].toIntOrNull()
        val month = parts[1].toIntOrNull()
        val day = parts[2].toIntOrNull()
        if (year != null && month != null && day != null && month in 1..12) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month - 1)
                set(Calendar.DAY_OF_MONTH, day)
            }
            return SimpleDateFormat("MMM d", Locale.getDefault()).format(cal.time)
        }
    }
    return dayKey
}
