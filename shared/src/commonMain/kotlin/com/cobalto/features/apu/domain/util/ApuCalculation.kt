package com.cobalto.features.apu.domain.util

import com.cobalto.features.apu.domain.model.ApuCategorySection
import com.cobalto.features.apu.domain.model.ApuResourceItem
import com.cobalto.features.apu.domain.model.ResourceFilterType
import com.cobalto.features.incidence_format.domain.model.IncidenceFormat
import com.cobalto.features.incidence_format.domain.util.ApuIncidenceCalculator
import com.cobalto.features.incidence_format.domain.util.EvaluatedIncidence

data class ApuCalculationResult(
    val sections: List<ApuCategorySection>,
    val evaluatedIncidences: List<EvaluatedIncidence>,
    val grandTotal: Double
)

object ApuCalculator {
    fun calculate(
        resources: List<ApuResourceItem>,
        incidenceFormats: List<IncidenceFormat>,
        sortByOrderIndex: Boolean = false,
        fallbackTotal: Double? = null
    ): ApuCalculationResult {
        val grouped = resources.groupBy { ResourceFilterType.fromSectionId(it.sectionId) }

        fun itemsFor(type: ResourceFilterType): List<ApuResourceItem> {
            val list = grouped[type].orEmpty()
            return if (sortByOrderIndex) list.sortedBy { it.orderIndex } else list
        }

        val materials = ApuCategorySection(
            type = ResourceFilterType.MATERIALS,
            number = "1.-",
            title = "MATERIALES",
            items = itemsFor(ResourceFilterType.MATERIALS)
        )
        val labor = ApuCategorySection(
            type = ResourceFilterType.LABOR,
            number = "2.-",
            title = "MANO DE OBRA",
            items = itemsFor(ResourceFilterType.LABOR)
        )
        val equipment = ApuCategorySection(
            type = ResourceFilterType.EQUIPMENT,
            number = "3.-",
            title = "EQUIPO, MAQUINARIA Y HERRAMIENTAS",
            items = itemsFor(ResourceFilterType.EQUIPMENT)
        )

        val sections = listOf(materials, labor, equipment)

        val evaluatedIncidences = ApuIncidenceCalculator.calculateIncidences(
            subtotalMaterials = materials.subtotal,
            subtotalLabor = labor.subtotal,
            subtotalEquipment = equipment.subtotal,
            incidences = incidenceFormats
        )

        val finalIncidence = evaluatedIncidences.find {
            it.incidence.codigo.equals("T-PU", ignoreCase = true) ||
                it.incidence.incidenceId.equals("M", ignoreCase = true)
        } ?: evaluatedIncidences.lastOrNull()

        val calculatedPU = finalIncidence?.calculatedValue ?: sections.sumOf { it.subtotal }
        val grandTotal = if (fallbackTotal != null && calculatedPU <= 0.0) {
            fallbackTotal
        } else {
            calculatedPU
        }

        return ApuCalculationResult(
            sections = sections,
            evaluatedIncidences = evaluatedIncidences,
            grandTotal = grandTotal
        )
    }
}
