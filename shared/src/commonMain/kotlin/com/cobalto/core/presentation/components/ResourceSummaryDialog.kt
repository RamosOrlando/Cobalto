package com.cobalto.core.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cobalto.core.presentation.theme.IndustrialShapes
import com.cobalto.features.apu.domain.model.ResourceFilterType
import com.cobalto.features.apu.domain.model.ResourceSummaryItem
import kotlin.math.abs
import kotlin.math.round

private val PriceInputRegex = Regex("^\\d*\\.?\\d*$")
private const val MAX_PRICE_INPUT_LENGTH = 12

internal fun ResourceFilterType.displayTitle(): String = when (this) {
    ResourceFilterType.MATERIALS -> "Materiales"
    ResourceFilterType.LABOR -> "Mano de Obra"
    ResourceFilterType.EQUIPMENT -> "Equipo"
}

internal fun ResourceFilterType.categoryIcon(): ImageVector = when (this) {
    ResourceFilterType.MATERIALS -> Icons.Default.Straighten
    ResourceFilterType.LABOR -> Icons.Default.Person
    ResourceFilterType.EQUIPMENT -> Icons.Default.PrecisionManufacturing
}

@Composable
internal fun ResourceFilterType.categoryTint(): Color = when (this) {
    ResourceFilterType.MATERIALS -> MaterialTheme.colorScheme.primary
    ResourceFilterType.LABOR -> MaterialTheme.colorScheme.secondary
    ResourceFilterType.EQUIPMENT -> MaterialTheme.colorScheme.tertiary
}

@Composable
fun ResourceSummaryDialog(
    category: ResourceFilterType,
    resources: List<ResourceSummaryItem>,
    showQuantityAndSubtotal: Boolean,
    onDismiss: () -> Unit,
    onUnitPriceChange: ((ResourceSummaryItem, Double) -> Unit)? = null,
) {
    val categoryTotal = remember(resources, showQuantityAndSubtotal) {
        if (showQuantityAndSubtotal) {
            resources.sumOf { it.subtotal ?: 0.0 }
        } else {
            0.0
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = IndustrialShapes.medium,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 680.dp)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = IndustrialShapes.medium,
                ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = category.categoryIcon(),
                        contentDescription = null,
                        tint = category.categoryTint(),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = category.displayTitle(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (resources.size == 1) "1 recurso" else "${resources.size} recursos",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (resources.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 40.dp),
                    ) {
                        Text(
                            text = "No hay recursos de ${category.displayTitle().lowercase()} registrados.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    // Table Header
                    ResourceSummaryHeaderRow(
                        showQuantityAndSubtotal = showQuantityAndSubtotal,
                        isUnitPriceEditable = onUnitPriceChange != null,
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Table Rows
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                    ) {
                        itemsIndexed(
                            items = resources,
                            key = { _, item -> item.resourceId },
                        ) { index, resource ->
                            ResourceSummaryRow(
                                item = resource,
                                showQuantityAndSubtotal = showQuantityAndSubtotal,
                                alternateBackground = (index % 2) == 1,
                                onUnitPriceChange = onUnitPriceChange?.let { callback ->
                                    { newPrice -> callback(resource, newPrice) }
                                },
                            )
                            if (index < resources.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                )
                            }
                        }
                    }

                    if (showQuantityAndSubtotal) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "TOTAL ${category.displayTitle().uppercase()}:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${formatTwoDecimals(categoryTotal)} Bs.",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Footer
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourceSummaryHeaderRow(
    showQuantityAndSubtotal: Boolean,
    isUnitPriceEditable: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        if (showQuantityAndSubtotal) {
            Text(
                text = "Recurso",
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(2.15f),
            )
            Text(
                text = "Unid.",
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(0.60f),
            )
            Text(
                text = "Cant.",
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                textAlign = TextAlign.End,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(0.85f),
            )
            Text(
                text = "P.Unit",
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                textAlign = if (isUnitPriceEditable) TextAlign.Center else TextAlign.End,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1.15f),
            )
            Text(
                text = "Parcial",
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                textAlign = TextAlign.End,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1.05f),
            )
        } else {
            Text(
                text = "Recurso",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(3.2f),
            )
            Text(
                text = "Unid.",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(0.9f),
            )
            Text(
                text = "P.Unit",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                textAlign = TextAlign.End,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1.1f),
            )
        }
    }
}

