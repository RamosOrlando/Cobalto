package com.cobalto.core.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Contenedor reutilizable que oculta la acción de eliminar detrás de la fila
 * y la muestra al arrastrar de izquierda a derecha.
 */
@Composable
fun SwipeToRevealDeleteBox(
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    actionWidth: Dp = 64.dp,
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
    val isRevealed = offsetX.value >= (actionWidthPx * 0.9f)

    LaunchedEffect(enabled) {
        if (!enabled && offsetX.value != 0f) {
            offsetX.animateTo(0f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        // Fondo con botón eliminar revelado al arrastrar de izquierda a derecha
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
                    .clickable(enabled = enabled && offsetX.value > (actionWidthPx * 0.2f)) {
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

        // Contenido principal deslizable hacia la derecha
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .background(containerColor)
                .then(
                    if (enabled) {
                        Modifier.pointerInput(actionWidthPx) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    coroutineScope.launch {
                                        val target = if (offsetX.value >= (actionWidthPx * 0.45f)) {
                                            actionWidthPx
                                        } else {
                                            0f
                                        }
                                        offsetX.animateTo(
                                            targetValue = target,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMedium,
                                            ),
                                        )
                                    }
                                },
                                onDragCancel = {
                                    coroutineScope.launch {
                                        offsetX.animateTo(0f)
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    val newOffset = (offsetX.value + dragAmount).coerceIn(0f, actionWidthPx)
                                    if (newOffset != offsetX.value) {
                                        change.consume()
                                        coroutineScope.launch {
                                            offsetX.snapTo(newOffset)
                                        }
                                    }
                                },
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            content()

            // Al tocar la fila mientras el botón está visible, se cierra suavemente
            if (isRevealed) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            coroutineScope.launch {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                )
                            }
                        },
                )
            }
        }
    }
}
