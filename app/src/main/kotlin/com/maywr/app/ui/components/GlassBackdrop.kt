package com.maywr.app.ui.components

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maywr.app.ui.skin.LocalUiSkin
import com.maywr.app.ui.skin.UiSkin

/**
 * Состояние «подложки» для стеклянных панелей Liquid Glass.
 *
 * Экран записывает своё фоновое содержимое (холст, фон с пятнами) в [layer],
 * а плавающие панели и кнопки рисуют нужный фрагмент этого слоя с размытием
 * ([BlurEffect]) — так стекло по-настоящему размывает то, что находится под ним.
 */
@Stable
class GlassBackdropState internal constructor(internal val layer: GraphicsLayer) {

    /** Счётчик изменений фона: панели перерисовываются, когда он увеличивается. */
    var revision by mutableIntStateOf(0)

    /** Левый верхний угол источника фона в корневых координатах. */
    internal var originInRoot by mutableStateOf(Offset.Zero)

    /** Сообщает стеклянным элементам, что фон изменился и его нужно перерисовать. */
    fun invalidate() {
        revision++
    }
}

/** Текущая подложка для размытия; null, если экран её не предоставляет (например, диалоги). */
val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdropState?> { null }

@Composable
fun rememberGlassBackdropState(): GlassBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdropState(layer) }
}

/**
 * Помечает компонент как источник фона для Liquid Glass: его содержимое
 * записывается в графический слой и рисуется как обычно.
 */
fun Modifier.glassBackdropSource(state: GlassBackdropState): Modifier = this
    .onGloballyPositioned { coordinates -> state.originInRoot = coordinates.positionInRoot() }
    .drawWithContent {
        state.layer.record { this@drawWithContent.drawContent() }
        drawLayer(state.layer)
    }

/**
 * Слой реального размытия фона под стеклянным элементом.
 * На Android 12+ (API 31+) используется [BlurEffect]; на более старых версиях
 * слой пуст, и стекло остаётся полупрозрачным многослойным градиентом.
 */
@Composable
fun GlassBlurLayer(
    backdrop: GlassBackdropState?,
    shape: Shape,
    blurRadius: Dp,
    modifier: Modifier = Modifier
) {
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val radiusPx = with(LocalDensity.current) { blurRadius.toPx() }
    var positionInRoot by remember { mutableStateOf(Offset.Zero) }

    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .onGloballyPositioned { coordinates -> positionInRoot = coordinates.positionInRoot() }
            .clip(shape)
            .graphicsLayer {
                renderEffect = BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
            }
            .drawWithContent {
                // Чтение revision подписывает панель на перерисовку при изменении фона
                val revision = backdrop.revision
                if (revision >= 0) {
                    val offset = backdrop.originInRoot - positionInRoot
                    translate(left = offset.x, top = offset.y) {
                        drawLayer(backdrop.layer)
                    }
                }
            }
    )
}

/** Многослойная полупрозрачная подложка стекла: вертикальный градиент + мягкий акцент. */
fun glassTintBrush(
    selected: Boolean = false,
    destructive: Boolean = false,
    accent: Color = Color(0xFF8FA8C8)
): Brush {
    val error = Color(0xFFD99A94)
    val top: Color
    val middle: Color
    val bottom: Color
    when {
        selected && destructive -> {
            top = error.copy(alpha = 0.46f)
            middle = error.copy(alpha = 0.30f)
            bottom = error.copy(alpha = 0.22f)
        }

        selected -> {
            top = Color(0xFFA9C1E0).copy(alpha = 0.44f)
            middle = accent.copy(alpha = 0.30f)
            bottom = accent.copy(alpha = 0.20f)
        }

        else -> {
            top = Color.White.copy(alpha = 0.16f)
            middle = Color.White.copy(alpha = 0.07f)
            bottom = Color.White.copy(alpha = 0.045f)
        }
    }
    return Brush.verticalGradient(listOf(top, middle, bottom))
}

/** Тонкая градиентная обводка с бликом по верхнему краю. */
fun glassEdgeBrush(selected: Boolean = false, destructive: Boolean = false): Brush {
    val highlight = when {
        selected && destructive -> Color.White.copy(alpha = 0.52f)
        selected -> Color.White.copy(alpha = 0.66f)
        else -> Color.White.copy(alpha = 0.46f)
    }
    return Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to highlight,
            0.28f to Color.White.copy(alpha = 0.12f),
            0.62f to Color(0xFF8FA8C8).copy(alpha = 0.16f),
            1.0f to Color.White.copy(alpha = 0.30f)
        )
    )
}

/** Верхний мягкий блик-«глянец» стеклянной поверхности. */
fun glassGlossBrush(): Brush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to Color.White.copy(alpha = 0.14f),
        0.30f to Color.White.copy(alpha = 0.03f),
        0.62f to Color.Transparent
    )
)

/** Показывать ли эффекты Liquid Glass (текущий скин). */
@Composable
fun isLiquidGlass(): Boolean = LocalUiSkin.current == UiSkin.LIQUID_GLASS
