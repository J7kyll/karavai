package com.fooddelivery.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun SearchScreen(onFoodClick: (Long) -> Unit, viewModel: SearchViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val history by viewModel.searchHistory.collectAsState()
    val keyboard = LocalSoftwareKeyboardController.current

    LazyColumn(
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            PageHeading("Поиск по меню")
            OutlinedTextField(
                value = viewModel.searchQuery,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier.fillMaxWidth().padding(top = 13.dp, bottom = 6.dp),
                placeholder = { Text("Например, драники") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (viewModel.searchQuery.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearQuery) { Icon(Icons.Default.Clear, "Очистить поиск") }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                shape = RoundedCornerShape(15.dp), singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
        when (val state = uiState) {
            SearchUiState.Idle -> {
                if (history.isEmpty()) {
                    item { MenuMessage("Найдите любимое блюдо", subtitle = "По названию или ингредиенту", icon = Icons.Default.Search) }
                } else {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Недавние запросы", style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(top = 9.dp))
                            TextButton(onClick = viewModel::clearHistory) { Text("Очистить") }
                        }
                    }
                    items(history, key = { it }) { query ->
                        Surface(onClick = { viewModel.selectHistoryItem(query) }, shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.fillMaxWidth().padding(15.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Icons.Default.History, null, tint = MaterialTheme.colorScheme.secondary)
                                Text(query, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            }
            SearchUiState.Loading -> item { MenuLoading("Ищем блюда") }
            is SearchUiState.Success -> items(state.foods, key = { it.id }) { dish ->
                DishMenuRow(dish) { keyboard?.hide(); onFoodClick(dish.id) }
            }
            SearchUiState.Empty -> item {
                MenuMessage("Блюда не найдены", subtitle = "Попробуйте другое название", icon = Icons.Default.SearchOff)
            }
            is SearchUiState.Error -> item {
                MenuMessage("Поиск недоступен", actionLabel = "Повторить", onAction = viewModel::retrySearch)
            }
        }
    }
}
