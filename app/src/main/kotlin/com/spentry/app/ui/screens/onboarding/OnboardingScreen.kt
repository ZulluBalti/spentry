package com.spentry.app.ui.screens.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.core.money.Money
import com.spentry.app.ui.components.GradientCard
import com.spentry.app.ui.theme.SpentryGradients

@Composable
fun OnboardingScreen(
    onDone: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var balanceField by remember { mutableStateOf("0") }

    LaunchedEffect(state.done) { if (state.done) onDone() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        GradientCard(
            colors = SpentryGradients.Hero,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = 24.dp,
        ) {
            Column {
                Text("Welcome to Spentry", color = Color.White, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(6.dp))
                Text("Track money, your way. Offline. Open source. No accounts.", color = Color.White.copy(alpha = 0.9f))
            }
        }

        Text("Pick your base currency", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.currencies, key = { it.code }) { c ->
                AssistChip(
                    onClick = { viewModel.setBaseCurrency(c.code) },
                    label = { Text("${c.code} ${c.symbol}") },
                    colors = if (state.baseCurrency == c.code)
                        AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    else AssistChipDefaults.assistChipColors(),
                )
            }
        }

        Text("Create your first account", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.accountName,
                    onValueChange = viewModel::setAccountName,
                    label = { Text("Account name (e.g. Cash, Bank)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = balanceField,
                    onValueChange = { txt ->
                        balanceField = txt
                        viewModel.setInitialBalance(Money.fromMajorString(txt, state.baseCurrency)?.amountMinor ?: 0L)
                    },
                    label = { Text("Starting balance") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
        }

        Button(
            onClick = viewModel::finish,
            enabled = state.canFinish,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
        ) { Text("Get started", style = MaterialTheme.typography.titleMedium) }
    }
}
