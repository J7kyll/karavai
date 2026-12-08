package com.fooddelivery.ui.screens

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fooddelivery.data.model.FoodDto
import com.fooddelivery.data.repository.FoodRepository
import com.fooddelivery.data.repository.SearchHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import javax.inject.Inject

// ─── UI States ────────────────────────────────────────────────────────────

sealed class SearchUiState {
    object Idle : SearchUiState()
    object Loading : SearchUiState()
    data class Success(val foods: List<FoodDto>) : SearchUiState()
    object Empty : SearchUiState()
    data class Error(val message: String?) : SearchUiState()
}

// ─── ViewModel ────────────────────────────────────────────────────────────

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val foodRepository: FoodRepository,
    private val searchHistoryRepository: SearchHistoryRepository
) : ViewModel() {

    // searchQuery сохраняется при повороте устройства через ViewModel
    var searchQuery by mutableStateOf("")
        private set

    private val _uiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    // История поиска из Room, реактивно обновляется
    val searchHistory: StateFlow<List<String>> = searchHistoryRepository
        .getHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private var searchJob: Job? = null
    private var lastQuery: String = ""

    /** Вызывается при каждом изменении текста в поисковой строке */
    fun onQueryChange(query: String) {
        searchQuery = query
        if (query.isBlank()) {
            searchJob?.cancel()
            _uiState.value = SearchUiState.Idle
            return
        }
        // Debounce: не посылать запрос при каждом символе
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(500)
            performSearch(query)
        }
    }

    /** Очистить поисковую строку */
    fun clearQuery() {
        searchQuery = ""
        searchJob?.cancel()
        _uiState.value = SearchUiState.Idle
    }

    /** Повторить последний запрос (кнопка «Обновить» на плейсхолдере ошибки) */
    fun retrySearch() {
        if (lastQuery.isNotBlank()) {
            viewModelScope.launch { performSearch(lastQuery) }
        }
    }

    /** Очистить историю поиска */
    fun clearHistory() {
        viewModelScope.launch { searchHistoryRepository.clearAll() }
    }

    /** Выбрать запрос из истории */
    fun selectHistoryItem(query: String) {
        onQueryChange(query)
    }

    private suspend fun performSearch(query: String) {
        lastQuery = query
        _uiState.value = SearchUiState.Loading
        foodRepository.searchFoods(query)
            .onSuccess { foods ->
                _uiState.value = if (foods.isEmpty()) SearchUiState.Empty
                                 else SearchUiState.Success(foods)
                // Добавить в историю только при успешном (непустом) результате
                if (foods.isNotEmpty()) {
                    searchHistoryRepository.addQuery(query)
                }
            }
            .onFailure { e ->
                _uiState.value = SearchUiState.Error(e.message)
            }
    }
}
