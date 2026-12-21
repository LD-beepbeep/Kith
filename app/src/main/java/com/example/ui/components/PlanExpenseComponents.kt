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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import com.example.data.model.DebtBalance
import com.example.data.model.PlanExpense
import com.example.ui.theme.LocalKithExtendedColors
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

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
    modifier: Modifier = Modifier
) {
    if (balances.isEmpty()) return
    val ext = LocalKithExtendedColors.current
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
                            TextButton(onClick = { onMarkSettled(bal) }) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = " Settled",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SplitTheBillSection(
    event: CircleEvent,
    members: List<CircleMember>,
    currentUserId: String,
    onUpdateExpenses: (List<PlanExpense>, String?) -> Unit
) {
    val expenses = remember(event.expenseEntries) { event.parsedExpenses() }
    var showAddDialog by remember { mutableStateOf(false) }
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
                    fontWeight = FontWeight.SemiBold
                )
            }
            TextButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Add bill", style = MaterialTheme.typography.labelMedium)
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
                                val dName = membersById[dUid]?.displayName?.substringBefore(" ") ?: "Friend"
                                Surface(
                                    onClick = {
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

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Split a bill") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                    Text("Who paid?", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        members.forEach { m ->
                            KithTonalPill(
                                text = if (m.userId == currentUserId) "You" else m.displayName.substringBefore(" "),
                                selected = payerUid == m.userId,
                                onClick = { payerUid = m.userId }
                            )
                        }
                    }
                    Text("Split evenly between (${selectedSplitUids.size})", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = amountInput.replace(',', '.').toDoubleOrNull() ?: 0.0
                        val cents = (parsed * 100.0).toLong()
                        if (cents > 0L && billTitle.isNotBlank() && selectedSplitUids.isNotEmpty()) {
                            val payerName = membersById[payerUid]?.displayName ?: "Friend"
                            val newExpense = PlanExpense(
                                id = UUID.randomUUID().toString().take(8),
                                payerUid = payerUid,
                                payerName = payerName,
                                title = billTitle.trim().take(40),
                                amountCents = cents,
                                splitUids = selectedSplitUids.toList(),
                                settledUids = emptyList()
                            )
                            onUpdateExpenses(expenses + newExpense, "Bill added & split")
                            showAddDialog = false
                        }
                    }
                ) { Text("Split") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
