package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

const val KITH_WEB_URL = "https://ld-beepbeep.github.io/Kith-WEB/"

private data class FaqItem(val question: String, val answer: String)

private val KITH_FAQS = listOf(
    FaqItem(
        "How do I invite friends or family to a circle?",
        "Tap your circle name at the top, open Circle settings, and share the invite code or QR code. Anyone who joins only sees the people, chats, plans, and map inside that circle."
    ),
    FaqItem(
        "Do I still get notifications from my other circles?",
        "Yes. Kith watches all of your joined circles in the background, so you'll receive alerts for new messages, moments, polls, and \"Free now\" pings even while viewing a different circle. Tapping a notification opens that exact circle."
    ),
    FaqItem(
        "What happens when I delete a post, photo, or story?",
        "It's removed immediately from Kith for everyone in the circle, and Kith also cleans up its uploaded media from cloud storage. Recent uploads within 10 minutes delete right away; older media cleans up automatically once your delete endpoint is configured."
    ),
    FaqItem(
        "Why are videos compressed to 480p in the background?",
        "Raw phone videos can easily hit 30+ MB for just 10 seconds. Compressing to a crisp 480p clip in the background makes uploads fast, saves mobile data, keeps you inside the free storage limits, and lets you keep browsing while it posts."
    ),
    FaqItem(
        "Who can see my location, home address, and battery?",
        "Only members of your active circle, and only for the items you explicitly turn on. You can hide your live check-in, turn off home sharing, or disable battery % anytime from the Map or Edit Profile."
    ),
    FaqItem(
        "Can I use Kith on a laptop or browser?",
        "Yes—tap the Kith Web card right above to open ld-beepbeep.github.io/Kith-WEB from any desktop or mobile browser."
    ),
    FaqItem(
        "How do stories, drafts, and disappearing posts work?",
        "Posted stories disappear automatically after 24 hours. Before posting, you can save up to 3 story drafts (including photo or video) locally for 30 days. Regular feed posts can also be set to auto-expire between 2 and 50 days under Advanced settings."
    ),
    FaqItem(
        "How do favorite bands and song previews work?",
        "Add up to 8 favorite bands or artists straight from Edit Profile—they appear cleanly on your profile in every circle. Spinning songs and story/post music play short audio previews right inside Kith."
    ),
    FaqItem(
        "How does splitting bills and settling up work?",
        "Open any plan, tap Add bill, enter the total, pick who paid, and choose Going or All. Kith tracks each person's share, sends friendly reminders, and rolls everything into the Debts tab so you can settle balances in one tap."
    ),
    FaqItem(
        "Why isn't the camera, microphone, or a notification working?",
        "Open your phone's Android Settings → Apps → Kith → Permissions and confirm Camera, Microphone, Location, and Notifications are allowed. Also make sure Kith isn't restricted by battery optimization if background alerts seem delayed."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KithFaqSheet(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var expandedIndex by remember { mutableStateOf<Int?>(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberKithLockedSheetState(),
        dragHandle = { KithSheetDragHandle(onDismiss = onDismiss) },
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "FAQ & Help",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Quick answers about how Kith works.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                onClick = {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(KITH_WEB_URL)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }.onFailure {
                        KithNoticeBus.error("Could not open Kith Web.")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kith Web",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "ld-beepbeep.github.io/Kith-WEB",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = "Open Kith Web",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    KITH_FAQS.forEachIndexed { idx, faq ->
                        val isOpen = expandedIndex == idx
                        Surface(
                            onClick = { expandedIndex = if (isOpen) null else idx },
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = faq.question,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    )
                                    Icon(
                                        imageVector = if (isOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (isOpen) "Collapse" else "Expand",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                AnimatedVisibility(
                                    visible = isOpen,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    Text(
                                        text = faq.answer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                        if (idx < KITH_FAQS.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
