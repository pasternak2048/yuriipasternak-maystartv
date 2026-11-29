package com.yp.maystar.tv

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.SupplicantState
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.annotation.RequiresApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

internal object WifiStatus {
    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun names(context: Context): Flow<String?> = callbackFlow {
        if (!hasPermission(context)) {
            trySend(null)
            close()
            return@callbackFlow
        }

        var stopModernListener: (() -> Unit)? = null

        fun refresh() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                stopModernListener?.invoke()
                stopModernListener = null
                trySend(null)
                if (hasPermission(context) && locationEnabled(context)) {
                    stopModernListener = observeConnectedWifi(context) { trySend(it) }
                }
            } else {
                trySend(legacyWifiName(context))
            }
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = refresh()
        }
        val filter = IntentFilter(LocationManager.MODE_CHANGED_ACTION).apply {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
                addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        refresh()
        awaitClose {
            context.unregisterReceiver(receiver)
            stopModernListener?.invoke()
        }
    }.distinctUntilChanged()

    @RequiresApi(Build.VERSION_CODES.S)
    private fun observeConnectedWifi(context: Context, publish: (String?) -> Unit): (() -> Unit)? {
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return null
        val connectedNames = linkedMapOf<Network, String>()
        var active = true
        val callback = object : ConnectivityManager.NetworkCallback(
            ConnectivityManager.NetworkCallback.FLAG_INCLUDE_LOCATION_INFO,
        ) {
            private fun publishCurrent() {
                if (!hasPermission(context) || !locationEnabled(context)) connectedNames.clear()
                publish(connectedNames.values.firstOrNull())
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                if (!active) return
                val name = displayName((capabilities.transportInfo as? WifiInfo)?.ssid)
                if (name == null) connectedNames.remove(network) else connectedNames[network] = name
                publishCurrent()
            }

            override fun onLost(network: Network) {
                if (!active) return
                connectedNames.remove(network)
                publishCurrent()
            }
        }
        val request = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        val stop: () -> Unit = {
            active = false
            connectivity.unregisterNetworkCallback(callback)
        }
        return try {
            connectivity.registerNetworkCallback(request, callback, Handler(Looper.getMainLooper()))
            stop
        } catch (_: SecurityException) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun legacyWifiName(context: Context): String? {
        if (!hasPermission(context) || !locationEnabled(context)) return null
        return try {
            val wifi = context.getSystemService(WifiManager::class.java) ?: return null
            if (!wifi.isWifiEnabled) return null
            val connected = wifi.connectionInfo?.takeIf { it.supplicantState == SupplicantState.COMPLETED }
            displayName(connected?.ssid)
        } catch (_: SecurityException) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun locationEnabled(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            context.getSystemService(LocationManager::class.java)?.isLocationEnabled == true
        } else {
            Settings.Secure.getInt(context.contentResolver, Settings.Secure.LOCATION_MODE, 0) != 0
        }

    private fun displayName(raw: String?): String? =
        raw?.takeUnless { it == WifiManager.UNKNOWN_SSID }
            ?.removeSurrounding("\"")
            ?.takeIf { it.isNotBlank() }
}
