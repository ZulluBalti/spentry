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
import com.spentry.app.ui.screens.accounts.AccountDetailScreen
import com.spentry.app.ui.screens.accounts.AccountsScreen
import com.spentry.app.ui.screens.accounts.EditAccountScreen
import com.spentry.app.ui.screens.addtransaction.AddTransactionScreen
import com.spentry.app.ui.screens.analytics.AnalyticsScreen
import com.spentry.app.ui.screens.backup.BackupScreen
import com.spentry.app.ui.screens.budgets.BudgetsScreen
import com.spentry.app.ui.screens.budgets.EditBudgetScreen
import com.spentry.app.ui.screens.calendar.CalendarScreen
import com.spentry.app.ui.screens.categories.CategoriesScreen
import com.spentry.app.ui.screens.categories.EditCategoryScreen
import com.spentry.app.ui.screens.debts.DebtsScreen
import com.spentry.app.ui.screens.debts.EditDebtScreen
import com.spentry.app.ui.screens.goals.EditGoalScreen
import com.spentry.app.ui.screens.goals.GoalsScreen
import com.spentry.app.ui.screens.home.HomeScreen
import com.spentry.app.ui.screens.more.MoreScreen
import com.spentry.app.ui.screens.onboarding.OnboardingScreen
import com.spentry.app.ui.screens.recurring.EditRecurringScreen
import com.spentry.app.ui.screens.recurring.RecurringScreen
import com.spentry.app.ui.screens.settings.FxRatesScreen
import com.spentry.app.ui.screens.settings.SettingsScreen
import com.spentry.app.ui.screens.transactions.TransactionsScreen

@Composable
fun SpentryNavHost(
    rootViewModel: SpentryRootViewModel = hiltViewModel(),
    openAddTransactionRequested: Boolean = false,
    onOpenAddTransactionConsumed: () -> Unit = {},
) {
    val rootState by rootViewModel.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    val startDestination = if (rootState.needsOnboarding == true) Routes.Onboarding else Routes.Home

    if (rootState.needsOnboarding == null) return // wait for settings to load

    LaunchedEffect(openAddTransactionRequested, rootState.needsOnboarding) {
        if (openAddTransactionRequested && rootState.needsOnboarding == false) {
            navController.navigate(Routes.addTransaction())
            onOpenAddTransactionConsumed()
        }
    }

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
                    onAccountClick = { navController.navigate(Routes.accountDetail(it)) },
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
                    onCalendar = { navController.navigate(Routes.Calendar) },
                    onBackup = { navController.navigate(Routes.Backup) },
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
                    onAccountClick = { navController.navigate(Routes.accountDetail(it)) },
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
            composable(
                route = Routes.AccountDetail,
                arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) {
                AccountDetailScreen(
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.editAccount(it)) },
                    onTransactionClick = { navController.navigate(Routes.addTransaction(it)) },
                )
            }
            composable(Routes.Categories) {
                CategoriesScreen(
                    onBack = { navController.popBackStack() },
                    onAddCategory = { navController.navigate(Routes.editCategory(kind = it.name)) },
                    onCategoryClick = { navController.navigate(Routes.editCategory(id = it)) },
                )
            }
            composable(
                route = Routes.EditCategory,
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("kind") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) {
                EditCategoryScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(Routes.Settings) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onFxRates = { navController.navigate(Routes.FxRates) },
                )
            }
            composable(Routes.FxRates) {
                FxRatesScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.Budgets) {
                BudgetsScreen(
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.editBudget(it)) },
                )
            }
            composable(
                route = Routes.EditBudget,
                arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) {
                EditBudgetScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(Routes.Goals) {
                GoalsScreen(
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.editGoal(it)) },
                )
            }
            composable(
                route = Routes.EditGoal,
                arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) {
                EditGoalScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(Routes.Debts) {
                DebtsScreen(
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.editDebt(it)) },
                )
            }
            composable(
                route = Routes.EditDebt,
                arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) {
                EditDebtScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(Routes.Recurring) {
                RecurringScreen(
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.editRecurring(it)) },
                )
            }
            composable(
                route = Routes.EditRecurring,
                arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) {
                EditRecurringScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(Routes.Backup) {
                BackupScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.Calendar) {
                CalendarScreen(
                    onBack = { navController.popBackStack() },
                    onTransactionClick = { navController.navigate(Routes.addTransaction(it)) },
                )
            }
        }
    }
}
