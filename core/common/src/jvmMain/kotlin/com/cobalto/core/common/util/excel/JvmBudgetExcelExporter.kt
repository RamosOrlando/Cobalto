package com.cobalto.core.common.util.excel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.EventQueue
import java.awt.FileDialog
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.io.File
import javax.swing.SwingUtilities

class JvmBudgetExcelExporter : BudgetExcelExporter {

    override suspend fun exportBudget(data: BudgetExportData): BudgetExportResult {
        return runCatching {
            val xlsxBytes = withContext(Dispatchers.Default) {
                BudgetXlsxBuilder.build(data)
            }
            val suggestedName = BudgetXlsxBuilder.buildSuggestedFileName(data.projectName)
            val targetFile = chooseDestinationFile(suggestedName)
                ?: return BudgetExportResult.Cancelled

            withContext(Dispatchers.IO) {
                targetFile.parentFile?.mkdirs()
                targetFile.writeBytes(xlsxBytes)
            }
            BudgetExportResult.Success(targetFile.absolutePath)
        }.getOrElse { error ->
            BudgetExportResult.Error(error.message ?: "Error al exportar a Excel")
        }
    }

    private suspend fun chooseDestinationFile(suggestedFileName: String): File? {
        val defaultDir = resolveDefaultDirectory()
        if (GraphicsEnvironment.isHeadless()) {
            return File(defaultDir, suggestedFileName)
        }

        var chosenFile: File? = null
        val openDialog = {
            val activeFrame = Frame.getFrames().firstOrNull { it.isShowing }
            val dialog = FileDialog(activeFrame, "Exportar presupuesto a Excel", FileDialog.SAVE).apply {
                directory = defaultDir.absolutePath
                file = suggestedFileName
                setFilenameFilter { _, name -> name.endsWith(".xlsx", ignoreCase = true) }
                isVisible = true
            }
            val selectedDir = dialog.directory
            val selectedFile = dialog.file
            dialog.dispose()
            if (!selectedDir.isNullOrBlank() && !selectedFile.isNullOrBlank()) {
                val finalName = if (selectedFile.endsWith(".xlsx", ignoreCase = true)) {
                    selectedFile
                } else {
                    "$selectedFile.xlsx"
                }
                chosenFile = File(selectedDir, finalName)
            }
        }

        if (EventQueue.isDispatchThread()) {
            openDialog()
        } else {
            withContext(Dispatchers.IO) {
                SwingUtilities.invokeAndWait(openDialog)
            }
        }

        return chosenFile
    }

    private fun resolveDefaultDirectory(): File {
        val userHome = File(System.getProperty("user.home") ?: ".")
        val documentsDir = File(userHome, "Documents")
        val downloadsDir = File(userHome, "Downloads")
        return when {
            documentsDir.exists() && documentsDir.isDirectory -> documentsDir
            downloadsDir.exists() && downloadsDir.isDirectory -> downloadsDir
            else -> File(userHome, "CobaltoProjects").apply { mkdirs() }
        }
    }
}
