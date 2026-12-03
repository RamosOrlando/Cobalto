package com.cobalto.features.apu.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cobalto.core.common.util.parseDateSortKey
import com.cobalto.core.domain.util.ResultState
import com.cobalto.features.apu.domain.model.ResourceFilterType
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
                resources = deduplicateResourcesByLatestDate(resourcesResult.data),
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

/**
 * Si existen varios recursos con el mismo nombre (dentro de la misma categoría APU)
 * y distintos fabricantes, conserva únicamente el que tiene la fecha de cotización más reciente.
 */
internal fun deduplicateResourcesByLatestDate(
    resources: List<ResourceWithPrices>,
): List<ResourceWithPrices> {
    return resources
        .groupBy { item ->
            ResourceFilterType.fromSectionId(item.resource.sectionId) to
                item.resource.name.trim().lowercase()
        }
        .values
        .flatMap { group ->
            val hasDifferentMakers = group
                .map { it.resource.makerId.trim().lowercase() }
                .distinct()
                .size > 1
            if (hasDifferentMakers) {
                listOf(group.maxWith(LatestResourceComparator))
            } else {
                group
            }
        }
}

private fun ResourceWithPrices.latestQuoteDateSortKey(): Long {
    val resourceDateKey = parseDateSortKey(resource.quoteDate)
    val historyDateKey = prices.maxOfOrNull { parseDateSortKey(it.priceHistory.quoteDate) } ?: Long.MIN_VALUE
    return maxOf(resourceDateKey, historyDateKey)
}

private fun ResourceWithPrices.effectivePrice(): Double? {
    return resource.price
        ?: prices.maxByOrNull { parseDateSortKey(it.priceHistory.quoteDate) }?.priceHistory?.price
}

private val LatestResourceComparator = Comparator<ResourceWithPrices> { a, b ->
    val dateComparison = a.latestQuoteDateSortKey().compareTo(b.latestQuoteDateSortKey())
    if (dateComparison != 0) {
        dateComparison
    } else {
        val aHasPrice = if ((a.effectivePrice() ?: 0.0) > 0.0) 1 else 0
        val bHasPrice = if ((b.effectivePrice() ?: 0.0) > 0.0) 1 else 0
        aHasPrice.compareTo(bHasPrice)
    }
}
