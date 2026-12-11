package com.cobalto.core.common.util.excel

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.writeToFile

class IosBudgetExcelExporter : BudgetExcelExporter {

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    override suspend fun exportBudget(data: BudgetExportData): BudgetExportResult =
        withContext(Dispatchers.Default) {
            runCatching {
                val xlsxBytes = BudgetXlsxBuilder.build(data)
                val fileName = BudgetXlsxBuilder.buildSuggestedFileName(data.projectName)
                val directories = NSSearchPathForDirectoriesInDomains(
                    NSDocumentDirectory,
                    NSUserDomainMask,
                    true,
                )
                val documentsDir = directories.firstOrNull() as? String
                    ?: error("No se encontró el directorio de documentos")
                val filePath = "$documentsDir/$fileName"

                val nsData = xlsxBytes.usePinned { pinned ->
                    NSData.create(
                        bytes = pinned.addressOf(0),
                        length = xlsxBytes.size.toULong(),
                    )
                }
                val written = nsData.writeToFile(filePath, atomically = true)
                if (written) {
                    BudgetExportResult.Success(filePath)
                } else {
                    BudgetExportResult.Error("No se pudo guardar el archivo en $filePath")
                }
            }.getOrElse { error ->
                BudgetExportResult.Error(error.message ?: "Error al exportar a Excel")
            }
        }
}
