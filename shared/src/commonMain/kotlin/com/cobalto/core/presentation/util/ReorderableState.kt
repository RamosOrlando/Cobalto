package com.cobalto.core.presentation.util

import androidx.compose.runtime.*
import kotlin.math.roundToInt

@Stable
class ReorderableState<T>(
    initialItems: List<T>,
    private var getItemId: (T) -> String,
    private var onReordered: (List<T>) -> Unit,
) {
    var localItems by mutableStateOf(initialItems)
        private set

    var draggingItemId by mutableStateOf<String?>(null)
        private set

    var draggingInitialIndex by mutableIntStateOf(-1)
        private set

    var dragDeltaY by mutableFloatStateOf(0f)
        private set

    var isPendingReorder by mutableStateOf(value = false)
        private set

    val isDragging: Boolean get() = draggingItemId != null

    fun updateCallbacks(
        getItemId: (T) -> String,
        onReordered: (List<T>) -> Unit,
    ) {
        this.getItemId = getItemId
        this.onReordered = onReordered
    }

    fun updateItems(newItems: List<T>) {
        if (draggingItemId == null) {
            val currentIds = localItems.map(getItemId)
            val incomingIds = newItems.map(getItemId)
            val idsChanged = currentIds.size != incomingIds.size || currentIds.toSet() != incomingIds.toSet()
            if (!isPendingReorder || currentIds == incomingIds || idsChanged) {
                localItems = newItems
                isPendingReorder = false
            }
        }
    }

    fun startDrag(item: T) {
        if (localItems.size <= 1) return
        val id = getItemId(item)
        val index = localItems.indexOfFirst { getItemId(it) == id }
        if (index != -1) {
            draggingItemId = id
            draggingInitialIndex = index
            dragDeltaY = 0f
        }
    }

    fun onDrag(dragAmountY: Float) {
        if (draggingItemId == null) return
        dragDeltaY += dragAmountY
    }

    fun endDrag(rowHeightPx: Float) {
        if ((draggingItemId != null) && (draggingInitialIndex != -1) && localItems.isNotEmpty() && (rowHeightPx > 0f)) {
            val steps = (dragDeltaY / rowHeightPx).roundToInt()
            val targetIndex = (draggingInitialIndex + steps).coerceIn(0, localItems.lastIndex)

            if (targetIndex != draggingInitialIndex) {
                val reordered = localItems.toMutableList().apply {
                    val moved = removeAt(draggingInitialIndex)
                    add(targetIndex, moved)
                }
                localItems = reordered
                isPendingReorder = true
                onReordered(reordered)
            }
        }
        draggingItemId = null
        draggingInitialIndex = -1
        dragDeltaY = 0f
    }

    fun getTargetIndex(rowHeightPx: Float): Int {
        if ((draggingItemId == null) || (draggingInitialIndex == -1) || localItems.isEmpty() || (rowHeightPx <= 0f)) {
            return -1
        }
        val steps = (dragDeltaY / rowHeightPx).roundToInt()
        return (draggingInitialIndex + steps).coerceIn(0, localItems.lastIndex)
    }

    fun getItemOffsetY(item: T, rowHeightPx: Float): Float {
        val id = getItemId(item)
        val index = localItems.indexOfFirst { getItemId(it) == id }
        if (index == -1) return 0f

        val targetIndex = getTargetIndex(rowHeightPx)

        return if (id == draggingItemId) {
            dragDeltaY
        } else if ((draggingItemId != null) && (draggingInitialIndex != -1) && (targetIndex != -1)) {
            if ((draggingInitialIndex < targetIndex) && (index in (draggingInitialIndex + 1)..targetIndex)) {
                -rowHeightPx
            } else if ((draggingInitialIndex > targetIndex) && (index in targetIndex..<draggingInitialIndex)) {
                rowHeightPx
            } else {
                0f
            }
        } else {
            0f
        }
    }

    fun getDisplayPosition(item: T, rowHeightPx: Float): Int {
        val id = getItemId(item)
        val index = localItems.indexOfFirst { getItemId(it) == id }
        if (index == -1) return 1

        val targetIndex = getTargetIndex(rowHeightPx)
        val isDraggingThisItem = id == draggingItemId

        return if (isDraggingThisItem && (targetIndex != -1)) {
            targetIndex + 1
        } else if ((draggingItemId != null) && (draggingInitialIndex != -1) && (targetIndex != -1)) {
            if ((draggingInitialIndex < targetIndex) && (index in (draggingInitialIndex + 1)..targetIndex)) {
                index
            } else if ((draggingInitialIndex > targetIndex) && (index in targetIndex..<draggingInitialIndex)) {
                index + 2
            } else {
                index + 1
            }
        } else {
            index + 1
        }
    }
}

@Composable
fun <T> rememberReorderableState(
    items: List<T>,
    getItemId: (T) -> String,
    onReordered: (List<T>) -> Unit,
    stateKey: Any? = Unit,
): ReorderableState<T> {
    val state = remember(stateKey) { ReorderableState(items, getItemId, onReordered) }
    SideEffect {
        state.updateCallbacks(getItemId, onReordered)
    }
    LaunchedEffect(items) {
        state.updateItems(items)
    }
    return state
}
