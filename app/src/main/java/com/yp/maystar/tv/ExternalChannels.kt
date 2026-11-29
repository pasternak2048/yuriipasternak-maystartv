package com.yp.maystar.tv

/**
 * External catalog rows belong to their source. The launcher never writes them
 * into the user's editable application groups.
 */
data class ExternalProgram(val id: String, val title: String, val actionUri: String)
data class ExternalChannel(val id: String, val name: String, val programs: List<ExternalProgram>)

sealed interface ExternalChannelResult {
    data object Unavailable : ExternalChannelResult
    data class Available(val channels: List<ExternalChannel>) : ExternalChannelResult
}

internal fun interface ExternalChannelProvider {
    suspend fun load(): ExternalChannelResult
}

/**
 * Normal HOME candidates have no guaranteed cross-package access to preview rows
 * or Watch Next. Maystar publishes no rows of its own and requests no EPG access.
 */
internal object SystemTvChannels : ExternalChannelProvider {
    override suspend fun load() = ExternalChannelResult.Unavailable
}
