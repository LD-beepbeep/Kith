package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatThread
import com.example.data.model.CircleMember
import com.example.data.model.FeedPost
import com.example.ui.CircleSpaceData
import java.util.Locale

private enum class GlobalSearchFilter(val label: String) {
    ALL("All"),
    POSTS("Posts"),
    CHATS("Chats"),
    PLANS("Plans"),
    FRIENDS("Friends")
}

private sealed class SearchHit(val key: String) {
    data class PostHit(val post: FeedPost) : SearchHit("post_${post.id}")
    data class ChatHit(val thread: ChatThread) : SearchHit("chat_${thread.id}")
    data class PlanHit(
        val id: String,
        val section: String,
        val title: String,
        val subtitle: String,
        val icon: ImageVector
    ) : SearchHit("plan_${section}_$id")
    data class FriendHit(val member: CircleMember) : SearchHit("friend_${member.userId}")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KithGlobalSearchSheet(
    space: CircleSpaceData,
    onOpenFeed: () -> Unit,
    onOpenChatThread: (String) -> Unit,
    onOpenPlansSection: (String) -> Unit,
    onOpenFriend: (CircleMember) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(GlobalSearchFilter.ALL) }
    var previewPost by remember { mutableStateOf<FeedPost?>(null) }
    var zoomingPayload by remember { mutableStateOf<Pair<String, String>?>(null) }

