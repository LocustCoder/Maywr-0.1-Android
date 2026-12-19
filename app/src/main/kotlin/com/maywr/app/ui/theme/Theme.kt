package com.maywr.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.maywr.app.ui.skin.LocalUiSkin
import com.maywr.app.ui.skin.UiSkin

// Тёмная схема по умолчанию — основа UI-системы Maywr.
private val MaywrDarkColorScheme = darkColorScheme(
    primary = MaywrPrimary,
    onPrimary = MaywrOnPrimary,
    primaryContainer = MaywrPrimaryContainer,
    onPrimaryContainer = MaywrOnPrimaryContainer,
    secondary = MaywrSecondary,
    onSecondary = MaywrOnSecondary,
    secondaryContainer = MaywrSecondaryContainer,
    onSecondaryContainer = MaywrOnSecondaryContainer,
    background = MaywrBackground,
    onBackground = MaywrOnBackground,
    surface = MaywrSurface,
    onSurface = MaywrOnSurface,
    surfaceVariant = MaywrSurfaceVariant,
    onSurfaceVariant = MaywrOnSurfaceVariant,
    surfaceContainer = MaywrSurfaceContainer,
    surfaceContainerHigh = MaywrSurfaceContainerHigh,
    outline = MaywrOutline,
    outlineVariant = MaywrOutlineVariant,
    error = MaywrError,
    onError = MaywrOnError,
    errorContainer = MaywrErrorContainer,
    onErrorContainer = MaywrOnErrorContainer
)

/**
 * Корневая тема приложения.
 * [skin] задаёт стиль панелей и кнопок и пробрасывается вниз через [LocalUiSkin].
 */
@Composable
fun MaywrTheme(
    skin: UiSkin = UiSkin.Default,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalUiSkin provides skin) {
        MaterialTheme(
            colorScheme = MaywrDarkColorScheme,
            typography = MaywrTypography,
            content = content
        )
    }
}