@Composable
private fun ResourceSummaryRow(
    item: ResourceSummaryItem,
    showQuantityAndSubtotal: Boolean,
    alternateBackground: Boolean,
    onUnitPriceChange: ((Double) -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (alternateBackground) {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                } else {
                    Color.Transparent
                },
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        if (showQuantityAndSubtotal) {
            Text(
                text = item.name,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(2.15f)
                    .padding(end = 4.dp),
            )
            Text(
                text = item.unit,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.60f),
            )
            Text(
                text = formatQuantitySummary(item.totalQuantity ?: 0.0),
                fontSize = 11.sp,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier
                    .weight(0.85f)
                    .padding(end = 4.dp),
            )

            if (onUnitPriceChange != null) {
                EditableUnitPriceField(
                    resourceKey = item.resourceId,
                    unitPrice = item.unitPrice,
                    onUnitPriceChange = onUnitPriceChange,
                    modifier = Modifier
                        .weight(1.15f)
                        .padding(horizontal = 2.dp),
                )
            } else {
                Text(
                    text = formatTwoDecimals(item.unitPrice),
                    fontSize = 11.sp,
                    textAlign = TextAlign.End,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.weight(1.15f),
                )
            }

            Text(
                text = formatTwoDecimals(item.subtotal ?: 0.0),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = Modifier.weight(1.05f),
            )
        } else {
            Text(
                text = item.name,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(3.2f)
                    .padding(end = 6.dp),
            )
            Text(
                text = item.unit,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.9f),
            )
            Text(
                text = "${formatTwoDecimals(item.unitPrice)} Bs.",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = Modifier.weight(1.1f),
            )
        }
    }
}

@Composable
private fun EditableUnitPriceField(
    resourceKey: String,
    unitPrice: Double,
    onUnitPriceChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    var priceText by remember(resourceKey) { mutableStateOf(formatEditablePrice(unitPrice)) }
    var lastCommittedPrice by remember(resourceKey) { mutableDoubleStateOf(unitPrice) }
    var isFocused by remember(resourceKey) { mutableStateOf(false) }

    LaunchedEffect(unitPrice, isFocused) {
        if (!isFocused) {
            lastCommittedPrice = unitPrice
            val formatted = formatEditablePrice(unitPrice)
            if (priceText != formatted) {
                priceText = formatted
            }
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        BasicTextField(
            value = priceText,
            onValueChange = { rawInput ->
                val sanitized = sanitizePriceInput(rawInput) ?: return@BasicTextField
                priceText = sanitized
                val parsed = sanitized.toDoubleOrNull() ?: 0.0
                if (parsed != lastCommittedPrice) {
                    lastCommittedPrice = parsed
                    onUnitPriceChange(parsed)
                }
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 11.sp,
                lineHeight = TextUnit.Unspecified,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() },
            ),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .background(
                            color = if (isFocused) {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            shape = IndustrialShapes.small,
                        )
                        .border(
                            width = if (isFocused) 1.5.dp else 1.dp,
                            color = if (isFocused) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            shape = IndustrialShapes.small,
                        )
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    innerTextField()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    val wasFocused = isFocused
                    isFocused = focusState.isFocused
                    if (wasFocused && !focusState.isFocused) {
                        priceText = formatEditablePrice(lastCommittedPrice)
                    }
                },
        )
    }
}

private fun formatTwoDecimals(value: Double): String {
    if (!value.isFinite()) return "0.00"
    val scaled = round(value * 100.0).toLong()
    val sign = if (scaled < 0) "-" else ""
    val absScaled = abs(scaled)
    val intPart = absScaled / 100L
    val fracPart = (absScaled % 100L).toString().padStart(2, '0')
    return "$sign$intPart.$fracPart"
}

private fun formatEditablePrice(value: Double): String {
    if (!value.isFinite() || value == 0.0) return "0"
    val asLong = value.toLong()
    if (value == asLong.toDouble()) return asLong.toString()
    val raw = value.toString()
    return if (raw.contains('E', ignoreCase = true)) {
        val scaled = round(value * 1_000_000.0).toLong()
        val intPart = scaled / 1_000_000L
        val fracPart = abs(scaled % 1_000_000L)
            .toString()
            .padStart(6, '0')
            .trimEnd('0')
        if (fracPart.isEmpty()) intPart.toString() else "$intPart.$fracPart"
    } else {
        raw.trimEnd('0').trimEnd('.')
    }
}

private fun sanitizePriceInput(raw: String): String? {
    val normalized = raw.replace(',', '.')
    if (normalized.isEmpty()) return ""
    if (normalized.length > MAX_PRICE_INPUT_LENGTH || !PriceInputRegex.matches(normalized)) {
        return null
    }
    if (normalized.length > 1 && normalized.startsWith("0") && normalized[1] != '.') {
        val trimmed = normalized.trimStart('0')
        return when {
            trimmed.isEmpty() -> "0"
            trimmed.startsWith(".") -> "0$trimmed"
            else -> trimmed
        }
    }
    return normalized
}

private fun formatQuantitySummary(value: Double): String {
    if (!value.isFinite() || value == 0.0) return "0.00"
    if (abs(value) < 0.01) {
        val scaled = round(value * 10_000.0).toLong()
        val sign = if (scaled < 0) "-" else ""
        val absScaled = abs(scaled)
        val intPart = absScaled / 10_000L
        val fracPart = (absScaled % 10_000L).toString().padStart(4, '0').trimEnd('0')
        return if (fracPart.isEmpty()) "$sign$intPart" else "$sign$intPart.$fracPart"
    }
    return formatTwoDecimals(value)
}
