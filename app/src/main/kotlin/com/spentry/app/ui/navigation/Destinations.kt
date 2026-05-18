package com.spentry.app.ui.navigation

object Routes {
    const val Onboarding = "onboarding"
    const val Home = "home"
    const val Transactions = "transactions"
    const val Analytics = "analytics"
    const val More = "more"

    const val AddTransaction = "add_tx?id={id}"
    fun addTransaction(id: Long? = null) = if (id == null) "add_tx" else "add_tx?id=$id"

    const val Accounts = "accounts"
    const val EditAccount = "account/edit?id={id}"
    fun editAccount(id: Long? = null) = if (id == null) "account/edit" else "account/edit?id=$id"
    const val AccountDetail = "account/detail?id={id}"
    fun accountDetail(id: Long) = "account/detail?id=$id"

    const val Categories = "categories"
    const val EditCategory = "category/edit?id={id}&kind={kind}"
    fun editCategory(id: Long? = null, kind: String? = null): String {
        val params = buildList {
            if (id != null) add("id=$id")
            if (kind != null) add("kind=$kind")
        }
        return if (params.isEmpty()) "category/edit" else "category/edit?" + params.joinToString("&")
    }

    const val Budgets = "budgets"
    const val EditBudget = "budget/edit?id={id}"
    fun editBudget(id: Long? = null) = if (id == null) "budget/edit" else "budget/edit?id=$id"

    const val Goals = "goals"
    const val EditGoal = "goal/edit?id={id}"
    fun editGoal(id: Long? = null) = if (id == null) "goal/edit" else "goal/edit?id=$id"

    const val Debts = "debts"
    const val EditDebt = "debt/edit?id={id}"
    fun editDebt(id: Long? = null) = if (id == null) "debt/edit" else "debt/edit?id=$id"

    const val Recurring = "recurring"
    const val EditRecurring = "recurring/edit?id={id}"
    fun editRecurring(id: Long? = null) = if (id == null) "recurring/edit" else "recurring/edit?id=$id"

    const val Backup = "backup"
    const val Settings = "settings"
    const val FxRates = "settings/fx_rates"
    const val Calendar = "calendar"
}
