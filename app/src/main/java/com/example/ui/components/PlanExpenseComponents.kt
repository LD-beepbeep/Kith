package com.example.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import com.example.data.model.DebtBalance
import com.example.data.model.PlanExpense
import com.example.ui.theme.LocalKithExtendedColors
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.History
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

data class ExpenseHistoryItem(
    val event: CircleEvent,
    val expense: PlanExpense,
    val debtorUids: List<String>,
    val settledDebtorCount: Int,
    val allSettled: Boolean,
    val timestampMs: Long
)

fun computeExpenseHistory(events: List<CircleEvent>): List<ExpenseHistoryItem> {
    return events.flatMap { ev ->
        val ts = if (ev.eventDateEpochMs > 0L) ev.eventDateEpochMs
        else ev.createdAt?.toDate()?.time ?: 0L
        ev.parsedExpenses().map { exp ->
            val debtors = exp.splitUids.filter { it != exp.payerUid }
            val settledCount = debtors.count { it in exp.settledUids }
            ExpenseHistoryItem(
                event = ev,
                expense = exp,
                debtorUids = debtors,
                settledDebtorCount = settledCount,
                allSettled = debtors.isEmpty() || settledCount == debtors.size,
                timestampMs = ts
            )
        }
    }.sortedByDescending { it.timestampMs }
}

fun formatCents(cents: Long): String {
    val absCents = abs(cents)
    return String.format(Locale.getDefault(), "€%.2f", absCents / 100.0)
}

fun computeDebtBalances(
    events: List<CircleEvent>,
    currentUserId: String,
    membersById: Map<String, CircleMember>
): List<DebtBalance> {
    val netByOther = mutableMapOf<String, Long>()
    val fallbackNames = mutableMapOf<String, String>()

    for (ev in events) {
        for (exp in ev.parsedExpenses()) {
            val share = exp.shareCents
            if (exp.payerUid == currentUserId) {
                for (uid in exp.splitUids) {
                    if (uid != currentUserId && uid !in exp.settledUids) {
                        netByOther[uid] = (netByOther[uid] ?: 0L) + share
                    }
                }
            } else if (currentUserId in exp.splitUids && currentUserId !in exp.settledUids) {
                fallbackNames.putIfAbsent(exp.payerUid, exp.payerName)
                netByOther[exp.payerUid] = (netByOther[exp.payerUid] ?: 0L) - share
            }
        }
    }

    return netByOther.entries
        .filter { it.value != 0L }
        .sortedByDescending { abs(it.value) }
        .map { (uid, net) ->
            DebtBalance(
                otherUid = uid,
                otherName = membersById[uid]?.displayName ?: fallbackNames[uid] ?: "Friend",
                netCents = net
            )
        }
}

