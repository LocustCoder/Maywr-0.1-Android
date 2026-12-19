package com.maywr.app.ui.skin

import androidx.annotation.StringRes
import androidx.compose.runtime.staticCompositionLocalOf
import com.maywr.app.R

/**
 * Стиль элементов интерфейса (UI-скин).
 * [storageKey] используется для сохранения выбора в DataStore.
 */
enum class UiSkin(
    val storageKey: String,
    @StringRes val titleRes: Int
) {
    /** Классические скруглённые поверхности Material 3. */
    MATERIAL3("material3", R.string.skin_material3),

    /** Полупрозрачные «стеклянные» панели с бликами (в духе iOS 26). */
    LIQUID_GLASS("liquid_glass", R.string.skin_liquid_glass);

    companion object {
        val Default: UiSkin = MATERIAL3

        /** Восстанавливает скин по ключу из хранилища; при неизвестном значении возвращает скин по умолчанию. */
        fun fromStorageKey(key: String?): UiSkin =
            entries.firstOrNull { it.storageKey == key } ?: Default
    }
}

/** Текущий скин, доступный компонентам интерфейса без явной передачи параметров. */
val LocalUiSkin = staticCompositionLocalOf { UiSkin.Default }
