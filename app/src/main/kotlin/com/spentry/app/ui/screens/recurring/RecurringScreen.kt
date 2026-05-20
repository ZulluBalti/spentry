package com.spentry.app.ui.screens.recurring

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.core.money.Money
import com.spentry.app.core.money.MoneyFormatter
import com.spentry.app.core.time.formatRelative
import com.spentry.app.core.time.today
import com.spentry.app.domain.model.RecurrenceFrequency
import com.spentry.app.domain.model.TransactionType
import com.spentry.app.ui.components.CategoryAvatar
import com.spentry.app.ui.components.EmptyStateFill
import com.spentry.app.ui.components.SwipeToDeleteRow
import com.spentry.app.ui.components.rememberPendingDelete
import com.spentry.app.ui.theme.ExpenseRed
import com.spentry.app.ui.theme.IncomeGreen
import com.spentry.app.ui.theme.TransferBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(
    onBack: () -> Unit,
    onEdit: (Long?) -> Unit,
    viewModel: RecurringViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackHost = remember { SnackbarHostState() }
    val pendingDelete = rememberPendingDelete(snackHost)
    val visibleRows = remember(state.rows, pendingDelete.pending) {
        state.rows.filter { it.rule.id !in pendingDelete.pending }
    }
    val todayDate = remember { today() }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Recurring") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onEdit(null) }) {
                Icon(Icons.Default.Add, contentDescription = "New recurring rule")
            }
        },
        snackbarHost = { SnackbarHost(snackHost) },
    ) { padding ->
        if (visibleRows.isEmpty()) {
            EmptyStateFill(
                icon = Icons.Default.Replay,
                title = "No recurring rules",
                subtitle = "Tap + to schedule subscriptions, rent, or salary. We'll auto-create them on time.",
                modifier = Modifier.padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visibleRows, key = { it.rule.id }) { row ->
                    SwipeToDeleteRow(
                        cornerRadius = 20,
                        onDelete = {
                            pendingDelete.request(row.rule.id, "Rule deleted") {
                                viewModel.delete(row.rule.id)
                            }
                        },
                    ) {
                        RecurringCard(
                            row = row,
                            today = todayDate,
                            onClick = { onEdit(row.rule.id) },
                            onToggle = { viewModel.setActive(row.rule.id, it) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecurringCard(
    row: RecurringRow,
    today: kotlinx.datetime.LocalDate,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val r = row.rule
    val typeColor = when (r.type) {
        TransactionType.INCOME -> IncomeGreen
        TransactionType.EXPENSE -> ExpenseRed
        TransactionType.TRANSFER -> TransferBlue
    }
    val freqLabel = when (r.frequency) {
        RecurrenceFrequency.DAILY -> if (r.interval == 1) "Daily" else "Every ${r.interval} days"
        RecurrenceFrequency.WEEKLY -> if (r.interval == 1) "Weekly" else "Every ${r.interval} weeks"
        RecurrenceFrequency.MONTHLY -> if (r.interval == 1) "Monthly" else "Every ${r.interval} months"
        RecurrenceFrequency.YEARLY -> if (r.interval == 1) "Yearly" else "Every ${r.interval} years"
    }
    val targetLabel = when (r.type) {
        TransactionType.TRANSFER -> "${row.account?.name ?: "?"} → ${row.transferToAccount?.name ?: "?"}"
        else -> "${row.category?.name ?: "Uncategorized"} · ${row.account?.name ?: "?"}"
    }

    Card(onClick = onClick, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryAvatar(
                    iconName = row.category?.icon ?: "Replay",
                    colorArgb = row.category?.colorArgb ?: 0xFF4FC3F7.toInt(),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        targetLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    MoneyFormatter.format(Money(r.amountMinor, r.currencyCode)),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = typeColor,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$freqLabel · next ${r.nextRunDate.formatRelative(today)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Switch(checked = r.active, onCheckedChange = onToggle)
            }
        }
    }
}
