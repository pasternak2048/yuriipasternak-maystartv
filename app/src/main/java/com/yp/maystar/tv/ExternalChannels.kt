package com.yp.maystar.tv

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.media.tv.TvContract
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ExternalProgram(val id: String, val title: String, val actionUri: String, val artworkUri: String? = null, val thumbnailUri: String? = null, val aspectRatio: Int? = null, val contentId: String? = null)
data class ExternalChannel(val id: String, val name: String, val programs: List<ExternalProgram>, val sourcePackage: String)
sealed interface ExternalChannelResult {
    data object Unavailable : ExternalChannelResult
    data class Failed(val reason: String) : ExternalChannelResult
    data class Available(val channels: List<ExternalChannel>) : ExternalChannelResult
}
internal fun interface ExternalChannelProvider { suspend fun load(): ExternalChannelResult }

internal const val TV_LISTINGS_PERMISSION = "android.permission.READ_TV_LISTINGS"

internal class SystemTvChannels(private val context: Context) : ExternalChannelProvider {
    override suspend fun load(): ExternalChannelResult = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < 26) return@withContext ExternalChannelResult.Failed("api")
        if (context.checkSelfPermission(TV_LISTINGS_PERMISSION) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            return@withContext ExternalChannelResult.Failed("permission")
        try {
            val resolver = context.contentResolver
            val channels = mutableListOf<ExternalChannel>()
            val cursor = resolver.query(TvContract.Channels.CONTENT_URI,
                arrayOf("_id", "package_name", "display_name", "type"), null, null, null)
                ?: return@withContext ExternalChannelResult.Failed("provider")
            cursor.use {
                while (it.moveToNext()) {
                    val id = it.getLong(0)
                    val pkg = it.getString(1) ?: continue
                    val title = it.getString(2) ?: continue
                    if (it.getString(3) != "TYPE_PREVIEW") continue
                    val programs = readPrograms(TvContract.buildPreviewProgramsUriForChannel(id))
                    channels += ExternalChannel("$pkg:$id", title, programs, pkg)
                }
            }
            val watch = readWatchNext()
            ExternalChannelResult.Available(channels + watch)
        } catch (_: SecurityException) { ExternalChannelResult.Failed("permission") }
          catch (_: IllegalArgumentException) { ExternalChannelResult.Failed("query") }
          catch (_: IllegalStateException) { ExternalChannelResult.Failed("query") }
    }

    private fun readPrograms(uri: Uri): List<ExternalProgram> {
        val result = mutableListOf<ExternalProgram>()
        context.contentResolver.query(uri, null, null, null, null)?.use {
            while (it.moveToNext()) {
                val title = it.optionalText("title") ?: continue
                val action = it.optionalText("intent_uri") ?: continue
                result += ExternalProgram(it.optionalText("_id") ?: continue, title, action, it.optionalText("poster_art_uri"), it.optionalText("thumbnail_uri"), it.optionalText("thumbnail_aspect_ratio")?.toIntOrNull() ?: it.optionalText("poster_art_aspect_ratio")?.toIntOrNull(), it.optionalText("content_id"))
            }
        }
        return result
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun readWatchNext(): List<ExternalChannel> = try {
        val groups = linkedMapOf<String, MutableList<ExternalProgram>>()
        context.contentResolver.query(TvContract.WatchNextPrograms.CONTENT_URI,
            null, null, null, null)?.use {
            while (it.moveToNext()) {
                val title = it.optionalText("title") ?: continue
                val action = it.optionalText("intent_uri") ?: continue
                val pkg = it.optionalText("package_name") ?: continue
                groups.getOrPut(pkg) { mutableListOf() }.add(ExternalProgram(it.optionalText("_id") ?: continue, title, action, it.optionalText("poster_art_uri"), it.optionalText("thumbnail_uri"), it.optionalText("thumbnail_aspect_ratio")?.toIntOrNull() ?: it.optionalText("poster_art_aspect_ratio")?.toIntOrNull(), it.optionalText("content_id")))
            }
        }
        groups.map { (pkg, programs) -> ExternalChannel("watch-next:$pkg", pkg, programs, pkg) }
    } catch (_: SecurityException) { emptyList() } catch (_: IllegalArgumentException) { emptyList() }
}

internal fun openExternalProgram(context: Context, channel: ExternalChannel, program: ExternalProgram): Boolean =
    try {
        val intent = Intent.parseUri(program.actionUri, Intent.URI_INTENT_SCHEME).apply {
            component = null
            selector = null
            setPackage(channel.sourcePackage)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) { false }

private fun android.database.Cursor.optionalText(name: String): String? = getColumnIndex(name).takeIf { it >= 0 && !isNull(it) }?.let { getString(it) }
