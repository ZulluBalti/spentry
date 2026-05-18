package com.spentry.app.ui.screens.more

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditScore
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.ui.components.IconAvatar

private data class MoreItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val colorArgb: Long,
    val count: Int?,
    val onClick: () -> Unit,
)

@Composable
fun MoreScreen(
    contentPadding: PaddingValues,
    onAccounts: () -> Unit,
    onCategories: () -> Unit,
    onBudgets: () -> Unit,
    onGoals: () -> Unit,
    onDebts: () -> Unit,
    onRecurring: () -> Unit,
    onCalendar: () -> Unit,
    onBackup: () -> Unit,
    onSettings: () -> Unit,
    viewModel: MoreViewModel = hiltViewModel(),
) {
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val items = listOf(
        MoreItem("Accounts", "Wallets, cards, cash", Icons.Default.AccountBalanceWallet, 0xFF7C5CFF, counts.accounts, onAccounts),
        MoreItem("Categories", "Customize your category list", Icons.Default.Category, 0xFFFF6BB5, counts.categories, onCategories),
        MoreItem("Budgets", "Stay on top of your spending", Icons.Default.PieChart, 0xFFFFC857, counts.budgets, onBudgets),
        MoreItem("Calendar", "See spending day by day", Icons.Default.CalendarMonth, 0xFFFF8A65, null, onCalendar),
        MoreItem("Goals", "Save for what matters", Icons.Default.Savings, 0xFF3DDC97, counts.goals, onGoals),
        MoreItem("Debts", "Money owed and lent", Icons.Default.CreditScore, 0xFFFF5C8A, counts.debts, onDebts),
        MoreItem("Recurring", "Auto-create regular transactions", Icons.Default.Replay, 0xFF4FC3F7, counts.recurring, onRecurring),
        MoreItem("Backup & restore", "Local file or auto-backup to a folder", Icons.Default.Backup, 0xFF26B07A, null, onBackup),
        MoreItem("Settings", "Currency, theme, and more", Icons.Default.Settings, 0xFFB7AECC, null, onSettings),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items.forEach { item ->
            item {
                Card(
                    onClick = item.onClick,
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconAvatar(icon = item.icon, color = androidx.compose.ui.graphics.Color(item.colorArgb.toInt()))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (item.count != null && item.count > 0) {
                            Text(
                                item.count.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
