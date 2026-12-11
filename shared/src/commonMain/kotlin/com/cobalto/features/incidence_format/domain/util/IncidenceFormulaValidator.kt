package com.cobalto.features.incidence_format.domain.util

import com.cobalto.features.incidence_format.domain.model.IncidenceFormat

data class FormulaInputFilterResult(
    val acceptedText: String?,
    val rejectedMessage: String?,
)

data class PercentInputFilterResult(
    val acceptedText: String?,
    val rejectedMessage: String?,
)

object IncidenceFormulaValidator {

    private val PercentInputRegex = Regex("^\\d*\\.?\\d*$")
    private const val MAX_PERCENT_INPUT_LENGTH = 10

    fun allowedLettersFor(
        targetIncidenceId: String,
        allFormats: List<IncidenceFormat>,
    ): Set<Char> {
        val targetChar = targetIncidenceId.trim().uppercase().singleOrNull() ?: return emptySet()
        return allFormats
            .asSequence()
            .mapNotNull { it.incidenceId.trim().uppercase().singleOrNull() }
            .filter { ch -> (ch in 'A'..'L') && (ch < targetChar) }
            .sorted()
            .toCollection(LinkedHashSet())
    }

    fun formatAllowedRange(allowedLetters: Set<Char>): String {
        if (allowedLetters.isEmpty()) return ""
        val sorted = allowedLetters.sorted()
        if (sorted.size == 1) return sorted.first().toString()
        val isContiguous = sorted.zipWithNext().all { (a, b) -> b.code == a.code + 1 }
        return if (isContiguous) {
            "${sorted.first()}-${sorted.last()}"
        } else {
            sorted.joinToString(", ")
        }
    }

    fun filterFormulaInput(
        rawInput: String,
        allowedLetters: Set<Char>,
    ): FormulaInputFilterResult {
        val normalized = rawInput.uppercase().filterNot { it.isWhitespace() }
        val invalidChar = normalized.firstOrNull { ch -> ch != '+' && ch !in allowedLetters }
            ?: return FormulaInputFilterResult(
                acceptedText = normalized,
                rejectedMessage = null,
            )

        val rangeLabel = formatAllowedRange(allowedLetters)
        val message = when {
            rangeLabel.isEmpty() -> "No hay letras anteriores permitidas."
            invalidChar in 'A'..'Z' -> "Caracter no válido: solo letras anteriores ($rangeLabel) y '+'."
            else -> "Caracter no válido: no se permiten números ni símbolos, solo $rangeLabel y '+'."
        }
        return FormulaInputFilterResult(
            acceptedText = null,
            rejectedMessage = message,
        )
    }

    fun validateFormulaSyntax(
        formula: String,
        allowedLetters: Set<Char>,
    ): String? {
        val normalized = formula.uppercase().filterNot { it.isWhitespace() }
        if (normalized.isEmpty()) {
            val example = allowedLetters.firstOrNull()?.toString() ?: "A"
            return "Ingresa una fórmula válida (ej: $example)."
        }
        if (normalized.startsWith("+")) {
            return "La fórmula no puede iniciar con '+'."
        }
        if (normalized.endsWith("+")) {
            return "Completa la fórmula después de '+'."
        }
        if (normalized.contains("++")) {
            return "No uses signos '+' consecutivos."
        }
        val tokens = normalized.split("+")
        if (tokens.any { it.length != 1 }) {
            return "Separa las letras con '+' (ej: A+B)."
        }
        val rangeLabel = formatAllowedRange(allowedLetters)
        if (tokens.any { it.single() !in allowedLetters }) {
            return "Solo se permiten letras anteriores ($rangeLabel) y '+'."
        }
        return null
    }

    fun formatPercentForInput(value: Double): String {
        if (!value.isFinite() || value <= 0.0) return "0"
        val asLong = value.toLong()
        return if (value == asLong.toDouble()) {
            asLong.toString()
        } else {
            value.toString().trimEnd('0').trimEnd('.')
        }
    }

    fun filterPercentInput(rawInput: String): PercentInputFilterResult {
        val normalized = rawInput.replace(',', '.').trim()
        if (normalized.isEmpty()) {
            return PercentInputFilterResult(acceptedText = "", rejectedMessage = null)
        }
        if (normalized.length > MAX_PERCENT_INPUT_LENGTH) {
            return PercentInputFilterResult(
                acceptedText = null,
                rejectedMessage = "Máximo $MAX_PERCENT_INPUT_LENGTH caracteres en el porcentaje.",
            )
        }
        if (normalized.contains('-')) {
            return PercentInputFilterResult(
                acceptedText = null,
                rejectedMessage = "No se permiten números negativos; ingresa un valor desde 0.",
            )
        }
        if (normalized.count { it == '.' } > 1) {
            return PercentInputFilterResult(
                acceptedText = null,
                rejectedMessage = "Solo se permite un punto decimal en el porcentaje.",
            )
        }
        val invalidChar = normalized.firstOrNull { ch -> !ch.isDigit() && ch != '.' }
        if (invalidChar != null || !PercentInputRegex.matches(normalized)) {
            val message = if (invalidChar != null && invalidChar.isLetter()) {
                "Caracter no válido: el porcentaje no admite letras, solo números desde 0."
            } else {
                "Caracter no válido: solo se permiten números y punto decimal (ej: 0 o 14.94)."
            }
            return PercentInputFilterResult(
                acceptedText = null,
                rejectedMessage = message,
            )
        }

        val cleaned = if (normalized.length > 1 && normalized.startsWith("0") && normalized[1] != '.') {
            val trimmed = normalized.trimStart('0')
            when {
                trimmed.isEmpty() -> "0"
                trimmed.startsWith(".") -> "0$trimmed"
                else -> trimmed
            }
        } else {
            normalized
        }

        return PercentInputFilterResult(
            acceptedText = cleaned,
            rejectedMessage = null,
        )
    }

    fun validatePercentValue(percentText: String): String? {
        val normalized = percentText.trim()
        if (normalized.isEmpty()) {
            return "Ingresa un porcentaje (0 o mayor)."
        }
        if (normalized == ".") {
            return "Completa el número decimal (ej: 0.5)."
        }
        val parsed = normalized.toDoubleOrNull()
        if (parsed == null || !parsed.isFinite() || parsed < 0.0) {
            return "Ingresa un porcentaje válido (>= 0)."
        }
        return null
    }
}
