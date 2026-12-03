package com.cobalto.features.db.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cobalto.core.database.db_item_resource.DbItemResourceCounts
import com.cobalto.core.domain.util.ItemMetadataValidator
import com.cobalto.features.db.domain.model.DbItem
import com.cobalto.features.db.domain.model.DbSubItem
import com.cobalto.features.db.domain.repository.DbRepository
import com.cobalto.features.decimal_format.domain.model.DecimalFormat
import com.cobalto.features.decimal_format.domain.repository.DecimalFormatRepository
import com.cobalto.features.apu.domain.model.ApuResourceItem
import com.cobalto.features.apu.domain.model.ResourceSummaryItem
import com.cobalto.features.apu.domain.util.ApuCalculator
import com.cobalto.features.incidence_format.domain.model.IncidenceFormat
import com.cobalto.features.incidence_format.domain.repository.IncidenceFormatRepository
import com.cobalto.features.resource.domain.repository.ResourceRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DbUiState {
    data object Loading : DbUiState
    data class Success(val dbs: List<DbItem>) : DbUiState
    data class Error(val message: String) : DbUiState
}

sealed interface DbEvent {
    data class OnSearchQueryChanged(val query: String) : DbEvent
    data object Refresh : DbEvent
}

class DbViewModel(
    private val repository: DbRepository,
    private val decimalFormatRepository: DecimalFormatRepository,
    private val incidenceFormatRepository: IncidenceFormatRepository,
    private val resourceRepository: ResourceRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val pendingResourceSyncJobs = mutableMapOf<String, Job>()
    private val pendingTotalSyncJobs = mutableMapOf<String, Job>()

    val uiState: StateFlow<DbUiState> = repository.getDbs()
        .combine(_searchQuery) { dbs, query ->
            val filtered = if (query.isBlank()) {
                dbs
            } else {
                dbs.filter { it.name.contains(query, ignoreCase = true) }
            }
            DbUiState.Success(filtered)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DbUiState.Loading
        )

    val resourceCountsMap: StateFlow<Map<String, DbItemResourceCounts>> = repository.getResourceCountsMap()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val dbItemCountMap: StateFlow<Map<String, Int>> = repository.getItemCountsMap()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val decimalFormats: StateFlow<List<DecimalFormat>> = decimalFormatRepository.getDecimalFormatsFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val incidenceFormats: StateFlow<List<IncidenceFormat>> = incidenceFormatRepository.getIncidenceFormatsFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        refresh()
    }

    fun onEvent(event: DbEvent) {
        when (event) {
            is DbEvent.OnSearchQueryChanged -> _searchQuery.value = event.query
            DbEvent.Refresh -> refresh()
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            repository.syncDbs()
            decimalFormatRepository.refreshDecimalFormats()
            incidenceFormatRepository.refreshIncidenceFormats()
        }
    }

    fun getDbItems(dbId: String): Flow<List<DbSubItem>> {
        return repository.getDbItems(dbId)
    }

    fun syncItemsForDb(dbId: String) {
        viewModelScope.launch {
            repository.syncDbItems(dbId)
        }
    }

    fun getIncidenceFormatsFlow(): Flow<List<IncidenceFormat>> {
        return incidenceFormatRepository.getIncidenceFormatsFlow()
    }

    fun getApuResourcesForDbItem(itemId: String): Flow<List<ApuResourceItem>> {
        return repository.getApuResourcesForDbItem(itemId)
    }

    fun getResourcesForDb(dbId: String): Flow<List<ResourceSummaryItem>> {
        return repository.getResourcesForDb(dbId)
    }

    fun syncDbItemResources(itemId: String) {
        if (pendingResourceSyncJobs.keys.any { it.startsWith("${itemId}_") }) return
        viewModelScope.launch {
            repository.syncDbItemResources(itemId)
        }
    }

    fun addResourceToDbItem(itemId: String, resourceId: String, quantity: Double = 1.0) {
        viewModelScope.launch {
            repository.addResourceToDbItem(itemId, resourceId, quantity)
            recalculateDbItemTotal(itemId)
        }
    }

    fun updateResourceQuantity(itemId: String, resourceId: String, quantity: Double) {
        viewModelScope.launch {
            repository.updateResourceQuantityLocally(itemId, resourceId, quantity)
            recalculateDbItemTotal(itemId)
        }
        val syncKey = "${itemId}_${resourceId}"
        pendingResourceSyncJobs[syncKey]?.cancel()
        pendingResourceSyncJobs[syncKey] = viewModelScope.launch {
            delay(REMOTE_SYNC_DEBOUNCE_MS)
            repository.syncResourceQuantityToRemote(itemId, resourceId, quantity)
            pendingResourceSyncJobs.remove(syncKey)
        }
    }

    fun deleteResourceFromDbItem(itemId: String, resourceId: String) {
        val syncKey = "${itemId}_${resourceId}"
        pendingResourceSyncJobs.remove(syncKey)?.cancel()
        viewModelScope.launch {
            repository.deleteResourceFromDbItem(itemId, resourceId)
            recalculateDbItemTotal(itemId)
        }
    }

    fun getDbItemById(itemId: String): Flow<DbSubItem?> {
        return repository.getDbItemById(itemId)
    }

    fun addDbItem(dbId: String, name: String, code: String?, unit: String) {
        val valid = ItemMetadataValidator.validateAndTrim(name, code, unit).data ?: return

        viewModelScope.launch {
            repository.addDbItem(dbId, valid.name, valid.code, valid.unit)
        }
    }

    fun updateDbItemDetails(itemId: String, name: String, code: String?, unit: String) {
        val valid = ItemMetadataValidator.validateAndTrim(name, code, unit).data ?: return

        viewModelScope.launch {
            repository.updateDbItemDetails(itemId, valid.name, valid.code, valid.unit)
        }
    }

    fun updateDbItemTotal(itemId: String, total: Double) {
        val previousJob = pendingTotalSyncJobs[itemId]
        previousJob?.cancel()
        val currentJob = viewModelScope.launch {
            try {
                previousJob?.join()
                repository.updateDbItemTotalLocally(itemId, total)
                delay(REMOTE_SYNC_DEBOUNCE_MS)
                repository.syncDbItemTotalToRemote(itemId, total)
            } finally {
                if (pendingTotalSyncJobs[itemId] === coroutineContext[Job]) {
                    pendingTotalSyncJobs.remove(itemId)
                }
            }
        }
        pendingTotalSyncJobs[itemId] = currentJob
    }

    private suspend fun recalculateDbItemTotal(itemId: String) {
        runCatching {
            val resources = repository.getApuResourcesForDbItem(itemId).first()
            val incidences = incidenceFormatRepository.getIncidenceFormatsFlow().first()
            val calculation = ApuCalculator.calculate(
                resources = resources,
                incidenceFormats = incidences
            )
            updateDbItemTotal(itemId, calculation.grandTotal)
        }
    }

    fun refreshDecimalFormats() {
        viewModelScope.launch {
            decimalFormatRepository.refreshDecimalFormats()
        }
    }

    fun saveDecimalFormatsLocally(formats: List<DecimalFormat>) {
        viewModelScope.launch {
            decimalFormatRepository.saveDecimalFormatsLocally(formats)
        }
    }

    fun saveIncidenceFormatsLocally(formats: List<IncidenceFormat>, dbId: String? = null) {
        viewModelScope.launch {
            incidenceFormatRepository.saveIncidenceFormatsLocally(formats)

            if (!dbId.isNullOrBlank()) {
                recalculateAllDbItemTotals(formats, dbId)
            }
        }
    }

    fun refreshResources() {
        viewModelScope.launch {
            runCatching { resourceRepository.refreshResources() }
        }
    }

    private suspend fun recalculateAllDbItemTotals(
        incidences: List<IncidenceFormat>,
        dbId: String
    ) {
        runCatching {
            val items = repository.getDbItems(dbId).first()
            items.forEach { subItem ->
                val resources = repository.getApuResourcesForDbItem(subItem.itemId).first()
                val calculation = ApuCalculator.calculate(
                    resources = resources,
                    incidenceFormats = incidences
                )
                repository.updateDbItemTotal(subItem.itemId, calculation.grandTotal)
            }
        }
    }

    private companion object {
        const val REMOTE_SYNC_DEBOUNCE_MS = 600L
    }
}
