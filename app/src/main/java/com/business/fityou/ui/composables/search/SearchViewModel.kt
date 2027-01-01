package com.business.fityou.ui.composables.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.business.fityou.domain.product.Product
import com.business.fityou.domain.product.ProductRepository
import com.business.fityou.domain.product.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(private val productRepository: ProductRepository) : ViewModel() {

    var searchUiState = MutableStateFlow(SearchUiState())

    private var searchJob : Job? = null

    fun searchRequested(query: String) {
        searchJob?.cancel()
        val normalizedQuery = query.trim()
        searchUiState.value = SearchUiState(query = query, isLoading = normalizedQuery.isNotEmpty())
        if (normalizedQuery.isEmpty()) return

        searchJob = viewModelScope.launch {
            delay(500)
            productRepository.searchByQuery(normalizedQuery)
                .catch { searchUiState.value = searchUiState.value.copy(isLoading = false, hasError = true) }
                .collectLatest { result ->
                    searchUiState.value = when (result) {
                        is Resource.Success -> searchUiState.value.copy(
                            isLoading = false, hasSearched = true, hasError = false,
                            productList = result.data
                        )
                        is Resource.Error -> searchUiState.value.copy(isLoading = false, hasError = true)
                        is Resource.Loading -> searchUiState.value.copy(isLoading = true)
                    }
                }
        }
    }

    fun retrySearch() = searchRequested(searchUiState.value.query)

}

data class SearchUiState(
    val query: String = "",
    val isLoading: Boolean = false,
    val hasSearched: Boolean = false,
    val hasError: Boolean = false,
    val productList: List<Product> = emptyList()
)