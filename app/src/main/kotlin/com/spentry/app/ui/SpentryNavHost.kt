package com.spentry.app.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.spentry.app.ui.navigation.Routes
import com.spentry.app.ui.scaffold.SpentryScaffold
import com.spentry.app.ui.screens.StubScreen
import com.spentry.app.ui.screens.accounts.AccountsScreen
import com.spentry.app.ui.screens.accounts.EditAccountScreen
import com.spentry.app.ui.screens.addtransaction.AddTransactionScreen
import com.spentry.app.ui.screens.analytics.AnalyticsScreen
import com.spentry.app.ui.screens.categories.CategoriesScreen
import com.spentry.app.ui.screens.home.HomeScreen
import com.spentry.app.ui.screens.more.MoreScreen
import com.spentry.app.ui.screens.onboarding.OnboardingScreen
import com.spentry.app.ui.screens.settings.SettingsScreen
import com.spentry.app.ui.screens.transactions.TransactionsScreen

@Composable
fun SpentryNavHost(rootViewModel: SpentryRootViewModel = hiltViewModel()) {
    val rootState by rootViewModel.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    val startDestination = if (rootState.needsOnboarding == true) Routes.Onboarding else Routes.Home

    if (rootState.needsOnboarding == null) return // wait for settings to load

    SpentryScaffold(navController = navController) { padding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
        ) {
            composable(Routes.Onboarding) {
                OnboardingScreen(
                    onDone = {
                        navController.navigate(Routes.Home) {
                            popUpTo(Routes.Onboarding) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.Home) {
                HomeScreen(
                    contentPadding = padding,
                    onAccountClick = { navController.navigate(Routes.editAccount(it)) },
                    onTransactionClick = { navController.navigate(Routes.addTransaction(it)) },
                    onSeeAllTransactionsClick = { navController.navigate(Routes.Transactions) },
                )
            }
            composable(Routes.Transactions) {
                TransactionsScreen(
                    contentPadding = padding,
                    onTransactionClick = { navController.navigate(Routes.addTransaction(it)) },
                )
            }
            composable(Routes.Analytics) {
                AnalyticsScreen(contentPadding = padding)
            }
            composable(Routes.More) {
                MoreScreen(
                    contentPadding = padding,
                    onAccounts = { navController.navigate(Routes.Accounts) },
                    onCategories = { navController.navigate(Routes.Categories) },
                    onBudgets = { navController.navigate(Routes.Budgets) },
                    onGoals = { navController.navigate(Routes.Goals) },
                    onDebts = { navController.navigate(Routes.Debts) },
                    onRecurring = { navController.navigate(Routes.Recurring) },
                    onBackup = { navController.navigate("backup_stub") },
                    onSettings = { navController.navigate(Routes.Settings) },
                )
            }

            composable(
                route = Routes.AddTransaction,
                arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) {
                AddTransactionScreen(
                    onClose = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }

            composable(Routes.Accounts) {
                AccountsScreen(
                    onBack = { navController.popBackStack() },
                    onAccountClick = { navController.navigate(Routes.editAccount(it)) },
                    onAddAccount = { navController.navigate(Routes.editAccount()) },
                )
            }
            composable(
                route = Routes.EditAccount,
                arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) {
                EditAccountScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(Routes.Categories) {
                CategoriesScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.Settings) {
                SettingsScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.Budgets) {
                StubScreen("Budgets", onBack = { navController.popBackStack() },
                    body = "Budget tracker coming soon. Set monthly or weekly limits per category and watch your progress.")
            }
            composable(Routes.Goals) {
                StubScreen("Goals", onBack = { navController.popBackStack() },
                    body = "Set savings goals with a target and a deadline, and we'll show your progress.")
            }
            composable(Routes.Debts) {
                StubScreen("Debts", onBack = { navController.popBackStack() },
                    body = "Track money you owe or have lent, with partial payments and due dates.")
            }
            composable(Routes.Recurring) {
                StubScreen("Recurring", onBack = { navController.popBackStack() },
                    body = "Schedule recurring income or expense — subscriptions, rent, salary. We'll auto-create them on time.")
            }
            composable("backup_stub") {
                StubScreen("Backup & restore", onBack = { navController.popBackStack() },
                    body = "Export/import JSON or CSV, and auto-backup to a folder you pick.")
            }
        }
    }
}
