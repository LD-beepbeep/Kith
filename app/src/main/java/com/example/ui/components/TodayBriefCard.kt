package com.example.ui.components

import androidx.compose.runtime.remember

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TodayBriefSnapshot
import com.example.data.UpcomingBirthday
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TodayBriefCard(
    circleName: String,
    snapshot: TodayBriefSnapshot,
    onOpenPlans: (section: String) -> Unit,
    onScrollToPosts: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenFriendBirthday: (UpcomingBirthday) -> Unit = { onOpenPlans("COUNTDOWNS") },
    trailingHeaderAction: (@Composable () -> Unit)? = null
) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    val dateHeader = rememberDateHeader()

    KithSurfaceCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("today_brief_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Today in $circleName",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = dateHeader,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    trailingHeaderAction?.invoke()
                    if (!snapshot.isQuietDay) {
                        IconButton(
                            onClick = { expanded = !expanded },
                            modifier = Modifier.testTag("today_brief_toggle")
                        ) {
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (expanded) "Collapse today brief" else "Expand today brief",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (snapshot.isQuietDay) {
                val nextLabel = remember(snapshot.nextConfirmedEvent) {
                    snapshot.nextConfirmedEvent?.let { ev ->
                        val timeFmt = briefShortDateTl.get()?.format(Date(ev.eventDateEpochMs)).orEmpty()
                        "All quiet today · Next up: ${ev.title} ($timeFmt)"
                    } ?: "All quiet today — share a moment or propose something."
                }
                Text(
                    text = nextLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (snapshot.nextConfirmedEvent != null) onOpenPlans("CALENDAR")
                            else onScrollToPosts()
                        }
                        .padding(vertical = 4.dp)
                        .testTag("today_brief_quiet_text")
                )
            } else {
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                    exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        if (snapshot.happeningToday.isNotEmpty()) {
                            val first = snapshot.happeningToday.first()
                            val time = remember(first.eventDateEpochMs) {
                                briefTimeTl.get()?.format(Date(first.eventDateEpochMs)).orEmpty()
                            }
                            val extra = if (snapshot.happeningToday.size > 1) " (+${snapshot.happeningToday.size - 1})" else ""
                            BriefRow(
                                icon = Icons.Rounded.CalendarToday,
                                label = "Today: ${first.title} at $time$extra",
                                tag = "brief_row_today",
                                onClick = { onOpenPlans("CALENDAR") }
                            )
                        }
                        if (snapshot.unansweredPolls.isNotEmpty()) {
                            val first = snapshot.unansweredPolls.first()
                            val count = snapshot.unansweredPolls.size
                            BriefRow(
                                icon = Icons.Rounded.HowToVote,
                                label = if (count == 1) "Unanswered poll: ${first.question}" else "$count unanswered polls waiting",
                                tag = "brief_row_polls",
                                onClick = { onOpenPlans("POLLS") }
                            )
                        }
                        if (snapshot.activeProposals.isNotEmpty()) {
                            val first = snapshot.activeProposals.first()
                            val datesCount = first.proposedDateEpochs.size
                            val detail = if (datesCount > 0) " · $datesCount dates" else ""
                            BriefRow(
                                icon = Icons.Rounded.Schedule,
                                label = "Proposal: ${first.title}$detail",
                                tag = "brief_row_proposals",
                                onClick = { onOpenPlans("CALENDAR") }
                            )
                        }
                        if (snapshot.upcomingWeekend.isNotEmpty()) {
                            val first = snapshot.upcomingWeekend.first()
                            val dayFmt = remember(first.eventDateEpochMs) {
                                briefDayTimeTl.get()?.format(Date(first.eventDateEpochMs)).orEmpty()
                            }
                            BriefRow(
                                icon = Icons.Rounded.Weekend,
                                label = "This weekend: ${first.title} ($dayFmt)",
                                tag = "brief_row_weekend",
                                onClick = { onOpenPlans("CALENDAR") }
                            )
                        }
                        if (snapshot.recentFriendSharesCount > 0) {
                            val c = snapshot.recentFriendSharesCount
                            BriefRow(
                                icon = Icons.Rounded.PhotoLibrary,
                                label = "$c new friend ${if (c == 1) "share" else "shares"} since you checked in",
                                tag = "brief_row_shares",
                                onClick = onScrollToPosts
                            )
                        }
                        if (snapshot.upcomingBirthdays.isNotEmpty()) {
                            snapshot.upcomingBirthdays.take(3).forEachIndexed { idx, b ->
                                val whenText = when (b.daysAway) {
                                    0 -> "today"
                                    1 -> "tomorrow"
                                    else -> "in ${b.daysAway} days"
                                }
                                val label = if (b.daysAway == 0) {
                                    "Birthday today: ${b.title}"
                                } else {
                                    "Birthday: ${b.title} $whenText"
                                }
                                BriefRow(
                                    icon = Icons.Rounded.Cake,
                                    label = label,
                                    tag = if (idx == 0) "brief_row_birthdays" else "brief_row_birthday_$idx",
                                    onClick = { onOpenFriendBirthday(b) }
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
private fun BriefRow(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp)
        )
    }
}

private val briefShortDateTl = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue() = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
}
private val briefTimeTl = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue() = SimpleDateFormat("h:mm a", Locale.getDefault())
}
private val briefDayTimeTl = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue() = SimpleDateFormat("EEE h:mm a", Locale.getDefault())
}

@Composable
private fun rememberDateHeader(): String = remember {
    briefShortDateTl.get()?.format(Date()).orEmpty()
}
