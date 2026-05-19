package com.spentry.app.ui.screens.transactions

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.core.money.Money
import com.spentry.app.core.money.toMajorString
import com.spentry.app.domain.model.TransactionType
import com.spentry.app.ui.components.AmountText
import com.spentry.app.ui.components.CategoryAvatar
import com.spentry.app.ui.components.EmptyState
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    contentPadding: PaddingValues,
    onTransactionClick: (Long) -> Unit,
    viewModel: TransactionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showFilters by remember { mutableStateOf(false) }
    val snackHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pendingDeleteIds by remember { mutableStateOf(emptySet<Long>()) }
    val visibleRows = remember(state.rows, pendingDeleteIds) {
        state.rows.filter { it.tx.id !in pendingDeleteIds }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = state.filter.query,
                onValueChange = viewModel::setQuery,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Search notes, categories, accounts") },
                singleLine = true,
            )
            Spacer(Modifier.width(8.dp))
            BadgedBox(
                badge = {
                    if (state.filter.activeCount > 0) {
                        Badge { Text(state.filter.activeCount.toString()) }
                    }
                },
            ) {
                IconButton(onClick = { showFilters = true }) {
                    Icon(Icons.Default.FilterList, contentDescription = "Filters")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                bottom = contentPadding.calculateBottomPadding() + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (visibleRows.isEmpty()) {
                item {
                    val anyFilter = state.filter.activeCount > 0 || state.filter.query.isNotEmpty()
                    EmptyState(
                        icon = if (anyFilter) Icons.Default.SearchOff else Icons.Default.FilterList,
                        title = if (anyFilter) "No matches" else "No transactions yet",
                        subtitle = if (anyFilter) "Try clearing the search or filters above."
                            else "Activity will show up here as you log it.",
                        actionLabel = if (anyFilter) "Clear filters" else null,
                        onAction = if (anyFilter) {
                            { viewModel.resetFilter(); viewModel.setQuery("") }
                        } else null,
                    )
                }
            } else {
                items(visibleRows, key = { it.tx.id }) { row ->
                    SwipeToDeleteRow(
                        onDelete = {
                            val id = row.tx.id
                            pendingDeleteIds = pendingDeleteIds + id
                            scope.launch {
                                val result = snackHost.showSnackbar(
                                    message = "Transaction deleted",
                                    actionLabel = "Undo",
                                    withDismissAction = true,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    pendingDeleteIds = pendingDeleteIds - id
                                } else {
                                    viewModel.deleteTransaction(id)
                                    pendingDeleteIds = pendingDeleteIds - id
                                }
                            }
                        },
                    ) {
                        Card(
                            onClick = { onTransactionClick(row.tx.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CategoryAvatar(
                                    iconName = row.category?.icon ?: "MoreHoriz",
                                    colorArgb = row.category?.colorArgb ?: 0xFFB7AECC.toInt(),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = row.category?.name
                                            ?: row.tx.notes?.takeIf { it.isNotBlank() }
                                            ?: "Uncategorized",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = "${row.tx.date} • ${row.accountName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                                AmountText(
                                    money = Money(row.tx.amountMinor, row.tx.currencyCode),
                                    type = row.tx.type,
                                )
                            }
                        }
                    }
                }
            }
        }
        }
        SnackbarHost(
            hostState = snackHost,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding() + 16.dp),
        )
    }

    if (showFilters) {
        FilterSheet(
            state = state,
            onClose = { showFilters = false },
            onUpdate = viewModel::updateFilter,
            onReset = viewModel::resetFilter,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteRow(
    onDelete: () -> Unit,
    content: @Composable () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else false
        },
        // Require dragging ~40% of width before triggering — avoids accidental swipes.
        positionalThreshold = { distance -> distance * 0.4f },
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 0.dp)
                    .background(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
    ) { content() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(
    state: TransactionsUiState,
    onClose: () -> Unit,
    onUpdate: ((TxFilter) -> TxFilter) -> Unit,
    onReset: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val filter = state.filter
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Filters", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onReset) { Text("Reset") }
            }

            SectionLabel("Date")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                DatePreset.entries.forEach { p ->
                    FilterChip(
                        selected = filter.datePreset == p,
                        onClick = { onUpdate { it.copy(datePreset = p) } },
                        label = { Text(presetLabel(p)) },
                    )
                }
            }
            if (filter.datePreset == DatePreset.CUSTOM) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateField(
                        modifier = Modifier.weight(1f),
                        label = "From",
                        date = filter.customFrom,
                        onChange = { d -> onUpdate { it.copy(customFrom = d) } },
                    )
                    DateField(
                        modifier = Modifier.weight(1f),
                        label = "To",
                        date = filter.customTo,
                        onChange = { d -> onUpdate { it.copy(customTo = d) } },
                    )
                }
            }

            SectionLabel("Type")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransactionType.entries.forEach { t ->
                    val selected = t in filter.types
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onUpdate {
                                it.copy(types = if (selected) it.types - t else it.types + t)
                            }
                        },
                        label = { Text(t.name.lowercase().replaceFirstChar { c -> c.uppercase() }) },
                    )
                }
            }

            if (state.accounts.isNotEmpty()) {
                SectionLabel("Accounts")
                ChipFlowRow(
                    items = state.accounts,
                    isSelected = { it.id in filter.accountIds },
                    label = { it.name },
                    onToggle = { acc ->
                        onUpdate {
                            val s = it.accountIds
                            it.copy(accountIds = if (acc.id in s) s - acc.id else s + acc.id)
                        }
                    },
                )
            }

            if (state.categories.isNotEmpty()) {
                SectionLabel("Categories")
                ChipFlowRow(
                    items = state.categories.filter { !it.archived },
                    isSelected = { it.id in filter.categoryIds },
                    label = { it.name },
                    onToggle = { c ->
                        onUpdate {
                            val s = it.categoryIds
                            it.copy(categoryIds = if (c.id in s) s - c.id else s + c.id)
                        }
                    },
                )
            }

            if (state.tags.isNotEmpty()) {
                SectionLabel("Tags")
                ChipFlowRow(
                    items = state.tags,
                    isSelected = { it.id in filter.tagIds },
                    label = { it.name },
                    onToggle = { t ->
                        onUpdate {
                            val s = it.tagIds
                            it.copy(tagIds = if (t.id in s) s - t.id else s + t.id)
                        }
                    },
                )
            }

            SectionLabel("Amount range")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AmountField(
                    modifier = Modifier.weight(1f),
                    label = "Min",
                    valueMinor = filter.minAmountMinor,
                    onChange = { v -> onUpdate { it.copy(minAmountMinor = v) } },
                )
                AmountField(
                    modifier = Modifier.weight(1f),
                    label = "Max",
                    valueMinor = filter.maxAmountMinor,
                    onChange = { v -> onUpdate { it.copy(maxAmountMinor = v) } },
                )
            }

            Button(
                onClick = onClose,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Done") }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge)
}

