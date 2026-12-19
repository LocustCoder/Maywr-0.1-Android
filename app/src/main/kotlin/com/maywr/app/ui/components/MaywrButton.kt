package com.maywr.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.maywr.app.ui.skin.LocalUiSkin
import com.maywr.app.ui.skin.UiSkin

/**
 * Кнопка с поддержкой состояния выбора, разрушительного действия и текущего UI-скина.
 * Минимальная высота зоны нажатия — 48 dp.
 *
 * @param selected выделяет кнопку как выбранный вариант (например, в переключателе).
 * @param destructive оформляет кнопку как опасное действие (например, удаление).
 */
@Composable
fun MaywrButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    destructive: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    when (LocalUiSkin.current) {
        UiSkin.MATERIAL3 -> MaterialButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            selected = selected,
            destructive = destructive,
            content = content
        )

        UiSkin.LIQUID_GLASS -> GlassButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            selected = selected,
            destructive = destructive,
            content = content
        )
    }
}

@Composable
private fun MaterialButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    selected: Boolean,
    destructive: Boolean,
    content: @Composable RowScope.() -> Unit
) {
    val buttonModifier = modifier
        .heightIn(min = 48.dp)
        .semantics { this.selected = selected }
    val contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)

    if (selected) {
        Button(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled,
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (destructive) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.primary
                },
                contentColor = if (destructive) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimary
                }
            ),
            contentPadding = contentPadding,
            content = content
        )
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled,
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = if (destructive) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            ),
            border = BorderStroke(
                width = 1.dp,
                color = if (destructive) {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.outline
                }
            ),
            contentPadding = contentPadding,
            content = content
        )
    }
}

@Composable
private fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    selected: Boolean,
    destructive: Boolean,
    content: @Composable RowScope.() -> Unit
) {
    val shape: Shape = RoundedCornerShape(22.dp)
    val errorColor = MaterialTheme.colorScheme.error
    val backdrop = LocalGlassBackdrop.current
    val backgroundBrush = glassTintBrush(selected = selected, destructive = destructive)
    val edgeBrush = glassEdgeBrush(selected = selected, destructive = destructive)
    val contentColor = when {
        selected -> MaterialTheme.colorScheme.onSurface
        destructive -> errorColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.36f),
                spotColor = Color.Black.copy(alpha = 0.44f)
            )
            .clip(shape),
        contentAlignment = Alignment.Center
    ) {
        // Реальное размытие фона под стеклянной кнопкой
        GlassBlurLayer(
            backdrop = backdrop,
            shape = shape,
            blurRadius = 18.dp,
            modifier = Modifier.matchParentSize()
        )
        // Полупрозрачная многослойная подложка и верхний блик
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(backgroundBrush)
                .background(glassGlossBrush())
        )
        // Тонкая градиентная обводка с бликом
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(width = 1.dp, brush = edgeBrush, shape = shape)
        )
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                modifier = Modifier
                    .semantics { this.selected = selected }
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onClick
                    )
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

/** Круглая кнопка для иконок; используется в панелях инструментов и карточках. */
@Composable
fun MaywrIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    destructive: Boolean = false,
    content: @Composable () -> Unit
) {
    when (LocalUiSkin.current) {
        UiSkin.MATERIAL3 -> {
            val container = when {
                selected && destructive -> MaterialTheme.colorScheme.errorContainer
                selected -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val contentColor = when {
                selected && destructive -> MaterialTheme.colorScheme.onErrorContainer
                selected -> MaterialTheme.colorScheme.onPrimary
                destructive -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurface
            }
            IconButton(
                onClick = onClick,
                modifier = modifier.semantics { this.selected = selected },
                enabled = enabled,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = container,
                    contentColor = contentColor
                )
            ) {
                content()
            }
        }

        UiSkin.LIQUID_GLASS -> {
            val shape: Shape = CircleShape
            val backdrop = LocalGlassBackdrop.current
            val backgroundBrush = glassTintBrush(selected = selected, destructive = destructive)
            val edgeBrush = glassEdgeBrush(selected = selected, destructive = destructive)
            val contentColor = when {
                selected -> MaterialTheme.colorScheme.onSurface
                destructive -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Box(
                modifier = modifier
                    .heightIn(min = 48.dp)
                    .alpha(if (enabled) 1f else 0.4f)
                    .shadow(
                        elevation = 8.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.34f),
                        spotColor = Color.Black.copy(alpha = 0.42f)
                    )
                    .clip(shape),
                contentAlignment = Alignment.Center
            ) {
                GlassBlurLayer(
                    backdrop = backdrop,
                    shape = shape,
                    blurRadius = 16.dp,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(backgroundBrush)
                        .background(glassGlossBrush())
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .border(width = 1.dp, brush = edgeBrush, shape = shape)
                )
                Box(
                    modifier = Modifier
                        .semantics { this.selected = selected }
                        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalContentColor provides contentColor) {
                        content()
                    }
                }
            }
        }
    }
}
