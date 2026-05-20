package com.spentry.app.ui.screens.debts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CreditScore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import com.spentry.app.data.db.entity.DebtEntity
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.core.money.Money
import com.spentry.app.core.money.MoneyFormatter
import com.spentry.app.core.time.formatRelative
import com.spentry.app.core.time.today
import com.spentry.app.domain.model.DebtDirection
import com.spentry.app.ui.components.EmptyStateFill
import com.spentry.app.ui.components.SwipeToDeleteRow
import com.spentry.app.ui.components.rememberPendingDelete
import com.spentry.app.ui.theme.ExpenseRed
import com.spentry.app.ui.theme.IncomeGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    onBack: () -> Unit,
    onEdit: (Long?) -> Unit,
    viewModel: DebtsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var paying by remember { mutableStateOf<DebtEntity?>(null) }
    val snackHost = remember { SnackbarHostState() }
    val pendingDelete = rememberPendingDelete(snackHost)
    val visibleDebts = remember(state.debts, pendingDelete.pending) {
        state.debts.filter { it.id !in pendingDelete.pending }
    }
    val todayDate = remember { today() }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Debts") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onEdit(null) }) {
                Icon(Icons.Default.Add, contentDescription = "New debt")
            }
        },
        snackbarHost = { SnackbarHost(snackHost) },
    ) { padding ->
        if (visibleDebts.isEmpty()) {
            EmptyStateFill(
                icon = Icons.Default.CreditScore,
                title = "No debts tracked",
                subtitle = "Tap + to record money owed to you or by you.",
                modifier = Modifier.padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visibleDebts, key = { it.id }) { d ->
                    val progress = if (d.totalAmountMinor <= 0L) 0f
                        else (d.paidAmountMinor.toFloat() / d.totalAmountMinor.toFloat()).coerceIn(0f, 1f)
                    val accent = if (d.direction == DebtDirection.OWED_TO_ME) IncomeGreen else ExpenseRed
                    val tag = if (d.direction == DebtDirection.OWED_TO_ME) "Owed to me" else "I owe"
                    SwipeToDeleteRow(
                        cornerRadius = 20,
                        onDelete = {
                            pendingDelete.request(d.id, "Debt deleted") {
                                viewModel.delete(d.id)
                            }
                        },
                    ) {
                    Card(
                        onClick = { onEdit(d.id) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(d.personName, style = MaterialTheme.typography.titleMedium)
                                    Text(tag, style = MaterialTheme.typography.bodySmall, color = accent)
                                }
                                Text(
                                    MoneyFormatter.format(Money(d.totalAmountMinor, d.currencyCode)),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                                if (!d.settled) {
                                    IconButton(onClick = { paying = d }) {
                                        Icon(Icons.Default.Add, contentDescription = "Record payment")
                                    }
                                }
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                color = accent,
                            )
                            Row {
                                Text(
                                    "${MoneyFormatter.format(Money(d.paidAmountMinor, d.currencyCode))} paid",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Spacer(Modifier.weight(1f))
                                if (d.settled) {
                                    AssistChip(onClick = {}, label = { Text("Settled") })
                                } else if (d.dueDate != null) {
                                    Text(
                                        "Due ${d.dueDate.formatRelative(todayDate)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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

    paying?.let { debt ->
        PaymentDialog(
            debt = debt,
            onDismiss = { paying = null },
            onConfirm = { minor ->
                viewModel.recordPayment(debt.id, minor)
                paying = null
            },
        )
    }
}

@Composable
private fun PaymentDialog(
    debt: DebtEntity,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var field by remember(debt.id) { mutableStateOf(TextFieldValue("")) }
    val parsed = Money.fromMajorString(field.text, debt.currencyCode)
    val canSave = parsed != null && parsed.amountMinor > 0
    val remaining = (debt.totalAmountMinor - debt.paidAmountMinor).coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (debt.direction == com.spentry.app.domain.model.DebtDirection.OWED_TO_ME)
                    "Payment from ${debt.personName}"
                else
                    "Payment to ${debt.personName}",
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Remaining: ${MoneyFormatter.format(Money(remaining, debt.currencyCode))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = field,
                    onValueChange = { field = it },
                    label = { Text("Amount (${debt.currencyCode})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (parsed != null) onConfirm(parsed.amountMinor) },
                enabled = canSave,
            ) { Text("Record") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