@Composable
private fun <T> ChipFlowRow(
    items: List<T>,
    isSelected: (T) -> Boolean,
    label: (T) -> String,
    onToggle: (T) -> Unit,
) {
    // Compose Material3 FlowRow is in foundation-layout — use a simple wrapping LazyRow alternative.
    // For now, a horizontally-scrolling row of chips works on phones.
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items) { item ->
            FilterChip(
                selected = isSelected(item),
                onClick = { onToggle(item) },
                label = { Text(label(item)) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(
    modifier: Modifier = Modifier,
    label: String,
    date: LocalDate?,
    onChange: (LocalDate?) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = date?.atStartOfDayIn(TimeZone.UTC)?.toEpochMilliseconds(),
    )

    OutlinedButton(
        onClick = { open = true },
        modifier = modifier,
    ) {
        Icon(Icons.Default.DateRange, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(date?.toString() ?: "Any", style = MaterialTheme.typography.bodyMedium)
        }
        if (date != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Default.Close,
                contentDescription = "Clear",
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }

    if (open) {
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val ld = Instant.fromEpochMilliseconds(millis)
                            .toLocalDateTime(TimeZone.UTC).date
                        onChange(ld)
                    }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = {
                    onChange(null)
                    open = false
                }) { Text("Clear") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun AmountField(
    modifier: Modifier = Modifier,
    label: String,
    valueMinor: Long?,
    onChange: (Long?) -> Unit,
) {
    var text by remember(valueMinor) {
        mutableStateOf(
            TextFieldValue(
                valueMinor?.let { Money(it, "USD").toMajorString() } ?: "",
            ),
        )
    }
    OutlinedTextField(
        value = text,
        onValueChange = { tv ->
            text = tv
            if (tv.text.isBlank()) onChange(null)
            else Money.fromMajorString(tv.text, "USD")?.let { onChange(it.amountMinor) }
        },
        label = { Text(label) },
        modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
    )
}

private fun presetLabel(p: DatePreset): String = when (p) {
    DatePreset.ALL -> "All"
    DatePreset.THIS_MONTH -> "This month"
    DatePreset.LAST_MONTH -> "Last month"
    DatePreset.THIS_YEAR -> "This year"
    DatePreset.CUSTOM -> "Custom"
}
