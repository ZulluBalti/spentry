package com.spentry.app.ui.screens.addtransaction

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.AccountDao
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.TagDao
import com.spentry.app.data.db.dao.TransactionDao
import com.spentry.app.data.db.entity.AccountEntity
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.data.db.entity.TagEntity
import com.spentry.app.data.settings.SettingsRepository
import com.spentry.app.domain.model.CategoryKind
import com.spentry.app.domain.model.TransactionType
import com.spentry.app.domain.usecase.AddTransactionUseCase
import com.spentry.app.domain.usecase.TransactionDraft
import com.spentry.app.domain.usecase.todayLocal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import javax.inject.Inject

data class AddTxUiState(
    val loading: Boolean = true,
    val editing: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountMinor: Long = 0L,
    val currencyCode: String = "USD",
    val accountId: Long? = null,
    val transferToAccountId: Long? = null,
    val categoryId: Long? = null,
    val date: LocalDate = todayLocal(),
    val notes: String = "",
    val selectedTags: List<String> = emptyList(),
    val tagInput: String = "",
    val knownTags: List<TagEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val saved: Boolean = false,
    val deleted: Boolean = false,
    val error: String? = null,
) {
    val canSave: Boolean
        get() = amountMinor > 0 &&
            accountId != null &&
            (type != TransactionType.TRANSFER || (transferToAccountId != null && transferToAccountId != accountId)) &&
            (type == TransactionType.TRANSFER || categoryId != null)

    val visibleCategories: List<CategoryEntity>
        get() = when (type) {
            TransactionType.INCOME -> categories.filter { it.kind == CategoryKind.INCOME && !it.archived }
            TransactionType.EXPENSE -> categories.filter { it.kind == CategoryKind.EXPENSE && !it.archived }
            TransactionType.TRANSFER -> emptyList()
        }
}

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val tagDao: TagDao,
    private val settings: SettingsRepository,
    private val addTransaction: AddTransactionUseCase,
) : ViewModel() {

    private val txId: Long? = savedStateHandle.get<String>("id")?.toLongOrNull()
    private val _state = MutableStateFlow(AddTxUiState())
    val state: StateFlow<AddTxUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val base = settings.settings.first().baseCurrency
            val accts = accountDao.observeActive().first()
            val cats = categoryDao.observeAll().first()
            val tags = tagDao.observeAll().first()
            val existing = txId?.let { transactionDao.getById(it) }
            val existingTagNames: List<String> = if (txId != null) {
                transactionDao.observeTagsForTransaction(txId).first().map { it.name }
            } else emptyList()
            _state.update {
                if (existing != null) {
                    it.copy(
                        loading = false,
                        editing = true,
                        type = existing.type,
                        amountMinor = existing.amountMinor,
                        currencyCode = existing.currencyCode,
                        accountId = existing.accountId,
                        transferToAccountId = existing.transferToAccountId,
                        categoryId = existing.categoryId,
                        date = existing.date,
                        notes = existing.notes ?: "",
                        selectedTags = existingTagNames,
                        knownTags = tags,
                        accounts = accts,
                        categories = cats,
                    )
                } else {
                    it.copy(
                        loading = false,
                        currencyCode = accts.firstOrNull()?.currencyCode ?: base,
                        accountId = accts.firstOrNull()?.id,
                        knownTags = tags,
                        accounts = accts,
                        categories = cats,
                    )
                }
            }
        }
    }

    fun setType(type: TransactionType) {
        _state.update {
            if (type == TransactionType.TRANSFER) {
                it.copy(type = type, categoryId = null)
            } else {
                it.copy(type = type, transferToAccountId = null)
            }
        }
    }

    fun setAmount(minor: Long) {
        _state.update { it.copy(amountMinor = minor.coerceAtLeast(0L)) }
    }

    fun appendDigit(digit: Int, decimals: Int) {
        _state.update {
            val next = it.amountMinor * 10 + digit
            // Cap to avoid overflow before crossing Long bounds.
            val limit = Long.MAX_VALUE / 10
            it.copy(amountMinor = if (it.amountMinor > limit) it.amountMinor else next)
        }
    }

    fun backspace() {
        _state.update { it.copy(amountMinor = it.amountMinor / 10) }
    }

    fun clearAmount() {
        _state.update { it.copy(amountMinor = 0L) }
    }

    fun setAccount(id: Long) {
        val acct = _state.value.accounts.find { it.id == id }
        _state.update {
            it.copy(
                accountId = id,
                currencyCode = acct?.currencyCode ?: it.currencyCode,
                transferToAccountId = if (it.transferToAccountId == id) null else it.transferToAccountId,
            )
        }
    }

    fun setTransferTo(id: Long?) {
        _state.update {
            if (id != null && id == it.accountId) it else it.copy(transferToAccountId = id)
        }
    }

    fun setCategory(id: Long) { _state.update { it.copy(categoryId = id) } }

    fun setDate(date: LocalDate) { _state.update { it.copy(date = date) } }
    fun setNotes(notes: String) { _state.update { it.copy(notes = notes) } }

    fun setTagInput(text: String) { _state.update { it.copy(tagInput = text) } }

    fun addTag(name: String) {
        val normalized = name.trim()
        if (normalized.isEmpty()) return
        _state.update {
            if (it.selectedTags.any { existing -> existing.equals(normalized, ignoreCase = true) }) {
                it.copy(tagInput = "")
            } else {
                it.copy(selectedTags = it.selectedTags + normalized, tagInput = "")
            }
        }
    }

    fun removeTag(name: String) {
        _state.update { it.copy(selectedTags = it.selectedTags.filterNot { t -> t == name }) }
    }

    fun commitTagInput() {
        val current = _state.value.tagInput
        if (current.isNotBlank()) addTag(current)
    }

    fun save() {
        val s = _state.value
        val accountId = s.accountId
        if (!s.canSave || accountId == null) {
            _state.update { it.copy(error = "Fill in amount, account, and category.") }
            return
        }
        viewModelScope.launch {
            runCatching {
                addTransaction(
                    TransactionDraft(
                        id = txId ?: 0L,
                        type = s.type,
                        amountMinor = s.amountMinor,
                        currencyCode = s.currencyCode,
                        accountId = accountId,
                        categoryId = s.categoryId,
                        transferToAccountId = s.transferToAccountId,
                        date = s.date,
                        notes = s.notes.takeIf { it.isNotBlank() },
                        tagNames = (s.selectedTags + listOfNotNull(s.tagInput.takeIf { it.isNotBlank() }))
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinctBy { it.lowercase() },
                    )
                )
            }.fold(
                onSuccess = { _state.update { it.copy(saved = true) } },
                onFailure = { e -> _state.update { it.copy(error = e.message ?: "Failed to save") } },
            )
        }
    }

    fun consumeError() { _state.update { it.copy(error = null) } }

    fun deleteCurrent() {
        val id = txId ?: return
        viewModelScope.launch {
            runCatching { transactionDao.delete(id) }
                .fold(
                    onSuccess = { _state.update { it.copy(deleted = true) } },
                    onFailure = { e -> _state.update { it.copy(error = e.message ?: "Failed to delete") } },
                )
        }
    }

    fun duplicate() {
        val s = _state.value
        val accountId = s.accountId
        if (!s.canSave || accountId == null) {
            _state.update { it.copy(error = "Fill in amount, account, and category.") }
            return
        }
        viewModelScope.launch {
            runCatching {
                addTransaction(
                    TransactionDraft(
                        id = 0L,
                        type = s.type,
                        amountMinor = s.amountMinor,
                        currencyCode = s.currencyCode,
                        accountId = accountId,
                        categoryId = s.categoryId,
                        transferToAccountId = s.transferToAccountId,
                        date = todayLocal(),
                        notes = s.notes.takeIf { it.isNotBlank() },
                        tagNames = s.selectedTags
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinctBy { it.lowercase() },
                    )
                )
            }.fold(
                onSuccess = { _state.update { it.copy(saved = true) } },
                onFailure = { e -> _state.update { it.copy(error = e.message ?: "Failed to duplicate") } },
            )
        }
    }
}
