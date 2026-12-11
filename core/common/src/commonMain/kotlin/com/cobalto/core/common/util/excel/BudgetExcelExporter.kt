package com.cobalto.core.common.util.excel

data class BudgetExportData(
    val projectName: String,
    val description: String? = null,
    val exportDate: String,
    val modules: List<BudgetExportModule>,
    val grandTotal: Double,
)

data class BudgetExportModule(
    val code: String,
    val title: String,
    val items: List<BudgetExportItem>,
    val totalAmount: Double,
)

data class BudgetExportItem(
    val code: String? = null,
    val description: String,
    val unit: String,
    val quantity: Double,
    val unitPrice: Double,
    val totalAmount: Double,
)

sealed interface BudgetExportResult {
    data class Success(val filePath: String) : BudgetExportResult
    data object Cancelled : BudgetExportResult
    data class Error(val message: String) : BudgetExportResult
}

interface BudgetExcelExporter {
    suspend fun exportBudget(data: BudgetExportData): BudgetExportResult
}
