package com.cobalto.core.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/**
 * Contenedor reutilizable que oculta la acción de eliminar detrás de la fila
 * y la muestra al arrastrar de izquierda a derecha.
 * Si el botón queda visible sin ejecutarse, se cierra automáticamente tras [autoCloseDelayMillis].
 */
@Composable
fun SwipeToRevealDeleteBox(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    actionWidth: Dp = 64.dp,
    autoCloseDelayMillis: Long = 5_000L,
    deleteContentDescription: String = "Eliminar",
    containerColor: Color = MaterialTheme.colorScheme.surface,
    deleteBackgroundColor: Color = MaterialTheme.colorScheme.error,
    deleteIconTint: Color = MaterialTheme.colorScheme.onError,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val actionWidthPx = with(density) { actionWidth.toPx() }
    val offsetX = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    val currentEnabled by rememberUpdatedState(enabled)
    var isDragging by remember { mutableStateOf(value = false) }
    var isOpen by remember { mutableStateOf(value = false) }

    fun animateClose() {
        isOpen = false
        coroutineScope.launch {
            offsetX.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    LaunchedEffect(enabled) {
        if (!enabled) {
            isDragging = false
            isOpen = false
            if (offsetX.value != 0f) {
                animateClose()
            }
        }
    }

    LaunchedEffect(isOpen, isDragging, autoCloseDelayMillis) {
        if (isOpen && !isDragging && (autoCloseDelayMillis > 0L)) {
            delay(autoCloseDelayMillis.milliseconds)
            animateClose()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        // Fondo con botón eliminar revelado solo mientras la fila está desplazada
        if (offsetX.value > 0f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(deleteBackgroundColor),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .width(actionWidth)
                        .fillMaxHeight()
                        .clickable(enabled = enabled && (offsetX.value > (actionWidthPx * 0.2f))) {
                            isOpen = false
                            coroutineScope.launch {
                                offsetX.snapTo(0f)
                            }
                            onDelete()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = deleteContentDescription,
                        tint = deleteIconTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Contenido principal deslizable hacia la derecha
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .background(containerColor)
                .pointerInput(actionWidthPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!currentEnabled) return@awaitEachGesture

                        var overSlop = 0f
                        val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                            if (!currentEnabled) return@awaitHorizontalTouchSlopOrCancellation
                            val wouldMove = (offsetX.value + over).coerceIn(0f, actionWidthPx) != offsetX.value
                            if (wouldMove) {
                                change.consume()
                                overSlop = over
                            }
                        }

                        if ((drag != null) && currentEnabled) {
                            isDragging = true
                            isOpen = false
                            var currentOffset = (offsetX.value + overSlop).coerceIn(0f, actionWidthPx)
                            if (currentOffset != offsetX.value) {
                                coroutineScope.launch {
                                    offsetX.snapTo(currentOffset)
                                }
                            }

                            val completed = horizontalDrag(drag.id) { change ->
                                if (!currentEnabled) return@horizontalDrag
                                val dragAmount = change.positionChange().x
                                if (dragAmount != 0f) {
                                    change.consume()
                                    val newOffset = (currentOffset + dragAmount).coerceIn(0f, actionWidthPx)
                                    if (newOffset != currentOffset) {
                                        currentOffset = newOffset
                                        coroutineScope.launch {
                                            offsetX.snapTo(newOffset)
                                        }
                                    }
                                }
                            }

                            isDragging = false
                            if (completed && currentEnabled) {
                                val shouldOpen = currentOffset >= (actionWidthPx * 0.45f)
                                isOpen = shouldOpen
                                coroutineScope.launch {
                                    offsetX.animateTo(
                                        targetValue = if (shouldOpen) actionWidthPx else 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                    )
                                }
                            } else {
                                animateClose()
                            }
                        }
                    }
                },
        ) {
            content()

            // Al tocar la fila mientras el botón está visible, se cierra suavemente
            if (isOpen) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            animateClose()
                        },
                )
            }
        }
    }
}
