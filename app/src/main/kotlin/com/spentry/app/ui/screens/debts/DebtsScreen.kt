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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CreditScore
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.core.money.Money
import com.spentry.app.core.money.MoneyFormatter
import com.spentry.app.domain.model.DebtDirection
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
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Debts") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onEdit(null) }) {
                Icon(Icons.Default.Add, contentDescription = "New debt")
            }
        },
    ) { padding ->
        if (state.debts.isEmpty()) {
            Box(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Default.CreditScore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("No debts tracked", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tap + to record money owed to you or by you.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.debts, key = { it.id }) { d ->
                    val progress = if (d.totalAmountMinor <= 0L) 0f
                        else (d.paidAmountMinor.toFloat() / d.totalAmountMinor.toFloat()).coerceIn(0f, 1f)
                    val accent = if (d.direction == DebtDirection.OWED_TO_ME) IncomeGreen else ExpenseRed
                    val tag = if (d.direction == DebtDirection.OWED_TO_ME) "Owed to me" else "I owe"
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
                                        "Due ${d.dueDate}",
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
