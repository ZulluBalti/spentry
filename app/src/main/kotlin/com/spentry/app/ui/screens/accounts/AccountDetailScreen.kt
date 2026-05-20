package com.spentry.app.ui.screens.accounts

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.core.money.Money
import com.spentry.app.core.money.MoneyFormatter
import com.spentry.app.core.time.formatRelative
import com.spentry.app.core.time.today
import com.spentry.app.domain.model.TransactionType
import com.spentry.app.ui.components.AmountText
import com.spentry.app.ui.components.CategoryAvatar
import com.spentry.app.ui.components.EmptyState
import com.spentry.app.ui.components.HeroSurface
import com.spentry.app.ui.theme.ExpenseRed
import com.spentry.app.ui.theme.IncomeGreen
import com.spentry.app.ui.theme.TransferBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onTransactionClick: (Long) -> Unit,
    viewModel: AccountDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val account = state.account
    val todayDate = androidx.compose.runtime.remember { today() }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(account?.name ?: "Account") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    if (account != null) {
                        IconButton(onClick = { onEdit(account.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit account")
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (account == null) {
            Box(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (state.loading) "Loading..." else "Account not found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { HeroCard(account) }
            item { StatsRow(account) }
            item {
                Text(
                    "Activity",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
            if (state.transactions.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = "No transactions yet",
                        subtitle = "Activity on this account will show up here.",
                    )
                }
            } else {
                items(state.transactions, key = { it.tx.id }) { row ->
                    TxRow(
                        row = row,
                        today = todayDate,
                        onClick = { onTransactionClick(row.tx.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroCard(account: com.spentry.app.data.db.dao.AccountWithBalance) {
    HeroSurface(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentPadding = 24.dp,
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryAvatar(iconName = account.icon, colorArgb = account.colorArgb, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        account.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        account.currencyCode,
                        color = LocalContentColor.current.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Current balance",
                color = LocalContentColor.current.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                MoneyFormatter.format(Money(account.balanceMinor, account.currencyCode)),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Starting: ${MoneyFormatter.format(Money(account.initialBalanceMinor, account.currencyCode))}",
                color = LocalContentColor.current.copy(alpha = 0.75f),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun StatsRow(account: com.spentry.app.data.db.dao.AccountWithBalance) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatCard(
            label = "Income",
            value = MoneyFormatter.format(Money(account.incomeMinor, account.currencyCode)),
            color = IncomeGreen,
            modifier = Modifier.weight(1f),
        )
        StatCard(
            label = "Expense",
            value = MoneyFormatter.format(Money(account.expenseMinor, account.currencyCode)),
            color = ExpenseRed,
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(2.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatCard(
            label = "Transfers in",
            value = MoneyFormatter.format(Money(account.transferInMinor, account.currencyCode)),
            color = TransferBlue,
            modifier = Modifier.weight(1f),
        )
        StatCard(
            label = "Transfers out",
            value = MoneyFormatter.format(Money(account.transferOutMinor, account.currencyCode)),
            color = TransferBlue,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(),
        modifier = modifier,
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = color,
            )
        }
    }
}

@Composable
private fun TxRow(row: AccountTxRow, today: kotlinx.datetime.LocalDate, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val color = row.category?.colorArgb ?: 0xFFB7AECC.toInt()
            val iconName = row.category?.icon ?: "MoreHoriz"
            CategoryAvatar(iconName = iconName, colorArgb = color)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                val title = when (row.tx.type) {
                    TransactionType.TRANSFER ->
                        if (row.incomingForThisAccount) "Transfer from ${row.otherAccountName ?: "—"}"
                        else "Transfer to ${row.otherAccountName ?: "—"}"
                    else -> row.category?.name ?: row.tx.notes?.takeIf { it.isNotBlank() } ?: "Uncategorized"
                }
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    text = buildString {
                        append(row.tx.date.formatRelative(today))
                        if (!row.tx.notes.isNullOrBlank() && row.tx.type != TransactionType.TRANSFER) {
                            append(" • ")
                            append(row.tx.notes)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            if (row.tx.type == TransactionType.TRANSFER) {
                val sign = if (row.incomingForThisAccount) "+" else "-"
                Text(
                    text = "$sign${MoneyFormatter.format(Money(row.tx.amountMinor, row.tx.currencyCode))}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TransferBlue,
                )
            } else {
                AmountText(
                    money = Money(row.tx.amountMinor, row.tx.currencyCode),
                    type = row.tx.type,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
