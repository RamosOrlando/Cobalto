package com.cobalto.core.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.cobalto.core.presentation.theme.IndustrialShapes

/**
 * Estado reutilizable para controlar cualquier selector multi-inserción
 * (diálogo en pantallas compactas o panel lateral derecho en pantallas grandes).
 */
@Stable
class MultiAddPickerState<T>(
    private val targetKey: (T) -> Any? = { it },
) {
    var activeTarget by mutableStateOf<T?>(null)
        private set

    var addedCount by mutableIntStateOf(0)
        private set

    val isVisible: Boolean
        get() = activeTarget != null

    fun open(target: T) {
        val current = activeTarget
        if ((current == null) || (targetKey(current) != targetKey(target))) {
            addedCount = 0
        }
        activeTarget = target
    }

    fun recordAddition() {
        addedCount++
    }

    fun close() {
        activeTarget = null
        addedCount = 0
    }
}

@Composable
fun <T> rememberMultiAddPickerState(
    targetKey: (T) -> Any? = { it },
): MultiAddPickerState<T> = remember { MultiAddPickerState(targetKey = targetKey) }

@Composable
fun <T> AdaptiveMultiAddPickerLayout(
    state: MultiAddPickerState<T>,
    pickerTitle: (T) -> String,
    modifier: Modifier = Modifier,
    pickerSubtitle: (T) -> String? = { null },
    finishButtonText: String = "Listo",
    finishButtonIcon: ImageVector? = Icons.Default.Check,
    wideScreenBreakpoint: Dp = 600.dp,
    minSidePanelWidth: Dp = 280.dp,
    maxSidePanelWidth: Dp = 380.dp,
    sidePanelWidthFraction: Float = 0.42f,
    maxDialogContentHeight: Dp = 440.dp,
    pickerContent: @Composable ColumnScope.(T) -> Unit,
    mainContent: @Composable () -> Unit,
) {
    var lastTarget by remember { mutableStateOf<T?>(null) }
    val currentTarget = state.activeTarget
    if (currentTarget != null) {
        lastTarget = currentTarget
    }
    val renderedTarget = currentTarget ?: lastTarget

    AdaptiveMultiAddPickerLayout(
        isPickerVisible = state.isVisible,
        pickerTitle = renderedTarget?.let(pickerTitle).orEmpty(),
        onFinishPicker = state::close,
        modifier = modifier,
        pickerSubtitle = renderedTarget?.let(pickerSubtitle),
        addedCount = state.addedCount,
        finishButtonText = finishButtonText,
        finishButtonIcon = finishButtonIcon,
        wideScreenBreakpoint = wideScreenBreakpoint,
        minSidePanelWidth = minSidePanelWidth,
        maxSidePanelWidth = maxSidePanelWidth,
        sidePanelWidthFraction = sidePanelWidthFraction,
        maxDialogContentHeight = maxDialogContentHeight,
        pickerContent = {
            renderedTarget?.let { target ->
                pickerContent(target)
            }
        },
        mainContent = mainContent,
    )
}

@Composable
fun AdaptiveMultiAddPickerLayout(
    isPickerVisible: Boolean,
    pickerTitle: String,
    onFinishPicker: () -> Unit,
    modifier: Modifier = Modifier,
    pickerSubtitle: String? = null,
    addedCount: Int = 0,
    finishButtonText: String = "Listo",
    finishButtonIcon: ImageVector? = Icons.Default.Check,
    wideScreenBreakpoint: Dp = 600.dp,
    minSidePanelWidth: Dp = 280.dp,
    maxSidePanelWidth: Dp = 380.dp,
    sidePanelWidthFraction: Float = 0.42f,
    maxDialogContentHeight: Dp = 440.dp,
    pickerContent: @Composable ColumnScope.() -> Unit,
    mainContent: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= wideScreenBreakpoint
        val resolvedSidePanelWidth = (maxWidth * sidePanelWidthFraction).coerceIn(
            minimumValue = minSidePanelWidth,
            maximumValue = maxSidePanelWidth,
        )

        if (isWideScreen) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    mainContent()
                }

                AnimatedVisibility(
                    visible = isPickerVisible,
                    enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
                    exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut(),
                ) {
                    Row(modifier = Modifier.fillMaxHeight()) {
                        VerticalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )
                        MultiAddPickerPanel(
                            title = pickerTitle,
                            subtitle = pickerSubtitle,
                            addedCount = addedCount,
                            finishButtonText = finishButtonText,
                            finishButtonIcon = finishButtonIcon,
                            onFinish = onFinishPicker,
                            modifier = Modifier
                                .width(resolvedSidePanelWidth)
                                .fillMaxHeight(),
                            content = pickerContent,
                        )
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                mainContent()
            }

            if (isPickerVisible) {
                MultiAddPickerDialog(
                    title = pickerTitle,
                    subtitle = pickerSubtitle,
                    addedCount = addedCount,
                    finishButtonText = finishButtonText,
                    finishButtonIcon = finishButtonIcon,
                    maxContentHeight = maxDialogContentHeight,
                    onFinish = onFinishPicker,
                    content = pickerContent,
                )
            }
        }
    }
}

@Composable
fun MultiAddPickerPanel(
    title: String,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    addedCount: Int = 0,
    finishButtonText: String = "Listo",
    finishButtonIcon: ImageVector? = Icons.Default.Check,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                content = content,
            )

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                MultiAddFinishButton(
                    addedCount = addedCount,
                    finishButtonText = finishButtonText,
                    finishButtonIcon = finishButtonIcon,
                    onClick = onFinish,
                )
            }
        }
    }
}

@Composable
fun MultiAddPickerDialog(
    title: String,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    addedCount: Int = 0,
    finishButtonText: String = "Listo",
    finishButtonIcon: ImageVector? = Icons.Default.Check,
    maxContentHeight: Dp = 440.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
        title = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxContentHeight),
                content = content,
            )
        },
        confirmButton = {
            MultiAddFinishButton(
                addedCount = addedCount,
                finishButtonText = finishButtonText,
                finishButtonIcon = finishButtonIcon,
                onClick = onFinish,
            )
        },
        shape = IndustrialShapes.medium,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier,
    )
}

@Composable
private fun MultiAddFinishButton(
    addedCount: Int,
    finishButtonText: String,
    finishButtonIcon: ImageVector?,
    onClick: () -> Unit,
) {
    val resolvedButtonLabel = if (addedCount > 0) {
        "$finishButtonText ($addedCount)"
    } else {
        finishButtonText
    }

    Button(
        onClick = onClick,
        shape = IndustrialShapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (finishButtonIcon != null) {
            Icon(
                imageVector = finishButtonIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = resolvedButtonLabel,
            fontWeight = FontWeight.Bold,
        )
    }
}
