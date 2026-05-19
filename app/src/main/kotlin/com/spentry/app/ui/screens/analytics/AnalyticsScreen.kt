package com.spentry.app.ui.screens.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spentry.app.core.money.MoneyFormatter
import com.spentry.app.ui.components.CategoryAvatar
import com.spentry.app.ui.components.HeroSurface
import com.spentry.app.ui.theme.ExpenseRed
import com.spentry.app.ui.theme.IncomeGreen

private val DonutPalette = listOf(
    Color(0xFF7C5CFF), Color(0xFFFF6BB5), Color(0xFF3DDC97), Color(0xFFFFC857),
    Color(0xFF4FC3F7), Color(0xFFFF8A65), Color(0xFFE34F95), Color(0xFF26B07A),
    Color(0xFFE0A93B), Color(0xFF3D8BFD), Color(0xFFB7AECC), Color(0xFFFF5C8A),
)

@Composable
fun AnalyticsScreen(
    contentPadding: PaddingValues,
    viewModel: AnalyticsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val net = state.totalIncome.amountMinor - state.totalExpense.amountMinor

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp, end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 96.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HeroSurface(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentPadding = 20.dp,
        ) {
            Column {
                Text(
                    "Insights",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${state.from} → ${state.to}",
                    color = LocalContentColor.current.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    HeroStat("Income", MoneyFormatter.format(state.totalIncome))
                    HeroStat("Expense", MoneyFormatter.format(state.totalExpense))
                    HeroStat(
                        "Net",
                        if (net >= 0) "+${MoneyFormatter.format(state.totalIncome.copy(amountMinor = net))}"
                        else MoneyFormatter.format(state.totalExpense.copy(amountMinor = net)),
                    )
                }
            }
        }

        RangeSelector(state.range, onSelect = viewModel::setRange)

        if (state.expenseByCategory.isNotEmpty()) {
            DonutCard(state)
        } else {
            EmptyCard(text = "No expenses in this range yet.")
        }

        if (state.daily.isNotEmpty()) {
            TrendCard(state)
        }

        if (state.expenseByCategory.isNotEmpty()) {
            TopCategoriesCard(state)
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
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
    }
}

@Composable
private fun RangeSelector(current: AnalyticsRange, onSelect: (AnalyticsRange) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AnalyticsRange.entries.forEach { r ->
            FilterChip(
                selected = current == r,
                onClick = { onSelect(r) },
                label = { Text(r.label) },
            )
        }
    }
}

@Composable
private fun EmptyCard(text: String) {
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors()) {
        Box(
            Modifier.fillMaxWidth().padding(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DonutCard(state: AnalyticsUiState) {
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Expenses by category", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Donut(
                        slices = state.expenseByCategory,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            MoneyFormatter.format(state.totalExpense),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text("spent", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.expenseByCategory.take(6).forEachIndexed { idx, slice ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(colorFor(idx, slice.category?.colorArgb)),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                slice.category?.name ?: "Uncategorized",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            Text(
                                "${(slice.fraction * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Donut(
    slices: List<CategorySlice>,
    modifier: Modifier = Modifier,
) {
    val ring = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.18f
        val diameter = size.minDimension - stroke
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)
        drawArc(
            color = ring,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        var start = -90f
        slices.forEachIndexed { idx, slice ->
            val sweep = slice.fraction * 360f
            if (sweep > 0f) {
                drawArc(
                    color = colorFor(idx, slice.category?.colorArgb),
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt),
                )
                start += sweep
            }
        }
    }
}

@Composable
private fun TrendCard(state: AnalyticsUiState) {
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Daily trend", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                Spacer(Modifier.weight(1f))
                Legend(IncomeGreen, "Income")
                Spacer(Modifier.width(10.dp))
                Legend(ExpenseRed, "Expense")
            }
            TrendChart(
                points = state.daily,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2.2f),
            )
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TrendChart(
    points: List<DailyPoint>,
    modifier: Modifier = Modifier,
) {
    val grid = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    Canvas(modifier = modifier) {
        if (points.isEmpty()) return@Canvas
        val maxVal = points.maxOf { maxOf(it.income.amountMinor, it.expense.amountMinor) }.coerceAtLeast(1L)
        val w = size.width
        val h = size.height
        val padBottom = 8f

        for (i in 0..3) {
            val y = h - padBottom - (h - padBottom) * (i / 3f)
            drawLine(
                color = grid,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
        }

        val n = points.size
        fun xAt(i: Int) = if (n <= 1) w / 2f else (w * i / (n - 1).toFloat())
        fun yAt(v: Long) = (h - padBottom) - (h - padBottom) * (v.toFloat() / maxVal.toFloat())

        val incomePath = Path()
        val expensePath = Path()
        points.forEachIndexed { i, p ->
            val x = xAt(i)
            val yi = yAt(p.income.amountMinor)
            val ye = yAt(p.expense.amountMinor)
            if (i == 0) {
                incomePath.moveTo(x, yi); expensePath.moveTo(x, ye)
            } else {
                incomePath.lineTo(x, yi); expensePath.lineTo(x, ye)
            }
        }
        drawPath(incomePath, color = IncomeGreen, style = Stroke(width = 3f, cap = StrokeCap.Round))
        drawPath(expensePath, color = ExpenseRed, style = Stroke(width = 3f, cap = StrokeCap.Round))
        points.forEachIndexed { i, p ->
            drawCircle(IncomeGreen, radius = 3f, center = Offset(xAt(i), yAt(p.income.amountMinor)))
            drawCircle(ExpenseRed, radius = 3f, center = Offset(xAt(i), yAt(p.expense.amountMinor)))
        }
    }
}

@Composable
private fun TopCategoriesCard(state: AnalyticsUiState) {
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Top categories", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            state.expenseByCategory.take(6).forEachIndexed { idx, slice ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryAvatar(
                        iconName = slice.category?.icon ?: "MoreHoriz",
                        colorArgb = slice.category?.colorArgb ?: colorFor(idx, null).toArgb(),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row {
                            Text(
                                slice.category?.name ?: "Uncategorized",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            Text(
                                MoneyFormatter.format(slice.amount),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { slice.fraction },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = colorFor(idx, slice.category?.colorArgb),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun colorFor(index: Int, categoryArgb: Int?): Color =
    categoryArgb?.let { Color(it) } ?: DonutPalette[index % DonutPalette.size]
