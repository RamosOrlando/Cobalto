package com.cobalto

import com.cobalto.core.common.util.excel.BudgetExportData
import com.cobalto.core.common.util.excel.BudgetExportItem
import com.cobalto.core.common.util.excel.BudgetExportModule
import com.cobalto.core.common.util.excel.BudgetXlsxBuilder
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BudgetXlsxBuilderTest {

    @Test
    fun buildsValidXlsxArchiveWithAllRequiredPartsAndFormulas() {
        val data = BudgetExportData(
            projectName = "Edificio A & B <Torre 1>",
            description = "Presupuesto general",
            exportDate = "08/12/2026",
            modules = listOf(
                BudgetExportModule(
                    code = "M01",
                    title = "OBRA GRUESA",
                    totalAmount = 1500.0,
                    items = listOf(
                        BudgetExportItem(
                            code = "IT-01",
                            description = "Excavación manual en terreno semiduro",
                            unit = "m3",
                            quantity = 10.0,
                            unitPrice = 50.0,
                            totalAmount = 500.0,
                        ),
                        BudgetExportItem(
                            code = "IT-02",
                            description = "Hormigón armado H-21",
                            unit = "m3",
                            quantity = 5.0,
                            unitPrice = 200.0,
                            totalAmount = 1000.0,
                        ),
                    ),
                ),
            ),
            grandTotal = 1500.0,
        )

        val bytes = BudgetXlsxBuilder.build(data)
        assertTrue(bytes.isNotEmpty())

        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes()
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val expectedParts = setOf(
            "[Content_Types].xml",
            "_rels/.rels",
            "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels",
            "xl/styles.xml",
            "xl/worksheets/sheet1.xml",
        )
        assertEquals(expectedParts, entries.keys)

        // Verify every XML entry parses strictly as well-formed XML
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val builder = factory.newDocumentBuilder()
        entries.forEach { (name, xmlBytes) ->
            val doc = builder.parse(ByteArrayInputStream(xmlBytes))
            assertTrue(doc.documentElement != null, "Invalid XML in $name")
        }

        val sheetXml = entries.getValue("xl/worksheets/sheet1.xml").decodeToString()
        assertTrue(sheetXml.contains("Edificio A &amp; B &lt;Torre 1&gt;"))
        assertTrue(sheetXml.contains("OBRA GRUESA"))
        assertTrue(sheetXml.contains("Excavación manual en terreno semiduro"))
        assertTrue(sheetXml.contains("<f>D6*E6</f>"))
        assertTrue(sheetXml.contains("<f>SUM(F6:F7)</f>"))
        assertTrue(sheetXml.contains("<f>SUM(F5)</f>"))
        assertTrue(!sheetXml.contains("imagePath"))
    }
}
