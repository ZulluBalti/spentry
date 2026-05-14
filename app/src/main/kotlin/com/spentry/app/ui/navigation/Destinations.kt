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

    const val Categories = "categories"
    const val Budgets = "budgets"
    const val Goals = "goals"
    const val Debts = "debts"
    const val Recurring = "recurring"
    const val Settings = "settings"
}
