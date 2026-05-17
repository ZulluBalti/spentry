package com.spentry.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.spentry.app.MainActivity
import com.spentry.app.core.money.Money
import com.spentry.app.core.money.MoneyFormatter
import com.spentry.app.data.db.dao.TransactionDao
import com.spentry.app.data.db.entity.TransactionEntity
import com.spentry.app.data.settings.AppSettings
import com.spentry.app.data.settings.SettingsRepository
import com.spentry.app.domain.model.TransactionType
import com.spentry.app.domain.usecase.todayLocal
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TodayWidgetEntryPoint {
    fun transactionDao(): TransactionDao
    fun settingsRepository(): SettingsRepository
}

class TodayWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            TodayWidgetEntryPoint::class.java,
        )
        val today = todayLocal()
        val settingsFlow = entryPoint.settingsRepository().settings
        val txsFlow = entryPoint.transactionDao().observeBetween(today, today)

        provideContent {
            val settings by settingsFlow.collectAsState(initial = AppSettings())
            val txs by txsFlow.collectAsState(initial = emptyList())
            val state = remember(txs, settings.baseCurrency) {
                computeState(txs, settings.baseCurrency)
            }
            GlanceTheme {
                TodayWidgetContent(state)
            }
        }
    }
}

private data class WidgetState(
    val baseCurrency: String,
    val spentMinor: Long,
    val incomeMinor: Long,
)

private fun computeState(txs: List<TransactionEntity>, baseCurrency: String): WidgetState {
    var spent = 0L
    var income = 0L
    for (tx in txs) {
        val amount = convertToBase(tx.amountMinor, tx.currencyCode, tx.fxRateToBase, baseCurrency)
        when (tx.type) {
            TransactionType.EXPENSE -> spent += amount
            TransactionType.INCOME -> income += amount
            TransactionType.TRANSFER -> Unit
        }
    }
    return WidgetState(baseCurrency, spent, income)
}

private fun convertToBase(amountMinor: Long, currencyCode: String, fxRateToBase: Double?, baseCurrency: String): Long {
    if (currencyCode == baseCurrency) return amountMinor
    val rate = fxRateToBase ?: return amountMinor
    return (amountMinor * rate).toLong()
}

@Composable
private fun TodayWidgetContent(state: WidgetState) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(20.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(14.dp),
        ) {
            Text(
                text = "Spent today",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = MoneyFormatter.format(Money(state.spentMinor, state.baseCurrency)),
                style = TextStyle(
                    color = ColorProvider(ExpenseRedColor),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            if (state.incomeMinor > 0L) {
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = "+ ${MoneyFormatter.format(Money(state.incomeMinor, state.baseCurrency))}",
                    style = TextStyle(
                        color = ColorProvider(IncomeGreenColor),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
            Spacer(modifier = GlanceModifier.defaultWeight())
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(modifier = GlanceModifier.defaultWeight())
                QuickAddButton()
            }
        }
    }
}

private val OpenAddTxParam = ActionParameters.Key<Boolean>(MainActivity.EXTRA_OPEN_ADD_TX)

@Composable
private fun QuickAddButton() {
    Box(
        modifier = GlanceModifier
            .size(width = 70.dp, height = 36.dp)
            .background(ColorProvider(AccentVioletColor))
            .cornerRadius(18.dp)
            .clickable(
                actionStartActivity<MainActivity>(
                    actionParametersOf(OpenAddTxParam to true),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "+ Add",
            style = TextStyle(
                color = ColorProvider(Color.White),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

// Hard-coded to keep parity with the playful palette without pulling the
// material3 theme into Glance (Glance has its own theme primitives).
private val ExpenseRedColor = Color(0xFFE53E5E)
private val IncomeGreenColor = Color(0xFF1FB85A)
private val AccentVioletColor = Color(0xFF7C5CFF)
