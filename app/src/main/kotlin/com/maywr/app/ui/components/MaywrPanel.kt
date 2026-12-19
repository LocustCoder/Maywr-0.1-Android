package com.maywr.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.maywr.app.ui.skin.LocalUiSkin
import com.maywr.app.ui.skin.UiSkin

/**
 * Панель-контейнер, автоматически подстраивающаяся под текущий UI-скин.
 * - Material 3: тональная поверхность со скруглёнными углами и тонкой обводкой.
 * - Liquid Glass: стекло с реальным размытием фона под панелью, многослойной
 *   полупрозрачной подложкой, градиентной обводкой с бликом и мягкой тенью.
 */
@Composable
fun MaywrPanel(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    when (LocalUiSkin.current) {
        UiSkin.MATERIAL3 -> MaterialPanel(modifier, contentPadding, content)
        UiSkin.LIQUID_GLASS -> GlassPanel(modifier, contentPadding, content)
    }
}

@Composable
private fun MaterialPanel(
    modifier: Modifier,
    contentPadding: PaddingValues,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 1.dp,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        )
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
private fun GlassPanel(
    modifier: Modifier,
    contentPadding: PaddingValues,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape: Shape = GlassShape
    val backdrop = LocalGlassBackdrop.current
    Box(
        modifier = modifier
            // Мягкая глубина: тень под парящей стеклянной панелью
            .shadow(
                elevation = 18.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.42f),
                spotColor = Color.Black.copy(alpha = 0.50f)
            )
            .clip(shape)
    ) {
        // 1. Реальное динамическое размытие фона под панелью
        GlassBlurLayer(
            backdrop = backdrop,
            shape = shape,
            blurRadius = 26.dp,
            modifier = Modifier.matchParentSize()
        )
        // 2. Многослойная полупрозрачная подложка (градиент + лёгкая тонировка)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(glassTintBrush())
                .background(GlassBaseTint)
        )
        // 3. Мягкие рассеянные блики внутри стекла
        GlassHighlights(modifier = Modifier.matchParentSize())
        // 4. Верхний глянцевый блик
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(glassGlossBrush())
        )
        // 5. Тонкая градиентная обводка с эффектом блика по краям
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(width = 1.dp, brush = glassEdgeBrush(), shape = shape)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Мягкие размытые блики внутри стеклянной панели.
 * Слой размывается через [blur] и обрезается формой родителя,
 * поэтому блики выглядят как рассеянный свет внутри стекла.
 */
@Composable
internal fun GlassHighlights(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .blur(radius = 28.dp)
            .drawBehind {
                val base = size.minDimension
                // Верхний левый холодный блик
                drawCircle(
                    color = Color.White.copy(alpha = 0.16f),
                    radius = base * 0.42f,
                    center = Offset(size.width * 0.08f, size.height * 0.02f)
                )
                // Нижний правый тёплый отсвет в тон акценту
                drawCircle(
                    color = GlassAccent.copy(alpha = 0.18f),
                    radius = base * 0.50f,
                    center = Offset(size.width * 0.96f, size.height * 0.98f)
                )
            }
    )
}

internal val GlassShape: Shape = RoundedCornerShape(30.dp)

/** Едва заметная холодная тонировка, придающая стеклу глубину. */
private val GlassBaseTint: Brush = Brush.linearGradient(
    colors = listOf(
        Color(0xFF2C3A4C).copy(alpha = 0.20f),
        Color(0xFF121316).copy(alpha = 0.14f)
    )
)

private val GlassAccent = Color(0xFF8FA8C8)
