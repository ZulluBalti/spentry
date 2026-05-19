package com.spentry.app.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.ui.components.CurrencySelectorField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FxRatesScreen(
    onBack: () -> Unit,
    viewModel: FxRatesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<FxRateRow?>(null) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Exchange rates") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Rates are stored offline. Edit any to fit today's market — tap a row to change it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CurrencySelectorField(
                    label = "From currency",
                    selectedCode = state.baseCode,
                    currencies = state.currencies,
                    onSelect = viewModel::setBase,
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.rows.isEmpty()) {
                    item {
                        Text(
                            "No other enabled currencies. Enable more from Onboarding or set them up via your accounts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(state.rows, key = { it.quote.code }) { row ->
                        Card(
                            onClick = { editing = row },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "1 ${state.baseCode} = ${formatRate(row.rate)} ${row.quote.code}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                    Text(
                                        row.quote.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (row.userOverride) {
                                    Spacer(Modifier.width(8.dp))
                                    AssistChip(onClick = { editing = row }, label = { Text("Edited") })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { row ->
        RateEditDialog(
            baseCode = state.baseCode,
            row = row,
            onDismiss = { editing = null },
            onSave = { newRate ->
                viewModel.setRate(row.quote.code, newRate)
                editing = null
            },
        )
    }
}

@Composable
private fun RateEditDialog(
    baseCode: String,
    row: FxRateRow,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
) {
    var text by remember(row.quote.code, row.rate) {
        mutableStateOf(formatRate(row.rate))
    }
    val parsed = text.trim().toDoubleOrNull()
    val valid = parsed != null && parsed > 0.0 && parsed.isFinite()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("1 $baseCode in ${row.quote.code}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Enter how many ${row.quote.code} equals one $baseCode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Rate") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (parsed != null) onSave(parsed) },
                enabled = valid,
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun formatRate(value: Double): String {
    if (value <= 0.0 || !value.isFinite()) return "—"
    val decimals = when {
        value >= 100 -> 2
        value >= 1 -> 4
        value >= 0.01 -> 5
        else -> 7
    }
    return "%.${decimals}f".format(value).trimEnd('0').trimEnd('.')
}
