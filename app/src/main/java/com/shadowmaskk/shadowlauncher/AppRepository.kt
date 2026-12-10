package com.shadowmaskk.shadowlauncher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.widget.Toast
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext

data class AppInfo(
    val key: String,
    val label: String,
    val pkg: String,
    val component: ComponentName,
    val icon: ImageBitmap,
)

class AppRepository(private val ctx: Context) {

    private val launcherApps =
        ctx.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val user: UserHandle = Process.myUserHandle()
    private var callback: LauncherApps.Callback? = null

    suspend fun load(): List<AppInfo> = withContext(Dispatchers.Default) {
        val px = 192
        // Decode icons in parallel chunks instead of one by one
        launcherApps.getActivityList(null, user)
            .chunked(12)
            .map { chunk ->
                async {
                    chunk.mapNotNull { info ->
                        try {
                            val cn = info.componentName
                            AppInfo(
                                key = cn.flattenToString(),
                                label = info.label.toString(),
                                pkg = cn.packageName,
                                component = cn,
                                icon = info.getBadgedIcon(0).toBitmap(px, px).asImageBitmap(),
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }
                }
            }
            .awaitAll()
            .flatten()
            .sortedBy { it.label.lowercase() }
    }

    fun register(onChange: () -> Unit) {
        val cb = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String?, user: UserHandle?) = onChange()
            override fun onPackageAdded(packageName: String?, user: UserHandle?) = onChange()
            override fun onPackageChanged(packageName: String?, user: UserHandle?) = onChange()
            override fun onPackagesAvailable(
                packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean
            ) = onChange()

            override fun onPackagesUnavailable(
                packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean
            ) = onChange()
        }
        launcherApps.registerCallback(cb, Handler(Looper.getMainLooper()))
        callback = cb
    }

    fun unregister() {
        callback?.let { launcherApps.unregisterCallback(it) }
        callback = null
    }

    fun launch(app: AppInfo) {
        try {
            launcherApps.startMainActivity(app.component, user, null, null)
        } catch (e: Exception) {
            Toast.makeText(ctx, "Can't open ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }

    fun appInfo(app: AppInfo) {
        try {
            launcherApps.startAppDetailsActivity(app.component, user, null, null)
        } catch (e: Exception) {
            Toast.makeText(ctx, "Can't open app info", Toast.LENGTH_SHORT).show()
        }
    }

    fun uninstall(app: AppInfo) {
        try {
            val i = Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.pkg}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
        } catch (e: Exception) {
            Toast.makeText(ctx, "Can't uninstall ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }
}
