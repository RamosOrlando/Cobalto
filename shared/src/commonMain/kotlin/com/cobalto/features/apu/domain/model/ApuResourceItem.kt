package com.cobalto.features.apu.domain.model

data class ApuResourceItem(
    val code: String? = null,
    val description: String,
    val unit: String,
    val quantity: Double,
    val unitPrice: Double,
    val sectionId: String? = null
) {
    val totalPrice: Double get() = quantity * unitPrice
}

enum class ResourceFilterType {
    MATERIALS,
    LABOR,
    EQUIPMENT
}
