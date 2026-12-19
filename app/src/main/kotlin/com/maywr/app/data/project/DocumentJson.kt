package com.maywr.app.data.project

import com.maywr.app.domain.model.CanvasMode
import com.maywr.app.domain.model.Document
import com.maywr.app.domain.model.FontFamilyOption
import com.maywr.app.domain.model.Layer
import com.maywr.app.domain.model.LayerType
import org.json.JSONArray
import org.json.JSONObject

/**
 * Сериализация документа в JSON и обратно средствами штатного org.json
 * (без подключения дополнительных библиотек).
 * Новые поля читаются через opt-методы, поэтому старые файлы проектов открываются без потерь.
 */
object DocumentJson {

    private const val SCHEMA_VERSION = 2

    fun encode(document: Document): String {
        val root = JSONObject()
        root.put("version", SCHEMA_VERSION)
        root.put("id", document.id)
        root.put("name", document.name)
        root.put("mode", document.mode.name)
        root.put("frameWidth", document.frameWidth.toDouble())
        root.put("frameHeight", document.frameHeight.toDouble())
        root.put("backgroundColor", document.backgroundColor)
        root.put("backgroundGradientColor", document.backgroundGradientColor)
        root.put("backgroundGradientEnabled", document.backgroundGradientEnabled)
        root.put("backgroundGradientAngle", document.backgroundGradientAngle.toDouble())
        root.put("createdAt", document.createdAt)
        root.put("updatedAt", document.updatedAt)

        val layers = JSONArray()
        document.layers.forEach { layer -> layers.put(encodeLayer(layer)) }
        root.put("layers", layers)

        return root.toString()
    }

    /** Возвращает null, если JSON повреждён или не содержит обязательных полей. */
    fun decode(json: String): Document? = runCatching {
        val root = JSONObject(json)
        val layersArray = root.optJSONArray("layers") ?: JSONArray()
        val layers = buildList {
            for (index in 0 until layersArray.length()) {
                val item = layersArray.optJSONObject(index) ?: continue
                add(decodeLayer(item))
            }
        }
        Document(
            id = root.getString("id"),
            name = root.optString("name", "Без названия"),
            mode = enumValueOrDefault(root.optString("mode"), CanvasMode.INFINITE),
            frameWidth = root.optDouble("frameWidth", 1080.0).toFloat(),
            frameHeight = root.optDouble("frameHeight", 1080.0).toFloat(),
            backgroundColor = root.optLong("backgroundColor", 0xFF1B1D21),
            backgroundGradientColor = root.optLong("backgroundGradientColor", 0xFF2A3340),
            backgroundGradientEnabled = root.optBoolean("backgroundGradientEnabled", false),
            backgroundGradientAngle = root.optDouble("backgroundGradientAngle", 135.0).toFloat(),
            layers = layers,
            createdAt = root.optLong("createdAt", 0L),
            updatedAt = root.optLong("updatedAt", 0L)
        )
    }.getOrNull()

    private fun encodeLayer(layer: Layer): JSONObject = JSONObject().apply {
        put("id", layer.id)
        put("type", layer.type.name)
        put("name", layer.name)
        put("centerX", layer.centerX.toDouble())
        put("centerY", layer.centerY.toDouble())
        put("width", layer.width.toDouble())
        put("height", layer.height.toDouble())
        put("rotation", layer.rotation.toDouble())
        put("fillColor", layer.fillColor)
        put("strokeColor", layer.strokeColor)
        put("strokeWidth", layer.strokeWidth.toDouble())
        put("cornerRadius", layer.cornerRadius.toDouble())
        put("opacity", layer.opacity.toDouble())
        put("visible", layer.visible)
        put("locked", layer.locked)
        layer.imageUri?.let { put("imageUri", it) }
        put("text", layer.text)
        put("fontFamily", layer.fontFamily.storageKey)
        put("fontSize", layer.fontSize.toDouble())
        put("fontWeight", layer.fontWeight)
        put("italic", layer.italic)
        put("textColor", layer.textColor)
        put("checked", layer.checked)
        put("sliderFraction", layer.sliderFraction.toDouble())
        put("scrollFraction", layer.scrollFraction.toDouble())
    }

    private fun decodeLayer(json: JSONObject): Layer = Layer(
        id = json.getString("id"),
        type = enumValueOrDefault(json.optString("type"), LayerType.RECTANGLE),
        name = json.optString("name", "Слой"),
        centerX = json.optDouble("centerX", 0.0).toFloat(),
        centerY = json.optDouble("centerY", 0.0).toFloat(),
        width = json.optDouble("width", 100.0).toFloat(),
        height = json.optDouble("height", 100.0).toFloat(),
        rotation = json.optDouble("rotation", 0.0).toFloat(),
        fillColor = json.optLong("fillColor", 0xFF8FA8C8),
        strokeColor = json.optLong("strokeColor", 0xFFE4E6EA),
        strokeWidth = json.optDouble("strokeWidth", 0.0).toFloat(),
        cornerRadius = json.optDouble("cornerRadius", 0.0).toFloat(),
        opacity = json.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
        visible = json.optBoolean("visible", true),
        locked = json.optBoolean("locked", false),
        imageUri = if (json.has("imageUri") && !json.isNull("imageUri")) json.getString("imageUri") else null,
        text = json.optString("text", ""),
        fontFamily = FontFamilyOption.fromKey(
            if (json.has("fontFamily")) json.optString("fontFamily") else null
        ),
        fontSize = json.optDouble("fontSize", 32.0).toFloat(),
        fontWeight = json.optInt("fontWeight", 400),
        italic = json.optBoolean("italic", false),
        textColor = json.optLong("textColor", 0xFFE4E6EA),
        checked = json.optBoolean("checked", true),
        sliderFraction = json.optDouble("sliderFraction", 0.5).toFloat().coerceIn(0f, 1f),
        scrollFraction = json.optDouble("scrollFraction", 0.2).toFloat().coerceIn(0f, 1f)
    )

    private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default
}
