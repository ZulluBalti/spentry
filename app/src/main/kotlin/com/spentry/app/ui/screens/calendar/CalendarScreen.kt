package com.spentry.app.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Today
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.core.money.Money
import com.spentry.app.core.money.MoneyFormatter
import com.spentry.app.ui.components.AmountText
import com.spentry.app.ui.components.CategoryAvatar
import com.spentry.app.ui.components.HeroSurface
import com.spentry.app.ui.theme.ExpenseRed
import com.spentry.app.ui.theme.IncomeGreen
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onBack: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Calendar") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = viewModel::jumpToToday) {
                        Icon(Icons.Default.Today, contentDescription = "Today")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MonthHeroCard(state = state)
            }
            item {
                MonthNavRow(
                    month = state.visibleMonth,
                    onPrev = viewModel::showPreviousMonth,
                    onNext = viewModel::showNextMonth,
                )
            }
            item {
                MonthGrid(
                    state = state,
                    onSelect = viewModel::selectDate,
                )
            }
            item {
                SelectedDayHeader(state)
            }
            if (state.selectedRows.isEmpty()) {
                item {
                    EmptyDayCard()
                }
            } else {
                items(state.selectedRows, key = { it.tx.id }) { row ->
                    TxCard(row = row, onClick = { onTransactionClick(row.tx.id) })
                }
            }
        }
    }
}

@Composable
private fun MonthHeroCard(state: CalendarUiState) {
    val net = state.monthIncome.amountMinor - state.monthExpense.amountMinor
    HeroSurface(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentPadding = 20.dp,
    ) {
        Column {
            Text(
                "${monthName(state.visibleMonth.month)} ${state.visibleMonth.year}",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                HeroStat("Income", MoneyFormatter.format(state.monthIncome))
                HeroStat("Expense", MoneyFormatter.format(state.monthExpense))
                HeroStat(
                    "Net",
                    if (net >= 0) "+${MoneyFormatter.format(state.monthIncome.copy(amountMinor = net))}"
                    else MoneyFormatter.format(state.monthExpense.copy(amountMinor = net)),
                )
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String) {
    Column {
        Text(
            label,
            color = LocalContentColor.current.copy(alpha = 0.75f),
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun MonthNavRow(month: LocalDate, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrev) { Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month") }
        Spacer(Modifier.weight(1f))
        Text(
            "${monthName(month.month)} ${month.year}",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onNext) { Icon(Icons.Default.ChevronRight, contentDescription = "Next month") }
    }
}

@Composable
private fun MonthGrid(state: CalendarUiState, onSelect: (LocalDate) -> Unit) {
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors()) {
        Column(Modifier.padding(8.dp)) {
            Row(Modifier.fillMaxWidth()) {
                state.weekdayHeaders.forEach { label ->
                    Box(modifier = Modifier.weight(1f).padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            for (week in 0 until 6) {
                Row(Modifier.fillMaxWidth()) {
                    for (dow in 0 until 7) {
                        val cell = state.cells[week * 7 + dow]
                        DayCellView(
                            cell = cell,
                            selected = cell.date == state.selectedDate,
                            modifier = Modifier.weight(1f).aspectRatio(1f).padding(2.dp),
                            onClick = { onSelect(cell.date) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCellView(
    cell: DayCell,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val baseAlpha = if (cell.inMonth) 1f else 0.35f
    val containerColor = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        cell.isToday -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    val border = if (cell.isToday && !selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    } else Color.Transparent

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .border(
                width = if (border == Color.Transparent) 0.dp else 1.dp,
                color = border,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(4.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = cell.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (cell.isToday || selected) FontWeight.Bold else FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = baseAlpha),
            )
            Spacer(Modifier.weight(1f))
            if (cell.hasActivity && cell.inMonth) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (cell.incomeMinor > 0L) {
                        Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(IncomeGreen))
                    }
                    if (cell.expenseMinor > 0L) {
                        Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(ExpenseRed))
                    }
                }
            } else {
                Spacer(Modifier.height(5.dp))
            }
        }
    }
}

@Composable
private fun SelectedDayHeader(state: CalendarUiState) {
    val date = state.selectedDate
    val cell = state.cells.firstOrNull { it.date == date }
    val income = cell?.incomeMinor ?: 0L
    val expense = cell?.expenseMinor ?: 0L
    val count = state.selectedRows.size

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${date.dayOfMonth} ${monthName(date.month)} ${date.year}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (count == 0) "No activity" else "$count transaction${if (count == 1) "" else "s"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (income > 0L || expense > 0L) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (income > 0L) {
                    DayTotalChip(
                        label = "+${MoneyFormatter.format(Money(income, state.baseCurrency))}",
                        color = IncomeGreen,
                    )
                }
                if (expense > 0L) {
                    DayTotalChip(
                        label = "-${MoneyFormatter.format(Money(expense, state.baseCurrency))}",
                        color = ExpenseRed,
                    )
                }
            }
        }
    }
}

@Composable
private fun DayTotalChip(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = color,
        )
    }
}

@Composable
private fun EmptyDayCard() {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors()) {
        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                "Nothing on this day yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TxCard(row: CalendarTxRow, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryAvatar(
                iconName = row.category?.icon ?: "MoreHoriz",
                colorArgb = row.category?.colorArgb ?: 0xFFB7AECC.toInt(),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = row.category?.name ?: row.tx.notes?.takeIf { it.isNotBlank() } ?: "Uncategorized",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                )
                Text(
                    text = row.accountName,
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

private fun monthName(month: Month): String = when (month) {
    Month.JANUARY -> "January"
    Month.FEBRUARY -> "February"
    Month.MARCH -> "March"
    Month.APRIL -> "April"
    Month.MAY -> "May"
    Month.JUNE -> "June"
    Month.JULY -> "July"
    Month.AUGUST -> "August"
    Month.SEPTEMBER -> "September"
    Month.OCTOBER -> "October"
    Month.NOVEMBER -> "November"
    Month.DECEMBER -> "December"
    else -> month.name
}
