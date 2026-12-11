package com.cobalto.core.common.util.excel

import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime

object BudgetXlsxBuilder {

    fun build(data: BudgetExportData): ByteArray {
        val entries = listOf(
            "[Content_Types].xml" to buildContentTypesXml().encodeToByteArray(),
            "_rels/.rels" to buildRootRelsXml().encodeToByteArray(),
            "xl/workbook.xml" to buildWorkbookXml().encodeToByteArray(),
            "xl/_rels/workbook.xml.rels" to buildWorkbookRelsXml().encodeToByteArray(),
            "xl/styles.xml" to buildStylesXml().encodeToByteArray(),
            "xl/worksheets/sheet1.xml" to buildWorksheetXml(data).encodeToByteArray(),
        )
        return buildZipArchive(entries)
    }

    fun buildSuggestedFileName(projectName: String): String {
        val sanitizedProject = projectName
            .trim()
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(50)
            .ifBlank { "Presupuesto" }

        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val stamp = buildString {
            append(now.year)
            append(now.month.number.toString().padStart(2, '0'))
            append(now.day.toString().padStart(2, '0'))
            append('_')
            append(now.hour.toString().padStart(2, '0'))
            append(now.minute.toString().padStart(2, '0'))
        }
        return "Presupuesto_${sanitizedProject}_${stamp}.xlsx"
    }

    private fun buildContentTypesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
            <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
            <Default Extension="xml" ContentType="application/xml"/>
            <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
            <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
            <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
        </Types>
    """.trimIndent()

    private fun buildRootRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
            <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()

    private fun buildWorkbookXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
            <sheets>
                <sheet name="Presupuesto" sheetId="1" r:id="rId1"/>
            </sheets>
        </workbook>
    """.trimIndent()

    private fun buildWorkbookRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
            <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
            <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
        </Relationships>
    """.trimIndent()

    private fun buildStylesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
            <fonts count="6">
                <font><sz val="10"/><color rgb="FF1F2937"/><name val="Calibri"/></font>
                <font><b/><sz val="14"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
                <font><i/><sz val="10"/><color rgb="FF4B5563"/><name val="Calibri"/></font>
                <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
                <font><b/><sz val="10"/><color rgb="FF1F2937"/><name val="Calibri"/></font>
                <font><b/><sz val="11"/><color rgb="FFA04100"/><name val="Calibri"/></font>
            </fonts>
            <fills count="6">
                <fill><patternFill patternType="none"/></fill>
                <fill><patternFill patternType="gray125"/></fill>
                <fill><patternFill patternType="solid"><fgColor rgb="FFA04100"/><bgColor indexed="64"/></patternFill></fill>
                <fill><patternFill patternType="solid"><fgColor rgb="FF2D3748"/><bgColor indexed="64"/></patternFill></fill>
                <fill><patternFill patternType="solid"><fgColor rgb="FFF3E8E2"/><bgColor indexed="64"/></patternFill></fill>
                <fill><patternFill patternType="solid"><fgColor rgb="FFFBE9E0"/><bgColor indexed="64"/></patternFill></fill>
            </fills>
            <borders count="3">
                <border><left/><right/><top/><bottom/><diagonal/></border>
                <border>
                    <left style="thin"><color rgb="FFD1D5DB"/></left>
                    <right style="thin"><color rgb="FFD1D5DB"/></right>
                    <top style="thin"><color rgb="FFD1D5DB"/></top>
                    <bottom style="thin"><color rgb="FFD1D5DB"/></bottom>
                    <diagonal/>
                </border>
                <border>
                    <left style="thin"><color rgb="FFD1D5DB"/></left>
                    <right style="thin"><color rgb="FFD1D5DB"/></right>
                    <top style="medium"><color rgb="FFA04100"/></top>
                    <bottom style="medium"><color rgb="FFA04100"/></bottom>
                    <diagonal/>
                </border>
            </borders>
            <cellStyleXfs count="1">
                <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
            </cellStyleXfs>
            <cellXfs count="14">
                <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
                <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1">
                    <alignment horizontal="left" vertical="center"/>
                </xf>
                <xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1">
                    <alignment horizontal="left" vertical="center"/>
                </xf>
                <xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                    <alignment horizontal="left" vertical="center"/>
                </xf>
                <xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                    <alignment horizontal="center" vertical="center"/>
                </xf>
                <xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                    <alignment horizontal="right" vertical="center"/>
                </xf>
                <xf numFmtId="0" fontId="4" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                    <alignment horizontal="left" vertical="center"/>
                </xf>
                <xf numFmtId="4" fontId="4" fillId="4" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                    <alignment horizontal="right" vertical="center"/>
                </xf>
                <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1">
                    <alignment horizontal="center" vertical="center"/>
                </xf>
                <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1">
                    <alignment horizontal="left" vertical="center" wrapText="1"/>
                </xf>
                <xf numFmtId="4" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1" applyAlignment="1">
                    <alignment horizontal="right" vertical="center"/>
                </xf>
                <xf numFmtId="4" fontId="4" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1" applyAlignment="1">
                    <alignment horizontal="right" vertical="center"/>
                </xf>
                <xf numFmtId="0" fontId="4" fillId="5" borderId="2" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                    <alignment horizontal="right" vertical="center"/>
                </xf>
                <xf numFmtId="4" fontId="5" fillId="5" borderId="2" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                    <alignment horizontal="right" vertical="center"/>
                </xf>
            </cellXfs>
        </styleSheet>
    """.trimIndent()

