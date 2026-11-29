package com.yp.maystar.tv

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.text.Collator
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal class LauncherPackages(private val context: Context) {
    private val packages = context.packageManager

    fun changes(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(Unit)
            }
        }
        val packageChanges = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        val inventoryChanges = IntentFilter().apply {
            addAction(Intent.ACTION_EXTERNAL_APPLICATIONS_AVAILABLE)
            addAction(Intent.ACTION_EXTERNAL_APPLICATIONS_UNAVAILABLE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                addAction(Intent.ACTION_PACKAGES_SUSPENDED)
                addAction(Intent.ACTION_PACKAGES_UNSUSPENDED)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, packageChanges, Context.RECEIVER_NOT_EXPORTED)
            context.registerReceiver(receiver, inventoryChanges, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, packageChanges)
            context.registerReceiver(receiver, inventoryChanges)
        }
        trySend(Unit)
        awaitClose { context.unregisterReceiver(receiver) }
    }

    fun discover(): List<LauncherApp> {
        val candidates = listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
            .flatMap { category -> activities(category).map { it to category } }
            .filter { (entry, _) -> isAvailable(entry) }
            .groupBy { (entry, _) -> entry.activityInfo.packageName }
        val collator = Collator.getInstance()
        return candidates.map { (packageName, entries) ->
            val preferred = entries.first().first.activityInfo
            val banner = optionalAsset { preferred.loadBanner(packages) }
            val icon = optionalAsset { preferred.loadIcon(packages) }
            val label = optionalAsset { preferred.loadLabel(packages).toString() }
                ?.takeIf { it.isNotBlank() } ?: packageName
            val targets = entries.distinctBy { (entry, _) -> entry.activityInfo.name }
                .map { (entry, category) ->
                    Intent(Intent.ACTION_MAIN)
                        .addCategory(category)
                        .setComponent(ComponentName(packageName, entry.activityInfo.name))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
            LauncherApp(
                packageName, label, banner, icon, targets,
                canUninstall = preferred.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM == 0,
            )
        }.sortedWith { first, second ->
            collator.compare(first.label, second.label).takeIf { it != 0 }
                ?: first.packageName.compareTo(second.packageName)
        }
    }

    @Suppress("DEPRECATION")
    private fun activities(category: String): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
        return packages.queryIntentActivities(intent, 0)
    }

    private fun isAvailable(entry: ResolveInfo): Boolean {
        val info = entry.activityInfo ?: return false
        val app = info.applicationInfo
        return info.packageName != context.packageName &&
            info.exported && info.enabled && app.enabled &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.N ||
                app.flags and ApplicationInfo.FLAG_SUSPENDED == 0) &&
            (info.permission == null ||
                context.checkSelfPermission(info.permission) == PackageManager.PERMISSION_GRANTED)
    }

    // An update or removal can race with loading resources from the package snapshot.
    private inline fun <T> optionalAsset(load: () -> T): T? = try {
        load()
    } catch (_: RuntimeException) {
        null
    }

    companion object {
        fun launch(context: Context, app: LauncherApp): Boolean =
            app.launchTargets.any { context.tryStart(it) }

        fun appInfo(context: Context, app: LauncherApp): Boolean = context.tryStart(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", app.packageName, null)),
        )

        fun uninstall(context: Context, app: LauncherApp): Boolean = context.tryStart(
            Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null)),
        )

        fun systemSettings(context: Context): Boolean =
            context.tryStart(Intent(Settings.ACTION_SETTINGS))

        fun systemAccount(context: Context): Boolean =
            context.tryStart(Intent(Settings.ACTION_SYNC_SETTINGS)) || systemSettings(context)

        private fun Context.tryStart(intent: Intent): Boolean = try {
            startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
