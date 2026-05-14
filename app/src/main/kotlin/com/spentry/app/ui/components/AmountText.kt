package com.spentry.app.ui.components

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.spentry.app.core.money.Money
import com.spentry.app.core.money.MoneyFormatter
import com.spentry.app.domain.model.TransactionType
import com.spentry.app.ui.theme.ExpenseRed
import com.spentry.app.ui.theme.IncomeGreen
import com.spentry.app.ui.theme.TransferBlue

@Composable
fun AmountText(
    money: Money,
    type: TransactionType? = null,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    explicitColor: Color? = null,
    showSign: Boolean = true,
) {
    val display = MoneyFormatter.format(money)
    val prefix = when {
        !showSign -> ""
        type == TransactionType.INCOME -> "+"
        type == TransactionType.EXPENSE -> "-"
        else -> ""
    }
    val color = explicitColor ?: when (type) {
        TransactionType.INCOME -> IncomeGreen
        TransactionType.EXPENSE -> ExpenseRed
        TransactionType.TRANSFER -> TransferBlue
        null -> LocalContentColor.current
    }
    Text(
        text = "$prefix$display",
        modifier = modifier,
        style = style,
        color = color,
    )
}
