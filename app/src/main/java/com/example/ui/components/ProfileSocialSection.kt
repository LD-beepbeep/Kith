package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SocialLinksHelper
import com.example.data.SocialPlatform
import com.example.data.SocialStatPreview

const val MAX_TOP_SOCIAL_LINKS = 3

/**
 * In the link editor, show Email, Phone, Instagram, and Spotify first.
 * Everything else sits cleanly under "More platforms".
 */
private val PRIMARY_EDITOR_PLATFORMS = listOf(
    SocialPlatform.EMAIL,
    SocialPlatform.PHONE,
    SocialPlatform.INSTAGRAM,
    SocialPlatform.SPOTIFY
)

@Composable
fun ExpandableBioText(
    bio: String,
    modifier: Modifier = Modifier,
    collapsedMaxLines: Int = 2
) {
    if (bio.isBlank()) return
    var expanded by remember(bio) { mutableStateOf(false) }
    var isOverflowing by remember(bio) { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = bio,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (expanded) 10 else collapsedMaxLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                if (!expanded) isOverflowing = result.hasVisualOverflow || bio.length > 90
            }
        )
        if (isOverflowing || expanded) {
            Text(
                text = if (expanded) "Less" else "More",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp)
            )
        }
    }
}

private fun iconForPlatform(platform: SocialPlatform): ImageVector = when (platform) {
    SocialPlatform.GITHUB -> Icons.Rounded.Code
    SocialPlatform.STEAM, SocialPlatform.CHESS, SocialPlatform.TWITCH -> Icons.Rounded.SportsEsports
    SocialPlatform.LISTENBRAINZ, SocialPlatform.LASTFM, SocialPlatform.SPOTIFY -> Icons.Rounded.Headphones
    SocialPlatform.YOUTUBE -> Icons.Rounded.PlayArrow
    SocialPlatform.REDDIT, SocialPlatform.DISCORD -> Icons.Rounded.Forum
    SocialPlatform.INSTAGRAM, SocialPlatform.FACEBOOK -> Icons.Rounded.AlternateEmail
    SocialPlatform.EMAIL -> Icons.Rounded.Email
    SocialPlatform.PHONE -> Icons.Rounded.Phone
}

private fun shortDisplayHandle(platform: SocialPlatform, raw: String): String {
    val clean = raw.trim()
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .trimEnd('/')
    return when {
        platform == SocialPlatform.STEAM && clean.contains("steamcommunity.com/") ->
            clean.substringAfterLast('/')
        platform == SocialPlatform.GITHUB && clean.contains("github.com/") ->
            clean.substringAfter("github.com/").substringBefore('/')
        platform == SocialPlatform.CHESS && clean.contains("chess.com/member/") ->
            clean.substringAfter("chess.com/member/").substringBefore('/')
        clean.contains('/') && platform != SocialPlatform.EMAIL && platform != SocialPlatform.PHONE ->
            clean.substringAfterLast('/')
        else -> raw.trim()
    }.ifBlank { raw.trim() }
}

/**
 * Encodes links strictly putting the user's starred Top 3 platforms first,
 * followed by all remaining non-blank links in order.
 */
