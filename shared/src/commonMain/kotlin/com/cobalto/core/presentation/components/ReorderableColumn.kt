package com.cobalto.core.presentation.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.cobalto.core.presentation.util.rememberReorderableState

/**
 * Scope proporcionado a cada fila dentro de [ReorderableColumn] para asignar
 * el área de arrastre (presión prolongada + desplazamiento vertical) a cualquier columna o elemento.
 */
@Stable
class ReorderableItemScope internal constructor(
    val isDragging: Boolean,
    val isAnyItemDragging: Boolean,
    private val itemKey: Any,
    private val reorderEnabled: Boolean,
    private val canDrag: Boolean,
    private val onDragStart: () -> Unit,
    private val onDrag: (Float) -> Unit,
    private val onDragEnd: () -> Unit,
) {
    /**
     * Convierte cualquier elemento (p. ej. la columna Parcial/Total o un ícono) en la zona
     * táctil para reordenar mediante presión prolongada + arrastre vertical, con feedback háptico.
     */
    @Composable
    fun Modifier.reorderableLongPressHandle(
        minTouchHeight: Dp = 36.dp,
    ): Modifier {
        if (!reorderEnabled) return this

        val hapticFeedback = LocalHapticFeedback.current
        val currentCanDrag by rememberUpdatedState(canDrag)
        val currentOnDragStart by rememberUpdatedState(onDragStart)
        val currentOnDrag by rememberUpdatedState(onDrag)
        val currentOnDragEnd by rememberUpdatedState(onDragEnd)

        return this
            .heightIn(min = minTouchHeight)
            .pointerInput(itemKey) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        if (currentCanDrag) {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnDragStart()
                        }
                    },
                    onDrag = { change, dragAmount ->
                        if (currentCanDrag) {
                            change.consume()
                            currentOnDrag(dragAmount.y)
                        }
                    },
                    onDragEnd = {
                        if (currentCanDrag) {
                            currentOnDragEnd()
                        }
                    },
                    onDragCancel = {
                        if (currentCanDrag) {
                            currentOnDragEnd()
                        }
                    },
                )
            }
    }
}

/**
 * Lista vertical reutilizable con reordenamiento por presión prolongada y arrastre.
 *
 * Si [onReordered] es `null`, se renderiza como una lista normal sin habilitar gestos de arrastre.
 * Compatible con [SwipeToRevealDeleteBox] pasando `enabled = !isAnyItemDragging`.
 */
@Composable
fun <T> ReorderableColumn(
    items: List<T>,
    getItemId: (T) -> String,
    onReordered: ((List<T>) -> Unit)?,
    modifier: Modifier = Modifier,
    stateKey: Any? = Unit,
    estimatedRowHeight: Dp = 48.dp,
    dragShadowElevation: Float = 12f,
    onDraggingStateChange: (Boolean) -> Unit = {},
    divider: (@Composable () -> Unit)? = null,
    itemContent: @Composable ReorderableItemScope.(index: Int, item: T) -> Unit,
) {
    val reorderEnabled = onReordered != null
    val reorderState = rememberReorderableState(
        items = items,
        getItemId = getItemId,
        onReordered = { reordered -> onReordered?.invoke(reordered) },
        stateKey = stateKey,
    )

    LaunchedEffect(reorderState.isDragging) {
        onDraggingStateChange(reorderState.isDragging)
    }

    val density = LocalDensity.current
    val fallbackRowHeightPx = with(density) { estimatedRowHeight.toPx() }
    val itemHeights = remember(stateKey) { mutableStateMapOf<String, Float>() }
    val effectiveRowHeightPx = reorderState.draggingItemId?.let { itemHeights[it] }
        ?: itemHeights.values.takeIf { it.isNotEmpty() }?.average()?.toFloat()
        ?: fallbackRowHeightPx

    val displayItems = if (reorderEnabled) reorderState.localItems else items
    val canDrag = reorderEnabled && (displayItems.size > 1)

    Column(modifier = modifier.fillMaxWidth()) {
        displayItems.forEachIndexed { index, item ->
            val itemId = getItemId(item)
            key(itemId) {
                val isDraggingThisItem = reorderEnabled && (itemId == reorderState.draggingItemId)
                val itemOffsetY = if (reorderEnabled) {
                    reorderState.getItemOffsetY(item, effectiveRowHeightPx)
                } else {
                    0f
                }

                val itemScope = ReorderableItemScope(
                    isDragging = isDraggingThisItem,
                    isAnyItemDragging = reorderState.isDragging,
                    itemKey = itemId,
                    reorderEnabled = reorderEnabled,
                    canDrag = canDrag,
                    onDragStart = { reorderState.startDrag(item) },
                    onDrag = { dragAmountY -> reorderState.onDrag(dragAmountY) },
                    onDragEnd = { reorderState.endDrag(effectiveRowHeightPx) },
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDraggingThisItem) 1f else 0f)
                        .graphicsLayer {
                            translationY = itemOffsetY
                            shadowElevation = if (isDraggingThisItem) dragShadowElevation else 0f
                        }
                        .onSizeChanged { size ->
                            if (size.height > 0) {
                                itemHeights[itemId] = size.height.toFloat()
                            }
                        },
                ) {
                    itemScope.itemContent(index, item)
                }

                if (divider != null) {
                    divider()
                }
            }
        }
    }
}
