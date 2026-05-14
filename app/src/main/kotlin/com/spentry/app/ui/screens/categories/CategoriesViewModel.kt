package com.spentry.app.ui.screens.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.entity.CategoryEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class CategoriesUiState(val categories: List<CategoryEntity> = emptyList())

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    categoryDao: CategoryDao,
) : ViewModel() {
    val state: StateFlow<CategoriesUiState> = categoryDao.observeAll()
        .map { CategoriesUiState(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoriesUiState())
}
