package com.yp.maystar.tv

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val homeRequest = mutableIntStateOf(0)
    private val wifiName = mutableStateOf<String?>(null)
    private val wifiRefresh = MutableStateFlow(0)
    private val channelPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        ViewModelProvider(this)[LauncherViewModel::class.java].refreshChannels()
    }
    private fun requestChannelAccess() {
        if (checkSelfPermission(TV_LISTINGS_PERMISSION) == PackageManager.PERMISSION_GRANTED) {
            ViewModelProvider(this)[LauncherViewModel::class.java].refreshChannels()
        } else channelPermission.launch(TV_LISTINGS_PERMISSION)
    }

    private val wifiPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        wifiRefresh.update { it + 1 }
    }


    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeRequest.intValue++
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val model = ViewModelProvider(this)[LauncherViewModel::class.java]
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                model.refreshChannels()
                try {
                    wifiRefresh.collectLatest {
                        wifiName.value = null
                        WifiStatus.names(applicationContext).collect { name -> wifiName.value = name }
                    }
                } finally {
                    wifiName.value = null
                }
            }
        }
        setContent {
            val snapshot = model.state.collectAsStateWithLifecycle()
            LauncherScreen(
                state = snapshot.value,
                update = model::update,
                launch = { app ->
                    LauncherPackages.launch(this, app)
                },
                appInfo = { app -> LauncherPackages.appInfo(this, app) },
                uninstall = { app -> LauncherPackages.uninstall(this, app) },
                systemSettings = { LauncherPackages.systemSettings(this) },
                systemAccount = { LauncherPackages.systemAccount(this) },
                wifiName = wifiName.value,
                requestWifiName = ::requestWifiName,
                homeRequest = homeRequest.intValue,
                refreshChannels = model::refreshChannels,
                requestChannelAccess = ::requestChannelAccess,
            )
        }
    }

    private fun requestWifiName() {
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI)) return
        if (WifiStatus.hasPermission(this)) {
            wifiRefresh.update { it + 1 }
        } else {
            wifiPermission.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
    }
}
