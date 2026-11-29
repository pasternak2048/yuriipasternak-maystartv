package com.yp.maystar.tv

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException

internal class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val packages = LauncherPackages(application)
    private val store = LauncherStore(application)
    private val externalProvider: ExternalChannelProvider = SystemTvChannels(application)

    private val mutableState = MutableStateFlow(LauncherState())
    val state = mutableState.asStateFlow()

    private var inventoryReady = false
    private var configReady = false
    private var inventoryError = false
    private var configReadError = false
    private var configWriteError = false

    init {
        viewModelScope.launch {
            packages.changes().conflate().retryWhen { error, _ ->
                if (error !is SecurityException) return@retryWhen false
                onInventoryError(error)
                delay(RETRY_DELAY_MILLIS)
                true
            }.collect { refreshInventory() }
        }
        viewModelScope.launch {
            store.changes.retryWhen { error, _ ->
                if (error !is IOException) return@retryWhen false
                onConfigReadError(error)
                delay(RETRY_DELAY_MILLIS)
                true
            }.catch { error ->
                if (error !is JSONException) throw error
                onConfigReadError(error)
            }.collect { config ->
                configReady = true
                configReadError = false
                setState { it.copy(config = config) }
            }
        }
    }

    private var channelJob: kotlinx.coroutines.Job? = null

    fun refreshChannels() {
        if (channelJob?.isActive == true) return
        channelJob = viewModelScope.launch {
            setState { it.copy(channelsLoading = true) }
            try {
                val channels = withContext(Dispatchers.IO) { externalProvider.load() }
                setState { it.copy(externalChannels = channels) }
            } finally {
                setState { it.copy(channelsLoading = false) }
            }
        }
    }

    private suspend fun refreshInventory() {
        try {
            val apps = withContext(Dispatchers.IO) { packages.discover() }
            inventoryReady = true
            inventoryError = false
            setState { it.copy(apps = apps) }
        } catch (error: SecurityException) {
            onInventoryError(error)
        }
    }

    private fun onInventoryError(error: SecurityException) {
        Log.w(TAG, "Application discovery failed", error)
        inventoryReady = true
        inventoryError = true
        setState()
    }

    private fun onConfigReadError(error: Throwable) {
        Log.w(TAG, "Launcher configuration could not be read", error)
        configReady = true
        configReadError = true
        setState()
    }

    fun update(transform: (LauncherConfig) -> LauncherConfig) {
        if (!configReady || configReadError) return
        viewModelScope.launch {
            try {
                store.update(transform)
                configWriteError = false
            } catch (error: IOException) {
                Log.w(TAG, "Launcher configuration could not be saved", error)
                configWriteError = true
            } catch (error: JSONException) {
                onConfigReadError(error)
            }
            setState()
        }
    }


    private fun setState(transform: (LauncherState) -> LauncherState = { it }) {
        mutableState.update { previous ->
            transform(previous).copy(
                loading = !inventoryReady || !configReady,
                error = inventoryError || configReadError || configWriteError,
            )
        }
    }

    private companion object {
        const val TAG = "MaystarLauncher"
        const val RETRY_DELAY_MILLIS = 2_000L
    }
}
