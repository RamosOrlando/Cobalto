package com.cobalto.features.apu.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cobalto.core.presentation.components.ReorderableColumn
import com.cobalto.core.presentation.components.SwipeToRevealDeleteBox
import com.cobalto.core.presentation.theme.IndustrialShapes
import com.cobalto.features.apu.domain.model.ApuCategorySection
import com.cobalto.features.apu.domain.model.ApuResourceItem
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

private val ApuQuantityRegex = Regex("^\\d*\\.?\\d*$")
private const val MAX_QUANTITY_INPUT_LENGTH = 12

@Composable
internal fun ApuTableHeaderRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Descripción", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(3.0f))
        Text("Unidad", fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
        Text("Rend.", fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
        Text("P.Unit", fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.weight(1.0f))
        Text("Total", fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.weight(1.1f))
    }
}

@Composable
internal fun ApuSectionBlock(
    section: ApuCategorySection,
    onAddClick: (() -> Unit)?,
    onQuantityChange: (ApuResourceItem, Double) -> Unit,
    onDeleteResource: (ApuResourceItem) -> Unit,
    onReorderResources: ((List<ApuResourceItem>) -> Unit)? = null,
) {
    var isSectionDragging by remember(section.type) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isSectionDragging) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    }
                )
                .padding(vertical = 6.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${section.number} ${section.title}",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (onAddClick != null) {
                IconButton(onClick = onAddClick, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Default.AddCircleOutline,
                        contentDescription = "Agregar Insumo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        ReorderableColumn(
            items = section.items,
            getItemId = { resourceItem -> resourceItem.code ?: "${section.type.name}_${resourceItem.description}" },
            onReordered = onReorderResources,
            stateKey = section.type,
            estimatedRowHeight = 44.dp,
            onDraggingStateChange = { isSectionDragging = it },
            divider = {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            },
        ) { _, resourceItem ->
            ApuResourceRow(
                item = resourceItem,
                isDragging = isDragging,
                swipeEnabled = !isAnyItemDragging,
                dragHandleModifier = Modifier.reorderableLongPressHandle(minTouchHeight = 36.dp),
                onQuantityChange = { newQty -> onQuantityChange(resourceItem, newQty) },
                onDelete = { onDeleteResource(resourceItem) },
            )
        }

        // Section Subtotal Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(vertical = 6.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = "SUBTOTAL ${section.title}: ",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Text(
                text = "${formatApuNumber(section.subtotal)} Bs.",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
internal fun ApuResourceRow(
    item: ApuResourceItem,
    onQuantityChange: (Double) -> Unit,
    onDelete: () -> Unit,
    isDragging: Boolean = false,
    swipeEnabled: Boolean = true,
    dragHandleModifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val resourceKey = item.code ?: "${item.sectionId}_${item.description}"
    var qtyText by remember(resourceKey) { mutableStateOf(formatApuQuantity(item.quantity)) }
    var lastCommittedQty by remember(resourceKey) { mutableDoubleStateOf(item.quantity) }
    var isFocused by remember(resourceKey) { mutableStateOf(false) }

    LaunchedEffect(item.quantity, isFocused) {
        if (!isFocused) {
            lastCommittedQty = item.quantity
            val formatted = formatApuQuantity(item.quantity)
            if (qtyText != formatted) {
                qtyText = formatted
            }
        }
    }

    SwipeToRevealDeleteBox(
        onDelete = onDelete,
        enabled = swipeEnabled,
        deleteContentDescription = "Eliminar ${item.description}",
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isDragging) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        Color.Transparent
                    }
                )
                .padding(vertical = 4.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.description,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(3.0f)
            )
            Text(
                text = item.unit,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.7f)
            )

            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicTextField(
                    value = qtyText,
                    onValueChange = { rawInput ->
                        val sanitized = sanitizeNumericInput(rawInput) ?: return@BasicTextField
                        qtyText = sanitized
                        val parsed = sanitized.toDoubleOrNull() ?: 0.0
                        if (parsed != lastCommittedQty) {
                            lastCommittedQty = parsed
                            onQuantityChange(parsed)
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 12.sp,
                        lineHeight = TextUnit.Unspecified,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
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
                                    shape = IndustrialShapes.small
                                )
                                .border(
                                    width = if (isFocused) 1.5.dp else 1.dp,
                                    color = if (isFocused) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = IndustrialShapes.small
                                )
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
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
                                qtyText = formatApuQuantity(lastCommittedQty)
                            }
                        }
                )
            }

            Box(
                modifier = Modifier.weight(1.0f),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = formatApuNumber(item.unitPrice),
                    fontSize = 11.sp,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .then(dragHandleModifier),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = formatApuNumber(item.totalPrice),
                    fontSize = 11.sp,
                    textAlign = TextAlign.End,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
internal fun ApuGrandTotalRow(grandTotal: Double) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(vertical = 10.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "PRECIO UNITARIO TOTAL (APU):",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = "${formatApuNumber(grandTotal)} Bs.",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

internal fun formatApuNumber(value: Double): String {
    val rounded = (value * 100.0).roundToInt() / 100.0
    return rounded.toString()
}

internal fun formatApuQuantity(value: Double): String {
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

private fun sanitizeNumericInput(raw: String): String? {
    val normalized = raw.replace(',', '.')
    if (normalized.isEmpty()) return ""
    if (normalized.length > MAX_QUANTITY_INPUT_LENGTH || !ApuQuantityRegex.matches(normalized)) {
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
