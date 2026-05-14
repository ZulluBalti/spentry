package com.spentry.app.ui.screens.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spentry.app.ui.components.GradientCard
import com.spentry.app.ui.theme.SpentryGradients

@Composable
fun AnalyticsScreen(contentPadding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        GradientCard(
            colors = SpentryGradients.Aurora,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = 20.dp,
        ) {
            Column {
                Text("Insights", color = Color.White, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.height(4.dp))
                Text(
                    "Charts and reports are coming soon: by-category pie, trend lines, calendar heatmap.",
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Roadmap", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                Spacer(Modifier.height(8.dp))
                listOf(
                    "Pie chart of expenses by category",
                    "Monthly trend (income vs expense)",
                    "Calendar heatmap of daily spend",
                    "Budget progress dashboard",
                    "Net worth over time",
                ).forEach {
                    Text("•  $it", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