    val needle = query.trim().lowercase(Locale.ROOT)
    val allHits = remember(space, needle, filter) {
        val out = mutableListOf<SearchHit>()
        fun matches(vararg values: String?): Boolean =
            needle.isEmpty() || values.any { !it.isNullOrBlank() && it.lowercase(Locale.ROOT).contains(needle) }

        if (filter == GlobalSearchFilter.ALL || filter == GlobalSearchFilter.POSTS) {
            val now = System.currentTimeMillis()
            space.posts
                .filter { it.isVisible(now) }
                .filter { matches(it.caption, it.authorName, it.locationLabel, it.trackTitle, it.trackArtist) }
                .take(if (needle.isEmpty()) 4 else 20)
                .forEach { out += SearchHit.PostHit(it) }
        }
        if (filter == GlobalSearchFilter.ALL || filter == GlobalSearchFilter.CHATS) {
            space.threads
                .filter { matches(it.title, it.description, it.lastMessageText, it.lastSenderName) }
                .take(if (needle.isEmpty()) 4 else 20)
                .forEach { out += SearchHit.ChatHit(it) }
        }
        if (filter == GlobalSearchFilter.ALL || filter == GlobalSearchFilter.PLANS) {
            space.events
                .filter { matches(it.title, it.description, it.locationName, it.creatorName) }
                .take(if (needle.isEmpty()) 4 else 15)
                .forEach { ev ->
                    val dateLabel = if (ev.eventDateEpochMs > 0L) formatEventDateTime(ev.eventDateEpochMs) else ev.locationName
                    out += SearchHit.PlanHit(
                        id = ev.id,
                        section = "CALENDAR",
                        title = ev.title,
                        subtitle = listOfNotNull(dateLabel.takeIf { it.isNotBlank() }, ev.locationName.takeIf { it.isNotBlank() }).distinct().joinToString(" · "),
                        icon = Icons.Rounded.CalendarMonth
                    )
                }
            space.polls
                .filter { matches(it.question, it.category, it.options.joinToString(" ")) }
                .take(if (needle.isEmpty()) 2 else 10)
                .forEach { p ->
                    out += SearchHit.PlanHit(
                        id = p.id,
                        section = "POLLS",
                        title = p.question,
                        subtitle = "Poll · ${p.options.size} options",
                        icon = Icons.Rounded.HowToVote
                    )
                }
            space.bucketList
                .filter { matches(it.title, it.description, it.locationName) }
                .take(if (needle.isEmpty()) 2 else 10)
                .forEach { b ->
                    out += SearchHit.PlanHit(
                        id = b.id,
                        section = "BUCKET",
                        title = b.title,
                        subtitle = if (b.completed) "Done · Bucket list" else "Bucket list",
                        icon = Icons.Rounded.StarOutline
                    )
                }
            space.countdowns
                .filter { matches(it.title, it.note) }
                .take(if (needle.isEmpty()) 2 else 10)
                .forEach { cd ->
                    out += SearchHit.PlanHit(
                        id = cd.id,
                        section = "COUNTDOWNS",
                        title = cd.title,
                        subtitle = cd.categoryEnum().label,
                        icon = Icons.Rounded.Timer
                    )
                }
        }
        if (filter == GlobalSearchFilter.ALL || filter == GlobalSearchFilter.FRIENDS) {
            space.members
                .filter { matches(it.displayName, it.handle, it.bio, it.locationLabel, it.interests.joinToString(" ")) }
                .take(if (needle.isEmpty()) 4 else 20)
                .forEach { out += SearchHit.FriendHit(it) }
        }
        out
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp, max = 640.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Search ${space.circle.name}",
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close search")
                }
            }

            KithTextField(
                value = query,
                onValueChange = { query = it },
                label = "Search posts, chats, plans, friends",
                leadingIcon = Icons.Rounded.Search,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GlobalSearchFilter.entries, key = { it.name }) { option ->
                    KithTonalPill(
                        text = option.label,
                        selected = filter == option,
                        onClick = { filter = option },
                        modifier = Modifier.testTag("search_filter_${option.name.lowercase(Locale.US)}")
                    )
                }
            }

            if (allHits.isEmpty()) {
                KithEmptyState(
                    icon = Icons.Rounded.Search,
                    title = "No matches found",
                    subtitle = if (needle.isNotBlank()) "Try a shorter word or switch tabs above." else "Your circle's posts, chats, and plans will appear here."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(allHits, key = { it.key }) { hit ->
                        when (hit) {
                            is SearchHit.PostHit -> {
                                val p = hit.post
                                SearchResultRow(
                                    icon = Icons.Rounded.PhotoLibrary,
                                    title = p.caption.ifBlank { p.trackTitle ?: "${p.mediaTypeEnum().label} by ${p.authorName}" },
                                    subtitle = listOfNotNull("Post · ${p.authorName}", p.locationLabel?.takeIf { it.isNotBlank() }).joinToString(" · "),
                                    tag = "search_hit_post_${p.id}",
                                    onClick = { previewPost = p }
                                )
                            }
                            is SearchHit.ChatHit -> {
                                val t = hit.thread
                                SearchResultRow(
                                    icon = Icons.Rounded.ChatBubbleOutline,
                                    title = t.title,
                                    subtitle = t.lastMessageText.ifBlank { if (t.isGroup()) "Group chat" else "Direct message" },
                                    tag = "search_hit_chat_${t.id}",
                                    onClick = {
                                        onDismiss()
                                        onOpenChatThread(t.id)
                                    }
                                )
                            }
                            is SearchHit.PlanHit -> {
                                SearchResultRow(
                                    icon = hit.icon,
                                    title = hit.title,
                                    subtitle = hit.subtitle,
                                    tag = "search_hit_plan_${hit.id}",
                                    onClick = {
                                        onDismiss()
                                        onOpenPlansSection(hit.section)
                                    }
                                )
                            }
                            is SearchHit.FriendHit -> {
                                val m = hit.member
                                SearchResultRow(
                                    icon = Icons.Rounded.Person,
                                    title = m.displayName,
                                    subtitle = listOfNotNull(m.handle.takeIf { it.isNotBlank() }, m.locationLabel?.takeIf { it.isNotBlank() }).joinToString(" · ").ifBlank { "Friend" },
                                    tag = "search_hit_friend_${m.userId}",
                                    onClick = {
                                        onDismiss()
                                        onOpenFriend(m)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewPost?.let { post ->
        AlertDialog(
            onDismissRequest = { previewPost = null },
            title = { Text(post.authorName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!post.mediaPreviewB64.isNullOrBlank()) {
                        Base64Photo(
                            base64 = post.mediaPreviewB64,
                            contentDescription = post.caption.ifBlank { "Post media" },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { zoomingPayload = post.mediaPreviewB64 to post.caption.ifBlank { post.authorName } }
                        )
                    }
                    if (post.caption.isNotBlank()) {
                        Text(post.caption, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (!post.locationLabel.isNullOrBlank()) {
                        Text(post.locationLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        previewPost = null
                        onDismiss()
                        onOpenFeed()
                    }
                ) { Text("Open feed") }
            },
            dismissButton = {
                TextButton(onClick = { previewPost = null }) { Text("Close") }
            }
        )
    }

    zoomingPayload?.let { (payload, title) ->
        ZoomablePhotoDialog(
            photoPayload = payload,
            title = title,
            onDismiss = { zoomingPayload = null }
        )
    }
}

@Composable
private fun SearchResultRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
