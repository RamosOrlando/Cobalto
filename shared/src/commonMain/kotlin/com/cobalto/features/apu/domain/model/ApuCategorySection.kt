package com.cobalto.features.apu.domain.model

data class ApuCategorySection(
    val type: ResourceFilterType,
    val number: String,
    val title: String,
    val items: List<ApuResourceItem>
) {
    val subtotal: Double get() = items.sumOf { it.totalPrice }
}
