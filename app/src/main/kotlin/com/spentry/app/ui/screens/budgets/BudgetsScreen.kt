package com.spentry.app.ui.screens.budgets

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import com.spentry.app.domain.model.BudgetPeriod
import com.spentry.app.ui.components.CategoryAvatar
import com.spentry.app.ui.components.EmptyStateFill
import com.spentry.app.ui.components.SwipeToDeleteRow
import com.spentry.app.ui.components.rememberPendingDelete
import com.spentry.app.ui.theme.ExpenseRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    onBack: () -> Unit,
    onEdit: (Long?) -> Unit,
    viewModel: BudgetsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackHost = remember { SnackbarHostState() }
    val pendingDelete = rememberPendingDelete(snackHost)
    val visibleRows = remember(state.rows, pendingDelete.pending) {
        state.rows.filter { it.budget.id !in pendingDelete.pending }
    }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Budgets") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onEdit(null) }) {
                Icon(Icons.Default.Add, contentDescription = "New budget")
            }
        },
        snackbarHost = { SnackbarHost(snackHost) },
    ) { padding ->
        if (visibleRows.isEmpty()) {
            EmptyBudgets(padding)
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visibleRows, key = { it.budget.id }) { row ->
                    SwipeToDeleteRow(
                        cornerRadius = 20,
                        onDelete = {
                            pendingDelete.request(row.budget.id, "Budget deleted") {
                                viewModel.delete(row.budget.id)
                            }
                        },
                    ) {
                        BudgetCard(row = row, onClick = { onEdit(row.budget.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetCard(row: BudgetRow, onClick: () -> Unit) {
    val limit = Money(row.limitMinor, row.budget.currencyCode)
    val spent = Money(row.spentMinor, row.budget.currencyCode)
    val remaining = Money(row.remainingMinor, row.budget.currencyCode)
    val title = row.category?.name ?: "All expenses"
    val periodLabel = if (row.budget.period == BudgetPeriod.MONTHLY) "Monthly" else "Weekly"

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryAvatar(
                    iconName = row.category?.icon ?: "PieChart",
                    colorArgb = row.category?.colorArgb ?: 0xFFFFC857.toInt(),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "$periodLabel · ${row.periodFrom} → ${row.periodToInclusive}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    MoneyFormatter.format(limit),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }

            LinearProgressIndicator(
                progress = { row.progress },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                color = if (row.overBudget) ExpenseRed else MaterialTheme.colorScheme.primary,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${MoneyFormatter.format(spent)} spent",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (row.overBudget) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (row.overBudget) "Over by ${MoneyFormatter.format(Money(row.spentMinor - row.limitMinor, row.budget.currencyCode))}"
                    else "${MoneyFormatter.format(remaining)} left",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = if (row.overBudget) ExpenseRed else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun EmptyBudgets(padding: PaddingValues) {
    EmptyStateFill(
        icon = Icons.Default.PieChart,
        title = "No budgets yet",
        subtitle = "Tap + to set a monthly or weekly limit. We'll track spending against it for you.",
        modifier = Modifier.padding(padding),
    )
}