    private fun buildWorksheetXml(data: BudgetExportData): String {
        val rows = StringBuilder()
        val merges = mutableListOf<String>()
        var rowIndex = 1

        // Row 1: Project Title Banner
        rows.append("<row r=\"$rowIndex\" ht=\"28\" customHeight=\"1\">")
        rows.append(inlineStringCell("A$rowIndex", "PRESUPUESTO: ${data.projectName}", STYLE_TITLE))
        for (col in listOf("B", "C", "D", "E", "F")) {
            rows.append(emptyStyledCell("$col$rowIndex", STYLE_TITLE))
        }
        rows.append("</row>")
        merges.add("A$rowIndex:F$rowIndex")
        rowIndex++

        // Row 2: Export Date (and optional description)
        val subtitle = buildString {
            append("Fecha de exportación: ${data.exportDate}")
            if (!data.description.isNullOrBlank()) {
                append("  |  ${data.description.trim()}")
            }
        }
        rows.append("<row r=\"$rowIndex\" ht=\"18\" customHeight=\"1\">")
        rows.append(inlineStringCell("A$rowIndex", subtitle, STYLE_SUBTITLE))
        rows.append("</row>")
        merges.add("A$rowIndex:F$rowIndex")
        rowIndex++

        // Row 3: Blank separator
        rowIndex++

        // Row 4: Table Headers (sin columna de imagen circular)
        rows.append("<row r=\"$rowIndex\" ht=\"24\" customHeight=\"1\">")
        rows.append(inlineStringCell("A$rowIndex", "N°", STYLE_HEADER_CENTER))
        rows.append(inlineStringCell("B$rowIndex", "Descripción", STYLE_HEADER_LEFT))
        rows.append(inlineStringCell("C$rowIndex", "Und", STYLE_HEADER_CENTER))
        rows.append(inlineStringCell("D$rowIndex", "Metrado", STYLE_HEADER_RIGHT))
        rows.append(inlineStringCell("E$rowIndex", "P.Unit (Bs.)", STYLE_HEADER_RIGHT))
        rows.append(inlineStringCell("F$rowIndex", "Parcial (Bs.)", STYLE_HEADER_RIGHT))
        rows.append("</row>")
        rowIndex++

        val moduleSubtotalRefs = mutableListOf<String>()
        var itemSequence = 1

        data.modules.forEach { module ->
            val moduleRowIndex = rowIndex
            val firstItemRow = moduleRowIndex + 1
            val lastItemRow = moduleRowIndex + module.items.size
            moduleSubtotalRefs.add("F$moduleRowIndex")

            // Module Header Row
            rows.append("<row r=\"$moduleRowIndex\" ht=\"22\" customHeight=\"1\">")
            rows.append(inlineStringCell("A$moduleRowIndex", module.code, STYLE_MODULE_TEXT))
            rows.append(inlineStringCell("B$moduleRowIndex", module.title, STYLE_MODULE_TEXT))
            rows.append(emptyStyledCell("C$moduleRowIndex", STYLE_MODULE_TEXT))
            rows.append(emptyStyledCell("D$moduleRowIndex", STYLE_MODULE_TEXT))
            rows.append(emptyStyledCell("E$moduleRowIndex", STYLE_MODULE_TEXT))
            if (module.items.isNotEmpty()) {
                rows.append(
                    formulaNumericCell(
                        ref = "F$moduleRowIndex",
                        formula = "SUM(F$firstItemRow:F$lastItemRow)",
                        cachedValue = module.totalAmount,
                        styleIndex = STYLE_MODULE_SUBTOTAL,
                    ),
                )
            } else {
                rows.append(numericCell("F$moduleRowIndex", 0.0, STYLE_MODULE_SUBTOTAL))
            }
            rows.append("</row>")
            merges.add("B$moduleRowIndex:E$moduleRowIndex")
            rowIndex++

            // Module Item Rows
            module.items.forEach { item ->
                rows.append("<row r=\"$rowIndex\" ht=\"20\" customHeight=\"1\">")
                rows.append(numericCell("A$rowIndex", itemSequence.toDouble(), STYLE_ITEM_CENTER))
                rows.append(inlineStringCell("B$rowIndex", item.description, STYLE_ITEM_DESC))
                rows.append(inlineStringCell("C$rowIndex", item.unit, STYLE_ITEM_CENTER))
                rows.append(numericCell("D$rowIndex", item.quantity, STYLE_ITEM_NUM))
                rows.append(numericCell("E$rowIndex", item.unitPrice, STYLE_ITEM_NUM))
                rows.append(
                    formulaNumericCell(
                        ref = "F$rowIndex",
                        formula = "D$rowIndex*E$rowIndex",
                        cachedValue = item.totalAmount,
                        styleIndex = STYLE_ITEM_PARTIAL,
                    ),
                )
                rows.append("</row>")
                itemSequence++
                rowIndex++
            }
        }

        // Grand Total Row
        val totalRowIndex = rowIndex
        rows.append("<row r=\"$totalRowIndex\" ht=\"24\" customHeight=\"1\">")
        rows.append(inlineStringCell("A$totalRowIndex", "TOTAL PRESUPUESTO (Bs.)", STYLE_TOTAL_LABEL))
        for (col in listOf("B", "C", "D", "E")) {
            rows.append(emptyStyledCell("$col$totalRowIndex", STYLE_TOTAL_LABEL))
        }
        if (moduleSubtotalRefs.isNotEmpty()) {
            rows.append(
                formulaNumericCell(
                    ref = "F$totalRowIndex",
                    formula = "SUM(${moduleSubtotalRefs.joinToString(",")})",
                    cachedValue = data.grandTotal,
                    styleIndex = STYLE_TOTAL_AMOUNT,
                ),
            )
        } else {
            rows.append(numericCell("F$totalRowIndex", data.grandTotal, STYLE_TOTAL_AMOUNT))
        }
        rows.append("</row>")
        merges.add("A$totalRowIndex:E$totalRowIndex")

        val mergeXml = if (merges.isNotEmpty()) {
            buildString {
                append("<mergeCells count=\"${merges.size}\">")
                merges.forEach { ref -> append("<mergeCell ref=\"$ref\"/>") }
                append("</mergeCells>")
            }
        } else {
            ""
        }

        return buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
            append("<dimension ref=\"A1:F$totalRowIndex\"/>")
            append("<sheetViews><sheetView tabSelected=\"1\" workbookViewId=\"0\"/></sheetViews>")
            append("<sheetFormatPr defaultRowHeight=\"18\"/>")
            append("<cols>")
            append("<col min=\"1\" max=\"1\" width=\"10\" customWidth=\"1\"/>")
            append("<col min=\"2\" max=\"2\" width=\"50\" customWidth=\"1\"/>")
            append("<col min=\"3\" max=\"3\" width=\"10\" customWidth=\"1\"/>")
            append("<col min=\"4\" max=\"4\" width=\"14\" customWidth=\"1\"/>")
            append("<col min=\"5\" max=\"5\" width=\"16\" customWidth=\"1\"/>")
            append("<col min=\"6\" max=\"6\" width=\"18\" customWidth=\"1\"/>")
            append("</cols>")
            append("<sheetData>")
            append(rows)
            append("</sheetData>")
            append(mergeXml)
            append("<pageSetup orientation=\"portrait\" paperSize=\"1\"/>")
            append("</worksheet>")
        }
    }

    private fun inlineStringCell(ref: String, text: String, styleIndex: Int): String {
        val escaped = escapeXml(text)
        return "<c r=\"$ref\" s=\"$styleIndex\" t=\"inlineStr\"><is><t xml:space=\"preserve\">$escaped</t></is></c>"
    }

    private fun emptyStyledCell(ref: String, styleIndex: Int): String =
        "<c r=\"$ref\" s=\"$styleIndex\"/>"

    private fun numericCell(ref: String, value: Double, styleIndex: Int): String {
        val safe = if (value.isFinite()) value else 0.0
        return "<c r=\"$ref\" s=\"$styleIndex\"><v>$safe</v></c>"
    }

    private fun formulaNumericCell(
        ref: String,
        formula: String,
        cachedValue: Double,
        styleIndex: Int,
    ): String {
        val safe = if (cachedValue.isFinite()) cachedValue else 0.0
        return "<c r=\"$ref\" s=\"$styleIndex\"><f>$formula</f><v>$safe</v></c>"
    }

    private fun escapeXml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> {
                    val code = ch.code
                    val isValidXmlChar =
                        code == 0x09 || code == 0x0A || code == 0x0D ||
                            (code in 0x20..0xD7FF) || (code in 0xE000..0xFFFD)
                    if (isValidXmlChar) append(ch)
                }
            }
        }
    }

    private const val STYLE_TITLE = 1
    private const val STYLE_SUBTITLE = 2
    private const val STYLE_HEADER_LEFT = 3
    private const val STYLE_HEADER_CENTER = 4
    private const val STYLE_HEADER_RIGHT = 5
    private const val STYLE_MODULE_TEXT = 6
    private const val STYLE_MODULE_SUBTOTAL = 7
    private const val STYLE_ITEM_CENTER = 8
    private const val STYLE_ITEM_DESC = 9
    private const val STYLE_ITEM_NUM = 10
    private const val STYLE_ITEM_PARTIAL = 11
    private const val STYLE_TOTAL_LABEL = 12
    private const val STYLE_TOTAL_AMOUNT = 13
}
