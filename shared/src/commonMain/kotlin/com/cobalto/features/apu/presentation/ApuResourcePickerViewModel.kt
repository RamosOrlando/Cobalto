package com.cobalto.features.apu.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cobalto.core.domain.util.ResultState
import com.cobalto.features.maker.domain.repository.MakerRepository
import com.cobalto.features.resource.domain.model.ResourceWithPrices
import com.cobalto.features.resource.domain.repository.ResourceRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ApuResourcePickerUiState(
    val resources: List<ResourceWithPrices> = emptyList(),
    val makersMap: Map<String, String> = emptyMap(),
    val isLoading: Boolean = true
)

class ApuResourcePickerViewModel(
    private val resourceRepository: ResourceRepository,
    private val makerRepository: MakerRepository
) : ViewModel() {

    val uiState: StateFlow<ApuResourcePickerUiState> = combine(
        resourceRepository.getResourcesFlow(),
        makerRepository.getMakersFlow()
    ) { resourcesResult, makersResult ->
        val makersMap = if (makersResult is ResultState.Success) {
            makersResult.data.associate { it.makerId to it.name }
        } else {
            emptyMap()
        }

        when (resourcesResult) {
            is ResultState.Success -> ApuResourcePickerUiState(
                resources = resourcesResult.data,
                makersMap = makersMap,
                isLoading = false
            )
            is ResultState.Error -> ApuResourcePickerUiState(
                resources = emptyList(),
                makersMap = makersMap,
                isLoading = false
            )
            is ResultState.Loading -> ApuResourcePickerUiState(
                makersMap = makersMap,
                isLoading = true
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ApuResourcePickerUiState()
    )

    fun refreshCatalog() {
        viewModelScope.launch {
            launch { runCatching { resourceRepository.refreshResources() } }
            launch { runCatching { makerRepository.refreshMakers() } }
        }
    }
}
