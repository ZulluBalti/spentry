package com.spentry.app.ui.screens.debts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.spentry.app.domain.model.DebtDirection
import com.spentry.app.ui.components.CurrencySelectorField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDebtScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: EditDebtViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var totalField by remember(state.id, state.totalAmountMinor, state.currencyCode) {
        mutableStateOf(TextFieldValue(Money(state.totalAmountMinor, state.currencyCode).toMajorString()))
    }
    var paidField by remember(state.id, state.paidAmountMinor, state.currencyCode) {
        mutableStateOf(TextFieldValue(Money(state.paidAmountMinor, state.currencyCode).toMajorString()))
    }

    LaunchedEffect(state.saved) { if (state.saved) onSaved() }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (state.id == null) "New debt" else "Edit debt") },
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
                value = state.personName,
                onValueChange = viewModel::setName,
                label = { Text("Person / Org") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Text("Direction", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.direction == DebtDirection.OWED_TO_ME,
                    onClick = { viewModel.setDirection(DebtDirection.OWED_TO_ME) },
                    label = { Text("Owed to me") },
                )
                FilterChip(
                    selected = state.direction == DebtDirection.OWED_BY_ME,
                    onClick = { viewModel.setDirection(DebtDirection.OWED_BY_ME) },
                    label = { Text("I owe") },
                )
            }

            CurrencySelectorField(
                label = "Currency",
                selectedCode = state.currencyCode,
                currencies = state.currencies,
                onSelect = viewModel::setCurrency,
            )

            OutlinedTextField(
                value = totalField,
                onValueChange = { v ->
                    totalField = v
                    viewModel.setTotal(Money.fromMajorString(v.text, state.currencyCode)?.amountMinor ?: 0L)
                },
                label = { Text("Total amount") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )

            OutlinedTextField(
                value = paidField,
                onValueChange = { v ->
                    paidField = v
                    viewModel.setPaid(Money.fromMajorString(v.text, state.currencyCode)?.amountMinor ?: 0L)
                },
                label = { Text("Paid so far") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )

            OutlinedTextField(
                value = state.notes,
                onValueChange = viewModel::setNotes,
                label = { Text("Notes (optional)") },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Settled", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Mark as fully paid",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = state.settled, onCheckedChange = viewModel::setSettled)
            }

            Button(
                onClick = viewModel::save,
                enabled = state.canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Save debt") }
        }
    }
}
