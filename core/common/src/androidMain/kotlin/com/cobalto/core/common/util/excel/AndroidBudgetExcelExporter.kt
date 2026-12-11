package com.cobalto.core.common.util.excel

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class AndroidBudgetExcelExporter(
    private val context: Context,
) : BudgetExcelExporter {

    override suspend fun exportBudget(data: BudgetExportData): BudgetExportResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val xlsxBytes = BudgetXlsxBuilder.build(data)
                val fileName = BudgetXlsxBuilder.buildSuggestedFileName(data.projectName)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/Cobalto"
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(
                            MediaStore.Downloads.MIME_TYPE,
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        )
                        put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: error("No se pudo crear el archivo en Descargas")

                    try {
                        resolver.openOutputStream(uri)?.use { stream ->
                            stream.write(xlsxBytes)
                            stream.flush()
                        } ?: error("No se pudo abrir el archivo para escritura")

                        val completeValues = ContentValues().apply {
                            put(MediaStore.Downloads.IS_PENDING, 0)
                        }
                        resolver.update(uri, completeValues, null, null)
                        BudgetExportResult.Success("$relativePath/$fileName")
                    } catch (e: Exception) {
                        resolver.delete(uri, null, null)
                        throw e
                    }
                } else {
                    val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                        ?: context.filesDir
                    val exportDir = File(baseDir, "Cobalto").apply { mkdirs() }
                    val file = File(exportDir, fileName)
                    FileOutputStream(file).use { stream ->
                        stream.write(xlsxBytes)
                        stream.flush()
                    }
                    BudgetExportResult.Success(file.absolutePath)
                }
            }.getOrElse { error ->
                BudgetExportResult.Error(error.message ?: "Error al exportar a Excel")
            }
        }
}
