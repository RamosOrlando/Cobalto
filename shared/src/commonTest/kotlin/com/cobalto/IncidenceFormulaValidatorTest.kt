package com.cobalto

import com.cobalto.features.incidence_format.domain.model.IncidenceFormat
import com.cobalto.features.incidence_format.domain.util.ApuIncidenceCalculator
import com.cobalto.features.incidence_format.domain.util.IncidenceFormulaValidator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class IncidenceFormulaValidatorTest {

    private val defaultFormats = listOf(
        IncidenceFormat("A", "SUBT-MAT", "SUBTOTAL MATERIALES", 100.0, "1", "PU-PARCIAL", true),
        IncidenceFormat("B", "SUBT-MO", "SUBTOTAL MANO DE OBRA", 100.0, "1", "PU-PARCIAL", true),
        IncidenceFormat("C", "SUBT-HE", "SUBTOTAL HERRAMIENTAS Y EQUIPO", 100.0, "1", "PU-PARCIAL", true),
        IncidenceFormat("D", "T-MAT", "TOTAL MATERIALES", 100.0, "A", "PU-PARCIAL", true),
        IncidenceFormat("E", "CS", "CARGAS SOCIALES", 55.0, "B", "PU-PARCIAL", true),
        IncidenceFormat("F", "IVA", "IMPUESTOS IVA MANO DE OBRA", 14.94, "B+E", "PU-PARCIAL", true),
        IncidenceFormat("G", "T-MO", "TOTAL MANO DE OBRA", 100.0, "B+E+F", "PU-PARCIAL", true),
        IncidenceFormat("H", "HM", "HERRAMIENTAS MENORES", 5.0, "C", "PU-PARCIAL", true),
        IncidenceFormat("I", "T-HE", "TOTAL HERRAMIENTAS Y EQUIPOS", 100.0, "C+H", "PU-PARCIAL", true),
        IncidenceFormat("J", "GGA", "GASTOS GENERALES Y ADMINISTRATIVOS", 10.0, "D+G+I", "PU-PARCIAL", true),
        IncidenceFormat("K", "UTIL", "UTILIDAD", 10.0, "D+G+I+J", "PU-PARCIAL", true),
        IncidenceFormat("L", "IT", "IMPUESTO A LAS TRANSACCIONES", 3.09, "D+G+I+J+K", "PU-PARCIAL", true),
        IncidenceFormat("M", "T-PU", "TOTAL PRECIO UNITARIO", 100.0, "D+G+I+J+K+L", "PU-PARCIAL", true),
    )

    @Test
    fun allowedLettersOnlyIncludePreviousIdsUpToL() {
        val allowedForH = IncidenceFormulaValidator.allowedLettersFor("H", defaultFormats)
        assertEquals(setOf('A', 'B', 'C', 'D', 'E', 'F', 'G'), allowedForH)

        val allowedForM = IncidenceFormulaValidator.allowedLettersFor("M", defaultFormats)
        assertEquals(('A'..'L').toSet(), allowedForM)
        assertEquals("A-L", IncidenceFormulaValidator.formatAllowedRange(allowedForM))
    }

    @Test
    fun filterRejectsLaterLettersMNumbersAndInvalidSymbols() {
        val allowedForH = IncidenceFormulaValidator.allowedLettersFor("H", defaultFormats)

        val validLowercase = IncidenceFormulaValidator.filterFormulaInput("c+g", allowedForH)
        assertEquals("C+G", validLowercase.acceptedText)
        assertNull(validLowercase.rejectedMessage)

        val selfOrLaterLetter = IncidenceFormulaValidator.filterFormulaInput("C+H", allowedForH)
        assertNull(selfOrLaterLetter.acceptedText)
        assertNotNull(selfOrLaterLetter.rejectedMessage)

        val letterM = IncidenceFormulaValidator.filterFormulaInput("C+M", allowedForH)
        assertNull(letterM.acceptedText)
        assertNotNull(letterM.rejectedMessage)

        val number = IncidenceFormulaValidator.filterFormulaInput("C+5", allowedForH)
        assertNull(number.acceptedText)
        assertNotNull(number.rejectedMessage)

        val minusOperator = IncidenceFormulaValidator.filterFormulaInput("C-A", allowedForH)
        assertNull(minusOperator.acceptedText)
        assertNotNull(minusOperator.rejectedMessage)
    }

    @Test
    fun syntaxValidationCatchesIncompleteOrMalformedFormulas() {
        val allowedForH = IncidenceFormulaValidator.allowedLettersFor("H", defaultFormats)

        assertNull(IncidenceFormulaValidator.validateFormulaSyntax("C+G", allowedForH))
        assertNotNull(IncidenceFormulaValidator.validateFormulaSyntax("", allowedForH))
        assertNotNull(IncidenceFormulaValidator.validateFormulaSyntax("+C", allowedForH))
        assertNotNull(IncidenceFormulaValidator.validateFormulaSyntax("C+", allowedForH))
        assertNotNull(IncidenceFormulaValidator.validateFormulaSyntax("C++G", allowedForH))
        assertNotNull(IncidenceFormulaValidator.validateFormulaSyntax("CG", allowedForH))
    }

    @Test
    fun percentFilterAndValidationAllowZeroAndRejectInvalidInputs() {
        val zeroResult = IncidenceFormulaValidator.filterPercentInput("0")
        assertEquals("0", zeroResult.acceptedText)
        assertNull(zeroResult.rejectedMessage)
        assertNull(IncidenceFormulaValidator.validatePercentValue("0"))
        assertNull(IncidenceFormulaValidator.validatePercentValue("0.0"))

        val commaDecimal = IncidenceFormulaValidator.filterPercentInput("14,94")
        assertEquals("14.94", commaDecimal.acceptedText)
        assertNull(commaDecimal.rejectedMessage)

        val negative = IncidenceFormulaValidator.filterPercentInput("-5")
        assertNull(negative.acceptedText)
        assertNotNull(negative.rejectedMessage)

        val letters = IncidenceFormulaValidator.filterPercentInput("10a")
        assertNull(letters.acceptedText)
        assertNotNull(letters.rejectedMessage)

        val multipleDots = IncidenceFormulaValidator.filterPercentInput("1.2.3")
        assertNull(multipleDots.acceptedText)
        assertNotNull(multipleDots.rejectedMessage)

        assertNotNull(IncidenceFormulaValidator.validatePercentValue(""))
        assertNotNull(IncidenceFormulaValidator.validatePercentValue("."))
    }

    @Test
    fun zeroPercentInCalculatorProducesZeroContribution() {
        val formatsWithZeroTax = defaultFormats.map { format ->
            if (format.incidenceId == "L") format.copy(percent = 0.0) else format
        }
        val evaluated = ApuIncidenceCalculator.calculateIncidences(
            subtotalMaterials = 100.0,
            subtotalLabor = 0.0,
            subtotalEquipment = 0.0,
            incidences = formatsWithZeroTax,
        ).associateBy { it.incidence.incidenceId }

        assertEquals(0.0, evaluated.getValue("L").calculatedValue, 0.0001)
        // D=100, J=10% (10), K=10% of 110 (11), L=0% (0), M=100+10+11+0=121
        assertEquals(121.0, evaluated.getValue("M").calculatedValue, 0.0001)
    }
}
