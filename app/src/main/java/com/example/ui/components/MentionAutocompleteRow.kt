package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CircleMember

/**
 * Shows inline @mention suggestions whenever the user types "@query" at the end of a caption.
 */
@Composable
fun MentionAutocompleteRow(
    text: String,
    members: List<CircleMember>,
    currentUserId: String,
    onInsertMention: (updatedText: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeQuery = remember(text) { extractTrailingMentionQuery(text) }
    val suggestions = remember(activeQuery, members, currentUserId) {
        if (activeQuery == null) emptyList()
        else members.filter { m ->
            m.userId != currentUserId && (
                activeQuery.isEmpty() ||
                    m.displayName.lowercase().contains(activeQuery) ||
                    m.handle.lowercase().contains(activeQuery)
                )
        }.take(8)
    }

    if (suggestions.isEmpty() || activeQuery == null) return

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("mention_autocomplete_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(suggestions, key = { it.userId }) { member ->
            val tagHandle = member.handle.trim().removePrefix("@").takeIf { it.isNotBlank() }
                ?: member.displayName.trim().substringBefore(" ").lowercase()
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable {
                        val atIndex = text.lastIndexOf('@')
                        if (atIndex >= 0) {
                            val updated = text.substring(0, atIndex) + "@$tagHandle "
                            onInsertMention(updated)
                        }
                    }
                    .testTag("mention_chip_${member.userId}")
            ) {
                Row(
                    modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FriendAvatarBubble(
                        iconKey = member.avatarEmoji,
                        photoB64 = member.avatarPhotoB64,
                        size = 24.dp,
                        isFreeNow = member.isFreeNow()
                    )
                    Text(
                        text = "@$tagHandle",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

private fun extractTrailingMentionQuery(text: String): String? {
    val atIndex = text.lastIndexOf('@')
    if (atIndex < 0) return null
    if (atIndex > 0 && !text[atIndex - 1].isWhitespace()) return null
    val after = text.substring(atIndex + 1)
    if (after.contains(' ') || after.contains('\n')) return null
    return after.lowercase()
}

private val MENTION_REGEX = Regex("@([A-Za-z0-9._-]+)")

@Composable
fun MentionClickableText(
    text: String,
    members: List<CircleMember>,
    onTapMember: (CircleMember) -> Unit,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val annotated = remember(text, members, primaryColor, color) {
        androidx.compose.ui.text.buildAnnotatedString {
            var cursor = 0
            for (match in MENTION_REGEX.findAll(text)) {
                val start = match.range.first
                val end = match.range.last + 1
                if (start > cursor) {
                    append(text.substring(cursor, start))
                }
                val token = match.groupValues[1].lowercase()
                val matchedMember = members.firstOrNull { m ->
                    val h = m.handle.trim().removePrefix("@").lowercase()
                    val first = m.displayName.trim().substringBefore(" ").lowercase()
                    h == token || (first.isNotBlank() && first == token)
                }
                if (matchedMember != null) {
                    pushLink(
                        androidx.compose.ui.text.LinkAnnotation.Clickable(
                            tag = "mention_${matchedMember.userId}",
                            styles = androidx.compose.ui.text.TextLinkStyles(
                                style = androidx.compose.ui.text.SpanStyle(
                                    color = primaryColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            ),
                            linkInteractionListener = { onTapMember(matchedMember) }
                        )
                    )
                    append(match.value)
                    pop()
                } else {
                    append(match.value)
                }
                cursor = end
            }
            if (cursor < text.length) {
                append(text.substring(cursor))
            }
        }
    }
    Text(
        text = annotated,
        style = style.copy(color = color),
        modifier = modifier
    )
}

