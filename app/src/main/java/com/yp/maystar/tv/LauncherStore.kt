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
        favorites = value.strings("favorites"),
        recent = value.strings("recent"),
        hiddenApps = value.strings("hiddenApps").toSet(),
        channels = value.readChannels(),
        rowOrder = if (value.has("rowOrder")) value.strings("rowOrder") else defaults.rowOrder,
        hiddenRows = value.strings("hiddenRows").toSet(),
        manualOrder = value.strings("manualOrder"),
        sort = SortMode.entries.find { it.name == value.optString("sort") } ?: defaults.sort,
        settings = LauncherSettings(
            clock = settings.optBoolean("clock", defaults.settings.clock),
            recents = settings.optBoolean("recents", defaults.settings.recents),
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

private fun JSONObject.readChannels(): List<Channel> {
    val array = optJSONArray("channels") ?: return emptyList()
    return (0 until array.length()).mapNotNull { index ->
        val channel = array.optJSONObject(index) ?: return@mapNotNull null
        val id = channel.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val name = channel.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
        Channel(id, name, channel.strings("apps"), channel.optBoolean("hidden"))
    }.distinctBy(Channel::id)
}

private fun encodeConfig(config: LauncherConfig): String = JSONObject().apply {
    put("favorites", JSONArray(config.favorites))
    put("recent", JSONArray(config.recent))
    put("hiddenApps", JSONArray(config.hiddenApps))
    put("channels", JSONArray(config.channels.map { channel ->
        JSONObject().apply {
            put("id", channel.id)
            put("name", channel.name)
            put("apps", JSONArray(channel.apps))
            put("hidden", channel.hidden)
        }
    }))
    put("rowOrder", JSONArray(config.rowOrder))
    put("hiddenRows", JSONArray(config.hiddenRows))
    put("manualOrder", JSONArray(config.manualOrder))
    put("sort", config.sort.name)
    put("settings", JSONObject().apply {
        put("clock", config.settings.clock)
        put("recents", config.settings.recents)
        put("cardSize", config.settings.cardSize)
        put("animation", config.settings.animation)
        put("ambient", config.settings.ambient)
    })
}.toString()
