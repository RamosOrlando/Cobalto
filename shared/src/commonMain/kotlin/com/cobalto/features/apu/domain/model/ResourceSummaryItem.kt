package com.cobalto.features.apu.domain.model

data class ResourceSummaryItem(
    val resourceId: String,
    val name: String,
    val unit: String,
    val unitPrice: Double,
    val type: ResourceFilterType,
    val totalQuantity: Double? = null,
) {
    val subtotal: Double?
        get() = totalQuantity?.let { it * unitPrice }
}
