package com.spentry.app.ui.screens.goals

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
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.AlertDialog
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
import com.spentry.app.data.db.entity.GoalEntity
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.core.money.Money
import com.spentry.app.core.money.MoneyFormatter
import com.spentry.app.core.time.formatRelative
import com.spentry.app.core.time.today
import com.spentry.app.ui.components.CategoryAvatar
import com.spentry.app.ui.components.EmptyStateFill
import com.spentry.app.ui.components.SwipeToDeleteRow
import com.spentry.app.ui.components.rememberPendingDelete

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    onBack: () -> Unit,
    onEdit: (Long?) -> Unit,
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var contributing by remember { mutableStateOf<GoalEntity?>(null) }
    val snackHost = remember { SnackbarHostState() }
    val pendingDelete = rememberPendingDelete(snackHost)
    val visibleGoals = remember(state.goals, pendingDelete.pending) {
        state.goals.filter { it.id !in pendingDelete.pending }
    }
    val todayDate = remember { today() }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Goals") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onEdit(null) }) {
                Icon(Icons.Default.Add, contentDescription = "New goal")
            }
        },
        snackbarHost = { SnackbarHost(snackHost) },
    ) { padding ->
        if (visibleGoals.isEmpty()) {
            EmptyStateFill(
                icon = Icons.Default.Savings,
                title = "No goals yet",
                subtitle = "Tap + to set a savings target. Add to it whenever you put money aside.",
                modifier = Modifier.padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visibleGoals, key = { it.id }) { g ->
                    val progress = if (g.targetAmountMinor <= 0L) 0f
                        else (g.savedAmountMinor.toFloat() / g.targetAmountMinor.toFloat()).coerceIn(0f, 1f)
                    SwipeToDeleteRow(
                        cornerRadius = 20,
                        onDelete = {
                            pendingDelete.request(g.id, "Goal deleted") {
                                viewModel.delete(g.id)
                            }
                        },
                    ) {
                    Card(
                        onClick = { onEdit(g.id) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryAvatar(iconName = g.icon, colorArgb = g.colorArgb)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(g.name, style = MaterialTheme.typography.titleMedium)
                                    if (g.deadline != null) {
                                        Text(
                                            "By ${g.deadline.formatRelative(todayDate)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Text(
                                    "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                                IconButton(onClick = { contributing = g }) {
                                    Icon(Icons.Default.Add, contentDescription = "Add savings")
                                }
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                            Row {
                                Text(
                                    MoneyFormatter.format(Money(g.savedAmountMinor, g.currencyCode)),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "of ${MoneyFormatter.format(Money(g.targetAmountMinor, g.currencyCode))}",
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

    contributing?.let { goal ->
        ContributeDialog(
            goal = goal,
            onDismiss = { contributing = null },
            onConfirm = { minor ->
                viewModel.contribute(goal.id, minor)
                contributing = null
            },
        )
    }
}

@Composable
private fun ContributeDialog(
    goal: GoalEntity,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var field by remember(goal.id) { mutableStateOf(TextFieldValue("")) }
    val parsed = Money.fromMajorString(field.text, goal.currencyCode)
    val canSave = parsed != null && parsed.amountMinor > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to ${goal.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Current: ${MoneyFormatter.format(Money(goal.savedAmountMinor, goal.currencyCode))} of " +
                        MoneyFormatter.format(Money(goal.targetAmountMinor, goal.currencyCode)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = field,
                    onValueChange = { field = it },
                    label = { Text("Amount (${goal.currencyCode})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (parsed != null) onConfirm(parsed.amountMinor) },
                enabled = canSave,
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