fun encodeSocialLinksWithStars(
    values: Map<SocialPlatform, String>,
    starred: List<SocialPlatform>
): List<String> {
    val ordered = linkedMapOf<SocialPlatform, String>()
    starred.take(MAX_TOP_SOCIAL_LINKS).forEach { p ->
        val v = values[p]?.trim().orEmpty()
        if (v.isNotBlank()) ordered[p] = v
    }
    values.forEach { (p, raw) ->
        val v = raw.trim()
        if (v.isNotBlank() && p !in ordered) ordered[p] = v
    }
    return SocialLinksHelper.encode(ordered)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialLinksDisplaySection(
    socialLinksRaw: List<String>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val links = remember(socialLinksRaw) { SocialLinksHelper.decode(socialLinksRaw) }
    if (links.isEmpty()) return

    val liveStats = remember(socialLinksRaw) { mutableStateMapOf<SocialPlatform, SocialStatPreview>() }
    var showMore by remember { mutableStateOf(false) }

    LaunchedEffect(links) {
        links.forEach { (platform, handle) ->
            if (platform.supportsLiveLookup) {
                SocialLinksHelper.fetchPublicStats(platform, handle)?.let { preview ->
                    liveStats[platform] = preview
                }
            }
        }
    }

    // Strictly show the user's chosen Top 3 links immediately; tuck everything else under "More"
    val allEntries = links.entries.toList()
    val topEntries = allEntries.take(MAX_TOP_SOCIAL_LINKS)
    val extraEntries = allEntries.drop(MAX_TOP_SOCIAL_LINKS)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Links",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${links.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                topEntries.forEach { (platform, value) ->
                    val stat = liveStats[platform]
                    val handle = shortDisplayHandle(platform, value)
                    val url = SocialLinksHelper.profileUrlFor(platform, value)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        onClick = { openOrCopySocial(context, platform, value) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = iconForPlatform(platform),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (platform == SocialPlatform.EMAIL || platform == SocialPlatform.PHONE) handle
                                    else "${platform.label} · $handle",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (stat != null) {
                                    Text(
                                        text = stat.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (url != null) Icons.Rounded.OpenInNew else Icons.Rounded.ContentCopy,
                                contentDescription = "Open ${platform.label}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            if (extraEntries.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showMore = !showMore }
                        .padding(vertical = 2.dp)
                        .testTag("profile_links_more_toggle"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showMore) "Show less" else "More (${extraEntries.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (showMore) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                AnimatedVisibility(visible = showMore) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        extraEntries.forEach { (platform, value) ->
                            SocialCompactPill(
                                platform = platform,
                                value = value,
                                onClick = { openOrCopySocial(context, platform, value) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialCompactPill(
    platform: SocialPlatform,
    value: String,
    onClick: () -> Unit
) {
    val shortVal = shortDisplayHandle(platform, value)
    val url = SocialLinksHelper.profileUrlFor(platform, value)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = iconForPlatform(platform),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (platform == SocialPlatform.EMAIL || platform == SocialPlatform.PHONE) shortVal
                else "${platform.label} · $shortVal",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = if (url != null) Icons.Rounded.OpenInNew else Icons.Rounded.ContentCopy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
fun SocialLinksEditorCard(
    values: Map<SocialPlatform, String>,
    starred: List<SocialPlatform>,
    onValueChange: (SocialPlatform, String) -> Unit,
    onToggleStar: (SocialPlatform) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var showMorePlatforms by remember { mutableStateOf(false) }
    val filledCount = values.values.count { it.isNotBlank() }

    val primarySet = remember { PRIMARY_EDITOR_PLATFORMS.toSet() }
    val secondaryList = remember { SocialPlatform.entries.filter { it !in primarySet } }

    KithSurfaceCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Links & Platforms",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (filledCount > 0) "$filledCount connected · Star up to $MAX_TOP_SOCIAL_LINKS (${starred.size}/$MAX_TOP_SOCIAL_LINKS)"
                            else "Star up to $MAX_TOP_SOCIAL_LINKS to feature on your profile",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand"
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PRIMARY_EDITOR_PLATFORMS.forEach { platform ->
                        SocialLinkInputRow(
                            platform = platform,
                            value = values[platform].orEmpty(),
                            isStarred = platform in starred,
                            onValueChange = { onValueChange(platform, it) },
                            onToggleStar = { onToggleStar(platform) }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showMorePlatforms = !showMorePlatforms }
                            .padding(vertical = 4.dp)
                            .testTag("edit_links_more_toggle"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showMorePlatforms) "Hide extra platforms" else "More platforms (${secondaryList.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            if (showMorePlatforms) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    AnimatedVisibility(visible = showMorePlatforms) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            secondaryList.forEach { platform ->
                                SocialLinkInputRow(
                                    platform = platform,
                                    value = values[platform].orEmpty(),
                                    isStarred = platform in starred,
                                    onValueChange = { onValueChange(platform, it) },
                                    onToggleStar = { onToggleStar(platform) }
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
private fun SocialLinkInputRow(
    platform: SocialPlatform,
    value: String,
    isStarred: Boolean,
    onValueChange: (String) -> Unit,
    onToggleStar: () -> Unit
) {
    val hasValue = value.isNotBlank()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        KithTextField(
            value = value,
            onValueChange = onValueChange,
            label = if (platform.supportsLiveLookup) "${platform.label} (live stats)" else platform.label,
            placeholder = platform.placeholder,
            leadingIcon = iconForPlatform(platform),
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onToggleStar,
            enabled = hasValue,
            modifier = Modifier.testTag("star_link_${platform.key}")
        ) {
            Icon(
                imageVector = if (isStarred && hasValue) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = if (isStarred) "Remove ${platform.label} from Top 3" else "Pin ${platform.label} to Top 3",
                tint = when {
                    !hasValue -> MaterialTheme.colorScheme.outlineVariant
                    isStarred -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

private fun openOrCopySocial(context: Context, platform: SocialPlatform, rawValue: String) {
    val url = SocialLinksHelper.profileUrlFor(platform, rawValue)
    if (url != null) {
        val opened = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
        if (opened) return
    }
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(platform.label, rawValue))
    KithNoticeBus.success("${platform.label} copied")
}
