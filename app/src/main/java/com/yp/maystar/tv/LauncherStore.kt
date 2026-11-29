package com.yp.maystar.tv

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.launcherData by preferencesDataStore(name = "launcher")
private val configKey = stringPreferencesKey("config_v1")

internal class LauncherStore(context: Context) {
    private val data = context.launcherData

    val changes = data.data.map { values -> decodeConfig(values[configKey]) }

    suspend fun update(transform: (LauncherConfig) -> LauncherConfig) {
        data.edit { values ->
            val previous = decodeConfig(values[configKey])
            val next = transform(previous)
            if (next != previous) values[configKey] = encodeConfig(next)
        }
    }
}

private fun decodeConfig(raw: String?): LauncherConfig {
    val defaults = LauncherConfig()
    if (raw == null) return defaults
    val value = JSONObject(raw)
    val settings = value.optJSONObject("settings") ?: JSONObject()
    return LauncherConfig(
        hiddenApps = value.strings("hiddenApps").toSet(),
        contentOrder = value.strings("contentOrder"),
        manualOrder = value.strings("manualOrder"),
        sort = SortMode.entries.find { it.name == value.optString("sort") } ?: defaults.sort,
        settings = LauncherSettings(
            clock = settings.optBoolean("clock", defaults.settings.clock),
            grid = settings.optBoolean("grid", defaults.settings.grid),
            cardSize = settings.optInt("cardSize", defaults.settings.cardSize).coerceIn(0, 2),
            animation = settings.optInt("animation", defaults.settings.animation).coerceIn(0, 2),
            ambient = settings.optInt("ambient", defaults.settings.ambient).coerceIn(0, 3),
        ),
    )
}

private fun JSONObject.strings(key: String): List<String> {
    val array = optJSONArray(key) ?: return emptyList()
    return (0 until array.length()).mapNotNull { index ->
        (array.opt(index) as? String)?.takeIf { it.isNotBlank() }
    }.distinct()
}

private fun encodeConfig(config: LauncherConfig): String = JSONObject().apply {
    put("hiddenApps", JSONArray(config.hiddenApps))
    put("contentOrder", JSONArray(config.contentOrder))
    put("manualOrder", JSONArray(config.manualOrder))
    put("sort", config.sort.name)
    put("settings", JSONObject().apply {
        put("clock", config.settings.clock)
        put("grid", config.settings.grid)
        put("cardSize", config.settings.cardSize)
        put("animation", config.settings.animation)
        put("ambient", config.settings.ambient)
    })
}.toString()
