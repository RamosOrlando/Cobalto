package com.cobalto.features.apu.domain.model

data class ApuResourceItem(
    val code: String? = null,
    val description: String,
    val unit: String,
    val quantity: Double,
    val unitPrice: Double,
    val sectionId: String? = null,
    val orderIndex: Int = 0
) {
    val totalPrice: Double get() = quantity * unitPrice
}

enum class ResourceFilterType {
    MATERIALS,
    LABOR,
    EQUIPMENT;

    companion object {
        const val LABOR_SECTION_ID = "Labor-Labor"
        const val EQUIPMENT_SECTION_ID = "Equipment-Equipment"

        fun fromSectionId(sectionId: String?): ResourceFilterType = when (sectionId) {
            LABOR_SECTION_ID -> LABOR
            EQUIPMENT_SECTION_ID -> EQUIPMENT
            else -> MATERIALS
        }
    }
}
