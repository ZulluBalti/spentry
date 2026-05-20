package com.spentry.app.ui.screens.addtransaction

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.core.money.Money
import com.spentry.app.core.money.MoneyFormatter
import com.spentry.app.core.time.formatLong
import com.spentry.app.domain.model.TransactionType
import com.spentry.app.ui.components.CategoryAvatar
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    onClose: () -> Unit,
    onSaved: () -> Unit,
    viewModel: AddTransactionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackHost = remember { SnackbarHostState() }
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }
    LaunchedEffect(state.deleted) {
        if (state.deleted) onSaved()
    }
    LaunchedEffect(state.error) {
        state.error?.let {
            snackHost.showSnackbar(it)
            viewModel.consumeError()
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (state.editing) "Edit transaction" else "New transaction") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::save, enabled = state.canSave) {
                        Icon(Icons.Default.Check, contentDescription = "Save")
                    }
                    if (state.editing) {
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "More")
                            }
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Duplicate") },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        viewModel.duplicate()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        confirmDelete = true
                                    },
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
            )
        },
        snackbarHost = { SnackbarHost(snackHost) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TypeSelector(state.type, viewModel::setType)
            AmountDisplay(
                amountMinor = state.amountMinor,
                currency = state.currencyCode,
                type = state.type,
            )
            Keypad(
                onDigit = { d -> viewModel.appendDigit(d, decimals = 2) },
                onBackspace = viewModel::backspace,
                onClear = viewModel::clearAmount,
            )

            HorizontalDivider()

            AccountRow("From account", state.accounts, state.accountId, viewModel::setAccount)
            if (state.type == TransactionType.TRANSFER) {
                AccountRow(
                    label = "To account",
                    accounts = state.accounts.filter { it.id != state.accountId },
                    selectedId = state.transferToAccountId,
                    onSelect = viewModel::setTransferTo,
                )
            } else {
                CategoryGrid(state, onPick = viewModel::setCategory)
            }
            DatePickerField(
                date = state.date,
                onDateChange = viewModel::setDate,
            )
            OutlinedTextField(
                value = state.notes,
                onValueChange = viewModel::setNotes,
                label = { Text("Notes (optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                maxLines = 3,
            )
            TagPicker(
                selected = state.selectedTags,
                input = state.tagInput,
                known = state.knownTags.map { it.name },
                onInputChange = viewModel::setTagInput,
                onAdd = viewModel::addTag,
                onCommit = viewModel::commitTagInput,
                onRemove = viewModel::removeTag,
            )
            Button(
                onClick = viewModel::save,
                enabled = state.canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("Save", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete transaction?") },
            text = { Text("This permanently removes the transaction and updates affected balances.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.deleteCurrent()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun TypeSelector(current: TransactionType, onChange: (TransactionType) -> Unit) {
    val types = listOf(
        TransactionType.EXPENSE to "Expense",
        TransactionType.INCOME to "Income",
        TransactionType.TRANSFER to "Transfer",
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        types.forEach { (t, label) ->
            FilterChip(
                selected = current == t,
                onClick = { onChange(t) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(),
            )
        }
    }
}

@Composable
private fun AmountDisplay(amountMinor: Long, currency: String, type: TransactionType) {
    val color = when (type) {
        TransactionType.INCOME -> com.spentry.app.ui.theme.IncomeGreen
        TransactionType.EXPENSE -> com.spentry.app.ui.theme.ExpenseRed
        TransactionType.TRANSFER -> com.spentry.app.ui.theme.TransferBlue
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(currency, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        Text(
            text = MoneyFormatter.format(Money(amountMinor, currency)),
            color = color,
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun Keypad(onDigit: (Int) -> Unit, onBackspace: () -> Unit, onClear: () -> Unit) {
    val rows = listOf(
        listOf("1","2","3"),
        listOf("4","5","6"),
        listOf("7","8","9"),
        listOf("C","0","⌫"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    KeyButton(key = key, modifier = Modifier.weight(1f)) {
                        when (key) {
                            "C" -> onClear()
                            "⌫" -> onBackspace()
                            else -> onDigit(key.toInt())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyButton(key: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.height(56.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (key == "⌫") {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace")
            } else {
                Text(key, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold))
            }
        }
    }
}

@Composable
private fun AccountRow(
    label: String,
    accounts: List<com.spentry.app.data.db.entity.AccountEntity>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        if (accounts.isEmpty()) {
            Text(
                "No accounts yet. Create one from Accounts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(accounts, key = { it.id }) { acct ->
                    AssistChip(
                        onClick = { onSelect(acct.id) },
                        label = { Text(acct.name) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(acct.colorArgb))
                            )
                        },
                        colors = if (selectedId == acct.id)
                            AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        else AssistChipDefaults.assistChipColors(),
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryGrid(state: AddTxUiState, onPick: (Long) -> Unit) {
    Column {
        Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.visibleCategories, key = { it.id }) { cat ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (state.categoryId == cat.id) MaterialTheme.colorScheme.primaryContainer
                            else Color.Transparent
                        )
                        .padding(vertical = 8.dp),
                ) {
                    Box(modifier = Modifier.clip(CircleShape).background(Color.Transparent)) {
                        CategoryAvatar(iconName = cat.icon, colorArgb = cat.colorArgb)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        cat.name,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 2,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.dp)
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.height(0.dp))
                    androidx.compose.material3.TextButton(
                        onClick = { onPick(cat.id) },
                        contentPadding = PaddingValues(0.dp),
                    ) {}
                }
            }
        }
        // Tap-anywhere selector below the row (simpler than complex chip behavior).
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.visibleCategories, key = { it.id }) { cat ->
                AssistChip(
                    onClick = { onPick(cat.id) },
                    label = { Text(cat.name) },
                    colors = if (state.categoryId == cat.id)
                        AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    else AssistChipDefaults.assistChipColors(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerField(date: LocalDate, onDateChange: (LocalDate) -> Unit) {
    var show by remember { mutableStateOf(false) }
    Surface(
        onClick = { show = true },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Date", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(date.formatLong(), style = MaterialTheme.typography.titleMedium)
        }
    }
    if (show) {
        val initialMillis = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { show = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val ld = Instant.fromEpochMilliseconds(millis)
                            .toLocalDateTime(TimeZone.UTC).date
                        onDateChange(ld)
                    }
                    show = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { show = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun TagPicker(
    selected: List<String>,
    input: String,
    known: List<String>,
    onInputChange: (String) -> Unit,
    onAdd: (String) -> Unit,
    onCommit: () -> Unit,
    onRemove: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Tags", style = MaterialTheme.typography.labelLarge)

        if (selected.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(selected, key = { it }) { name ->
                    AssistChip(
                        onClick = { onRemove(name) },
                        label = { Text(name) },
                        trailingIcon = {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Remove $name",
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
            }
        }

        OutlinedTextField(
            value = input,
            onValueChange = onInputChange,
            label = { Text("Add tag") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onCommit() }),
        )

        val suggestions = run {
            val query = input.trim().lowercase()
            known.asSequence()
                .filter { tag -> selected.none { it.equals(tag, ignoreCase = true) } }
                .filter { tag -> query.isEmpty() || tag.lowercase().contains(query) }
                .take(8)
                .toList()
        }
        if (suggestions.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(suggestions, key = { it }) { tag ->
                    AssistChip(
                        onClick = { onAdd(tag) },
                        label = { Text(tag) },
                    )
                }
            }
        }
    }
}
