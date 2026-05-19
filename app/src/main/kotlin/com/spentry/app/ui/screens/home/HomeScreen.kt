package com.spentry.app.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.core.money.Money
import com.spentry.app.core.money.MoneyFormatter
import com.spentry.app.ui.components.AmountText
import com.spentry.app.ui.components.CategoryAvatar
import com.spentry.app.ui.components.HeroSurface

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    onAccountClick: (Long) -> Unit = {},
    onTransactionClick: (Long) -> Unit = {},
    onSeeAllTransactionsClick: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { HeroCard(state) }
        item { MonthSummaryRow(state) }
        if (state.accounts.isNotEmpty()) {
            item {
                SectionHeader("Accounts")
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.accounts, key = { it.id }) { acct ->
                        AccountChip(
                            name = acct.name,
                            money = Money(acct.balanceMinor, acct.currencyCode),
                            colorArgb = acct.colorArgb,
                            iconName = acct.icon,
                            onClick = { onAccountClick(acct.id) },
                        )
                    }
                }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionHeader("Recent activity")
                if (state.recent.isNotEmpty()) {
                    androidx.compose.material3.TextButton(onClick = onSeeAllTransactionsClick) {
                        Text("See all")
                    }
                }
            }
        }
        if (state.recent.isEmpty() && !state.loading) {
            item {
                EmptyHint("No transactions yet. Tap the + button to log your first one.")
            }
        } else {
            items(state.recent, key = { it.tx.id }) { row ->
                TransactionRowItem(row, onClick = { onTransactionClick(row.tx.id) })
            }
        }
    }
}

@Composable
private fun HeroCard(state: HomeUiState) {
    HeroSurface(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 24.dp,
    ) {
        Column {
            Text(
                "Total balance",
                color = LocalContentColor.current.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = MoneyFormatter.format(state.totalBalance),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                MiniStat("Income", MoneyFormatter.format(state.monthIncome))
                MiniStat("Expense", MoneyFormatter.format(state.monthExpense))
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column {
        Text(
            label,
            color = LocalContentColor.current.copy(alpha = 0.75f),
            style = MaterialTheme.typography.labelMedium,
        )
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun MonthSummaryRow(state: HomeUiState) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroSurface(
            modifier = Modifier.weight(1f),
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            cornerRadius = 18.dp,
            contentPadding = 16.dp,
        ) {
            Column {
                Text(
                    "Income this month",
                    color = LocalContentColor.current.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.labelMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    MoneyFormatter.format(state.monthIncome),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
        HeroSurface(
            modifier = Modifier.weight(1f),
            containerColor = MaterialTheme.colorScheme.errorContainer,
            cornerRadius = 18.dp,
            contentPadding = 16.dp,
        ) {
            Column {
                Text(
                    "Spent this month",
                    color = LocalContentColor.current.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.labelMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    MoneyFormatter.format(state.monthExpense),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}

@Composable
private fun AccountChip(
    name: String,
    money: Money,
    colorArgb: Int,
    iconName: String,
    onClick: () -> Unit,
) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.width(170.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            CategoryAvatar(iconName = iconName, colorArgb = colorArgb, size = 32.dp)
            Spacer(Modifier.height(8.dp))
            Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(
                MoneyFormatter.format(money),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TransactionRowItem(row: TransactionRow, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val color = row.category?.colorArgb ?: 0xFFB7AECC.toInt()
            val iconName = row.category?.icon ?: "MoreHoriz"
            CategoryAvatar(iconName = iconName, colorArgb = color)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                val title = when (row.tx.type) {
                    com.spentry.app.domain.model.TransactionType.TRANSFER ->
                        "Transfer to ${row.transferToName ?: "—"}"
                    else -> row.category?.name ?: row.tx.notes?.takeIf { it.isNotBlank() } ?: "Uncategorized"
                }
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    text = buildString {
                        append(row.accountName)
                        if (!row.tx.notes.isNullOrBlank() && row.tx.type != com.spentry.app.domain.model.TransactionType.TRANSFER) {
                            append(" • ")
                            append(row.tx.notes)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            AmountText(
                money = Money(row.tx.amountMinor, row.tx.currencyCode),
                type = row.tx.type,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
