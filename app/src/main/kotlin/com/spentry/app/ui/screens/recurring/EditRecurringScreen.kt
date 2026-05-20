package com.spentry.app.ui.screens.recurring

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.core.money.Money
import com.spentry.app.core.money.toMajorString
import com.spentry.app.core.time.formatLong
import com.spentry.app.data.db.entity.AccountEntity
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.domain.model.CategoryKind
import com.spentry.app.domain.model.RecurrenceFrequency
import com.spentry.app.domain.model.TransactionType
import com.spentry.app.ui.icons.iconFor
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditRecurringScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: EditRecurringViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var amountField by remember(state.id, state.amountMinor, state.currencyCode) {
        mutableStateOf(TextFieldValue(Money(state.amountMinor, state.currencyCode).toMajorString()))
    }
    var intervalField by remember(state.id, state.interval) {
        mutableStateOf(TextFieldValue(state.interval.toString()))
    }

    LaunchedEffect(state.saved) { if (state.saved) onSaved() }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (state.id == null) "New recurring" else "Edit recurring") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    if (state.id != null) {
                        IconButton(onClick = viewModel::delete) { Icon(Icons.Default.Delete, contentDescription = "Delete") }
                    }
                    IconButton(onClick = viewModel::save, enabled = state.canSave) {
                        Icon(Icons.Default.Check, contentDescription = "Save")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::setName,
                label = { Text("Name (e.g. Netflix, Rent, Salary)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Text("Type", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransactionType.entries.forEach { t ->
                    FilterChip(
                        selected = state.type == t,
                        onClick = { viewModel.setType(t) },
                        label = { Text(t.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    )
                }
            }

            OutlinedTextField(
                value = amountField,
                onValueChange = { v ->
                    amountField = v
                    viewModel.setAmount(Money.fromMajorString(v.text, state.currencyCode)?.amountMinor ?: 0L)
                },
                label = { Text("Amount (${state.currencyCode})") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )

            AccountPicker(
                label = "Account",
                accounts = state.accounts,
                selectedId = state.accountId,
                onSelect = viewModel::setAccount,
            )

            when (state.type) {
                TransactionType.TRANSFER -> AccountPicker(
                    label = "To account",
                    accounts = state.accounts.filter { it.id != state.accountId },
                    selectedId = state.transferToAccountId,
                    onSelect = { viewModel.setTransferTo(it) },
                )
                else -> CategoryPicker(
                    categories = state.categories.filter {
                        !it.archived && (it.kind == CategoryKind.EXPENSE) == (state.type == TransactionType.EXPENSE)
                    },
                    selectedId = state.categoryId,
                    onSelect = viewModel::setCategory,
                )
            }

            Text("Repeat", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecurrenceFrequency.entries.forEach { f ->
                    FilterChip(
                        selected = state.frequency == f,
                        onClick = { viewModel.setFrequency(f) },
                        label = { Text(f.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    )
                }
            }

            OutlinedTextField(
                value = intervalField,
                onValueChange = { v ->
                    intervalField = v
                    v.text.toIntOrNull()?.let { viewModel.setInterval(it) }
                },
                label = { Text("Every N (${state.frequency.name.lowercase()})") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )

            DateRow(
                label = "Starts",
                date = state.startDate,
                onChange = { d -> d?.let(viewModel::setStartDate) },
            )
            DateRow(
                label = "Ends",
                date = state.endDate,
                onChange = viewModel::setEndDate,
                allowClear = true,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Active", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        if (state.active) "Will auto-create on schedule"
                        else "Paused — no transactions will be created",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = state.active, onCheckedChange = viewModel::setActive)
            }

            Button(
                onClick = viewModel::save,
                enabled = state.canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Save recurring rule") }
        }
    }
}

@Composable
private fun AccountPicker(
    label: String,
    accounts: List<AccountEntity>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
) {
    Text(label, style = MaterialTheme.typography.labelLarge)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(accounts, key = { it.id }) { a ->
            FilterChip(
                selected = selectedId == a.id,
                onClick = { onSelect(a.id) },
                label = { Text("${a.name} (${a.currencyCode})") },
            )
        }
    }
}

@Composable
private fun CategoryPicker(
    categories: List<CategoryEntity>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
) {
    Text("Category", style = MaterialTheme.typography.labelLarge)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(categories, key = { it.id }) { cat ->
            val selected = selectedId == cat.id
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(72.dp).clickable { onSelect(cat.id) },
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (selected) Color(cat.colorArgb) else MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        iconFor(cat.icon),
                        contentDescription = null,
                        tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(cat.name, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRow(
    label: String,
    date: LocalDate?,
    onChange: (LocalDate?) -> Unit,
    allowClear: Boolean = false,
) {
    var open by remember { mutableStateOf(false) }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = date?.let {
            it.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
        },
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(date?.formatLong() ?: "—", style = MaterialTheme.typography.bodyLarge)
        }
        if (allowClear && date != null) {
            IconButton(onClick = { onChange(null) }) {
                Icon(Icons.Default.Close, contentDescription = "Clear")
            }
        }
        IconButton(onClick = { open = true }) {
            Icon(Icons.Default.DateRange, contentDescription = "Pick date")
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
                TextButton(onClick = { open = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