@Composable
fun DebtSummaryBanner(
    balances: List<DebtBalance>,
    onMarkSettled: (DebtBalance) -> Unit,
    onSendReminder: ((DebtBalance) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (balances.isEmpty()) return
    val ext = LocalKithExtendedColors.current
    val haptics = LocalHapticFeedback.current
    var remindedUids by remember { mutableStateOf(setOf<String>()) }
    val totalOwedToMe = balances.filter { it.netCents > 0L }.sumOf { it.netCents }
    val totalIOwe = balances.filter { it.netCents < 0L }.sumOf { abs(it.netCents) }

    KithSurfaceCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Balances",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = buildString {
                            if (totalOwedToMe > 0L) append("Owed to you ${formatCents(totalOwedToMe)}")
                            if (totalOwedToMe > 0L && totalIOwe > 0L) append(" · ")
                            if (totalIOwe > 0L) append("You owe ${formatCents(totalIOwe)}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                balances.forEach { bal ->
                    val owedToMe = bal.netCents > 0L
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (owedToMe) ext.sageBg.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (owedToMe) "${bal.otherName} owes you"
                                    else "You owe ${bal.otherName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (owedToMe) ext.sageInk else MaterialTheme.colorScheme.onErrorContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatCents(bal.netCents),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (owedToMe) ext.sageInk else MaterialTheme.colorScheme.error
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (owedToMe && onSendReminder != null) {
                                    val alreadySent = bal.otherUid in remindedUids
                                    TextButton(
                                        onClick = {
                                            if (!alreadySent) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                remindedUids = remindedUids + bal.otherUid
                                                onSendReminder(bal)
                                            }
                                        },
                                        enabled = !alreadySent,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("remind_debt_${bal.otherUid}")
                                    ) {
                                        Icon(
                                            imageVector = if (alreadySent) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                                            contentDescription = if (alreadySent) "Reminder sent" else "Send friendly reminder",
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (alreadySent) " Sent" else " Remind",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMarkSettled(bal)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = " Settled",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SplitTheBillSection(
    event: CircleEvent,
    members: List<CircleMember>,
    currentUserId: String,
    onUpdateExpenses: (List<PlanExpense>, String?) -> Unit,
    onSendExpenseReminder: ((recipientUid: String, recipientName: String, amountCents: Long, expenseTitle: String) -> Unit)? = null
) {
    val expenses = remember(event.expenseEntries) { event.parsedExpenses() }
    var showAddDialog by remember { mutableStateOf(false) }
    var remindedExpensePairs by remember { mutableStateOf(setOf<String>()) }
    val haptics = LocalHapticFeedback.current
    val membersById = remember(members) { members.associateBy { it.userId } }
    val ext = LocalKithExtendedColors.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (expenses.isEmpty()) "Split the bill" else "Bill split (${formatCents(expenses.sumOf { it.amountCents })})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                val eventNet = remember(expenses, currentUserId) {
                    var net = 0L
                    for (exp in expenses) {
                        val share = exp.shareCents
                        if (exp.payerUid == currentUserId) {
                            net += exp.splitUids.count { it != currentUserId && it !in exp.settledUids } * share
                        } else if (currentUserId in exp.splitUids && currentUserId !in exp.settledUids) {
                            net -= share
                        }
                    }
                    net
                }
                if (expenses.isNotEmpty()) {
                    Surface(
                        shape = CircleShape,
                        color = when {
                            eventNet > 0L -> ext.sageBg
                            eventNet < 0L -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        Text(
                            text = when {
                                eventNet > 0L -> "+${formatCents(eventNet)}"
                                eventNet < 0L -> "-${formatCents(eventNet)}"
                                else -> "Settled"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            color = when {
                                eventNet > 0L -> ext.sageInk
                                eventNet < 0L -> MaterialTheme.colorScheme.onErrorContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            TextButton(
                onClick = { showAddDialog = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "Add bill",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        expenses.forEach { exp ->
            val debtors = exp.splitUids.filter { it != exp.payerUid }
            val allSettled = debtors.all { it in exp.settledUids }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exp.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${exp.payerName} paid ${formatCents(exp.amountCents)} · ${formatCents(exp.shareCents)} each",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (exp.payerUid == currentUserId) {
                            IconButton(
                                onClick = {
                                    onUpdateExpenses(expenses.filterNot { it.id == exp.id }, "Expense removed")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete expense",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (debtors.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            debtors.forEach { dUid ->
                                val settled = dUid in exp.settledUids
                                val dFullName = membersById[dUid]?.displayName ?: "Friend"
                                val dName = dFullName.substringBefore(" ")
                                val pairKey = "${exp.id}_$dUid"
                                val canRemind = !settled && exp.payerUid == currentUserId && onSendExpenseReminder != null
                                val alreadyReminded = pairKey in remindedExpensePairs
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val nextSettled = if (settled) exp.settledUids - dUid else (exp.settledUids + dUid).distinct()
                                            val updated = expenses.map {
                                                if (it.id == exp.id) it.copy(settledUids = nextSettled) else it
                                            }
                                            onUpdateExpenses(updated, if (settled) "Marked unpaid" else "$dName settled")
                                        },
                                        shape = CircleShape,
                                        color = if (settled) ext.sageBg else MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(
                                            0.7.dp,
                                            if (settled) ext.sageInk.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (settled) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = ext.sageInk,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            Text(
                                                text = if (settled) "$dName paid" else "$dName · ${formatCents(exp.shareCents)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (settled) ext.sageInk else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    if (canRemind) {
                                        Surface(
                                            onClick = {
                                                if (!alreadyReminded) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    remindedExpensePairs = remindedExpensePairs + pairKey
                                                    onSendExpenseReminder(dUid, dFullName, exp.shareCents, exp.title)
                                                }
                                            },
                                            shape = CircleShape,
                                            color = if (alreadyReminded) ext.sageBg else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (alreadyReminded) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                                                    contentDescription = if (alreadyReminded) "Reminder sent" else "Remind $dName",
                                                    tint = if (alreadyReminded) ext.sageInk else MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = if (alreadyReminded) "Sent" else "Remind",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (alreadyReminded) ext.sageInk else MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (allSettled) {
                        Text(
                            text = "No split needed yet",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var billTitle by remember { mutableStateOf("Dinner & drinks") }
        var amountInput by remember { mutableStateOf("") }
        val defaultPayer = members.firstOrNull { it.userId == currentUserId }
        var payerUid by remember { mutableStateOf(defaultPayer?.userId ?: currentUserId) }
        val defaultSplit = remember(event.goingUids, members) {
            event.goingUids.takeIf { it.size >= 2 }?.toSet() ?: members.map { it.userId }.toSet()
        }
        var selectedSplitUids by remember { mutableStateOf(defaultSplit) }
        val parsedPreview = amountInput.replace(',', '.').toDoubleOrNull() ?: 0.0
        val previewCents = (parsedPreview * 100.0).toLong()
        val previewShare = if (previewCents > 0L && selectedSplitUids.isNotEmpty()) {
            (previewCents / selectedSplitUids.size.toLong()).coerceAtLeast(1L)
        } else 0L

        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { showAddDialog = false },
            containerColor = MaterialTheme.colorScheme.background,
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Split a bill",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (previewShare > 0L) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${formatCents(previewShare)} each",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                KithTextField(
                    value = billTitle,
                    onValueChange = { billTitle = it },
                    label = "What was it?",
                    placeholder = "Dinner, tickets, groceries",
                    modifier = Modifier.fillMaxWidth()
                )
                KithTextField(
                    value = amountInput,
                    onValueChange = { input ->
                        amountInput = input.filter { it.isDigit() || it == '.' || it == ',' }
                    },
                    label = "Total amount (€)",
                    placeholder = "48.00",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Who paid?", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        members.forEach { m ->
                            KithTonalPill(
                                text = if (m.userId == currentUserId) "You" else m.displayName.substringBefore(" "),
                                selected = payerUid == m.userId,
                                onClick = { payerUid = m.userId }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Split between (${selectedSplitUids.size})",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (event.goingUids.isNotEmpty()) {
                                KithTonalPill(
                                    text = "Going",
                                    selected = selectedSplitUids == event.goingUids.toSet(),
                                    onClick = { selectedSplitUids = event.goingUids.toSet() }
                                )
                            }
                            KithTonalPill(
                                text = "All",
                                selected = selectedSplitUids.size == members.size,
                                onClick = { selectedSplitUids = members.map { it.userId }.toSet() }
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        members.forEach { m ->
                            val selected = m.userId in selectedSplitUids
                            KithTonalPill(
                                text = if (m.userId == currentUserId) "You" else m.displayName.substringBefore(" "),
                                selected = selected,
                                onClick = {
                                    selectedSplitUids = if (selected && selectedSplitUids.size > 1) {
                                        selectedSplitUids - m.userId
                                    } else {
                                        selectedSplitUids + m.userId
                                    }
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KithSecondaryButton(
                        text = "Cancel",
                        onClick = { showAddDialog = false },
                        modifier = Modifier.weight(0.38f)
                    )
                    KithPrimaryButton(
                        text = if (previewShare > 0L) "Add · ${formatCents(previewCents)}" else "Add bill",
                        enabled = previewCents > 0L && billTitle.isNotBlank() && selectedSplitUids.isNotEmpty(),
                        onClick = {
                            val payerName = membersById[payerUid]?.displayName ?: "Friend"
                            val newExpense = PlanExpense(
                                id = UUID.randomUUID().toString().take(8),
                                payerUid = payerUid,
                                payerName = payerName,
                                title = billTitle.trim().take(40),
                                amountCents = previewCents,
                                splitUids = selectedSplitUids.toList(),
                                settledUids = emptyList()
                            )
                            onUpdateExpenses(expenses + newExpense, "Bill added & split")
                            showAddDialog = false
                        },
                        modifier = Modifier.weight(0.62f)
                    )
                }
            }
        }
    }
}

private enum class ExpenseHistoryFilter(val label: String) {
    ALL("All"),
    UNSETTLED("Unsettled"),
    SETTLED("Settled")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DebtsTabContent(
    events: List<CircleEvent>,
    members: List<CircleMember>,
    currentUserId: String,
    bottomNavPadding: androidx.compose.ui.unit.Dp,
    onUpdateEventExpenses: (CircleEvent, List<PlanExpense>, String?) -> Unit,
    onSettleDebt: (DebtBalance) -> Unit,
    onSendDebtReminder: (DebtBalance) -> Unit,
    onSendExpenseReminder: (event: CircleEvent, recipientUid: String, recipientName: String, amountCents: Long, expenseTitle: String) -> Unit
) {
    val ext = LocalKithExtendedColors.current
    val haptics = LocalHapticFeedback.current
    val membersById = remember(members) { members.associateBy { it.userId } }
    val balances = remember(events, currentUserId, membersById) {
        computeDebtBalances(events, currentUserId, membersById)
    }
    val allHistory = remember(events) { computeExpenseHistory(events) }
    var filter by remember { mutableStateOf(ExpenseHistoryFilter.ALL) }
    var remindedPairs by remember { mutableStateOf(setOf<String>()) }
    val filteredHistory = remember(allHistory, filter) {
        when (filter) {
            ExpenseHistoryFilter.ALL -> allHistory
            ExpenseHistoryFilter.UNSETTLED -> allHistory.filter { !it.allSettled }
            ExpenseHistoryFilter.SETTLED -> allHistory.filter { it.allSettled }
        }
    }
    val totalOwedToMe = remember(balances) { balances.filter { it.netCents > 0L }.sumOf { it.netCents } }
    val totalIOwe = remember(balances) { balances.filter { it.netCents < 0L }.sumOf { abs(it.netCents) } }
    val totalSpent = remember(allHistory) { allHistory.sumOf { it.expense.amountCents } }
    val settledCount = remember(allHistory) { allHistory.count { it.allSettled } }
    val dateFmt = remember { SimpleDateFormat("d MMM yyyy", Locale.getDefault()) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp + bottomNavPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Overview KPI tiles
        item(key = "debts_overview", contentType = "overview") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (totalOwedToMe > 0L) ext.sageBg else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Owed to you", style = MaterialTheme.typography.labelSmall, color = if (totalOwedToMe > 0L) ext.sageInk else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatCents(totalOwedToMe), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if (totalOwedToMe > 0L) ext.sageInk else MaterialTheme.colorScheme.onSurface)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (totalIOwe > 0L) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("You owe", style = MaterialTheme.typography.labelSmall, color = if (totalIOwe > 0L) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatCents(totalIOwe), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if (totalIOwe > 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        if (balances.isNotEmpty()) {
            item(key = "debts_balances_banner", contentType = "balances") {
                DebtSummaryBanner(
                    balances = balances,
                    onMarkSettled = onSettleDebt,
                    onSendReminder = onSendDebtReminder
                )
            }
        }

        // Transaction history header + filters
        item(key = "debts_history_header", contentType = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Transaction history",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (allHistory.isNotEmpty()) {
                        Text(
                            text = "${formatCents(totalSpent)} total · $settledCount/${allHistory.size} settled",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseHistoryFilter.entries.forEach { option ->
                        val count = when (option) {
                            ExpenseHistoryFilter.ALL -> allHistory.size
                            ExpenseHistoryFilter.UNSETTLED -> allHistory.count { !it.allSettled }
                            ExpenseHistoryFilter.SETTLED -> allHistory.count { it.allSettled }
                        }
                        KithTonalPill(
                            text = "${option.label} ($count)",
                            selected = filter == option,
                            onClick = { filter = option },
                            modifier = Modifier.testTag("debts_filter_${option.name.lowercase(Locale.US)}")
                        )
                    }
                }
            }
        }

        if (filteredHistory.isEmpty()) {
            item(key = "debts_empty", contentType = "empty") {
                KithEmptyState(
                    icon = Icons.Rounded.ReceiptLong,
                    title = if (allHistory.isEmpty()) "No shared bills yet" else "Nothing in ${filter.label.lowercase(Locale.US)}",
                    subtitle = if (allHistory.isEmpty()) {
                        "Open any plan and tap Add bill to split costs evenly. Every reimbursement and settled share is logged here."
                    } else {
                        "Try switching filters to view other shared bills and settled payments."
                    }
                )
            }
        } else {
            items(
                items = filteredHistory,
                key = { "${it.event.id}_${it.expense.id}" },
                contentType = { "expense_history" }
            ) { item ->
                val exp = item.expense
                val eventExpenses = remember(item.event.expenseEntries) { item.event.parsedExpenses() }
                KithSurfaceCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = exp.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.event.title}${if (item.timestampMs > 0L) " · ${dateFmt.format(Date(item.timestampMs))}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = formatCents(exp.amountCents),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (item.allSettled) ext.sageBg else MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = if (item.allSettled) "Settled" else "${item.settledDebtorCount}/${item.debtorUids.size} paid",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = if (item.allSettled) ext.sageInk else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "${if (exp.payerUid == currentUserId) "You" else exp.payerName} paid · ${formatCents(exp.shareCents)} per person (${exp.splitUids.size} people)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (item.debtorUids.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item.debtorUids.forEach { dUid ->
                                    val settled = dUid in exp.settledUids
                                    val fullName = membersById[dUid]?.displayName ?: "Friend"
                                    val shortName = if (dUid == currentUserId) "You" else fullName.substringBefore(" ")
                                    val pairKey = "${item.event.id}_${exp.id}_$dUid"
                                    val canRemind = !settled && exp.payerUid == currentUserId
                                    val alreadyReminded = pairKey in remindedPairs

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val nextSettled = if (settled) exp.settledUids - dUid else (exp.settledUids + dUid).distinct()
                                                val updated = eventExpenses.map {
                                                    if (it.id == exp.id) it.copy(settledUids = nextSettled) else it
                                                }
                                                onUpdateEventExpenses(
                                                    item.event,
                                                    updated,
                                                    if (settled) "Marked unpaid" else "$shortName reimbursed"
                                                )
                                            },
                                            shape = CircleShape,
                                            color = if (settled) ext.sageBg else MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(
                                                0.7.dp,
                                                if (settled) ext.sageInk.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (settled) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = ext.sageInk,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                                Text(
                                                    text = if (settled) "$shortName settled" else "$shortName owes ${formatCents(exp.shareCents)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (settled) ext.sageInk else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                        if (canRemind) {
                                            Surface(
                                                onClick = {
                                                    if (!alreadyReminded) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        remindedPairs = remindedPairs + pairKey
                                                        onSendExpenseReminder(item.event, dUid, fullName, exp.shareCents, exp.title)
                                                    }
                                                },
                                                shape = CircleShape,
                                                color = if (alreadyReminded) ext.sageBg else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (alreadyReminded) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                                                        contentDescription = if (alreadyReminded) "Reminder sent" else "Remind $shortName",
                                                        tint = if (alreadyReminded) ext.sageInk else MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = if (alreadyReminded) "Sent" else "Remind",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (alreadyReminded) ext.sageInk else MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item(key = "debts_bottom_spacer") { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

