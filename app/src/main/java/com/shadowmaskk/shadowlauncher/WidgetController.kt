package com.shadowmaskk.shadowlauncher

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.roundToInt

/** One placed widget: Android's widget id plus the height we show it at. */
data class WidgetRef(val id: Int, val heightDp: Int)

val LocalWidgets = staticCompositionLocalOf<WidgetController> {
    error("WidgetController not provided")
}

/**
 * Adds widgets: allocate id -> bind (system asks the user once) -> optional config screen
 * -> [onAdded]. Lives in the Activity because the system results come back to it.
 */
class WidgetController(
    private val activity: ComponentActivity,
    private val onAdded: (id: Int, target: String, defaultHeightDp: Int) -> Unit,
) {
    val manager: AppWidgetManager by lazy { AppWidgetManager.getInstance(activity) }
    val host: AppWidgetHost by lazy { AppWidgetHost(activity, HOST_ID) }

    private class Pending(val id: Int, val info: AppWidgetProviderInfo, val target: String)

    private var pending: Pending? = null

    private val bindLauncher = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val p = pending
        if (p != null) {
            if (result.resultCode == Activity.RESULT_OK) configureOrFinish(p) else cancel(p)
        }
    }

    fun providers(): List<AppWidgetProviderInfo> =
        manager.installedProviders.filter {
            (it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != 0
        }

    /** [target] is "page" or "home". */
    fun add(info: AppWidgetProviderInfo, target: String) {
        val id = host.allocateAppWidgetId()
        val p = Pending(id, info, target)
        pending = p
        val allowed = try {
            manager.bindAppWidgetIdIfAllowed(id, info.provider)
        } catch (e: Exception) {
            false
        }
        if (allowed) {
            configureOrFinish(p)
        } else {
            // Ask the user once: "Allow ShadowLauncher to create this widget?"
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            try {
                bindLauncher.launch(intent)
            } catch (e: Exception) {
                cancel(p)
            }
        }
    }

    private fun configureOrFinish(p: Pending) {
        if (p.info.configure != null) {
            try {
                host.startAppWidgetConfigureActivityForResult(
                    activity, p.id, 0, REQ_CONFIGURE, null
                )
            } catch (e: Exception) {
                cancel(p)
            }
        } else {
            finish(p)
        }
    }

    /** Called from MainActivity.onActivityResult. */
    fun onActivityResult(requestCode: Int, resultCode: Int) {
        if (requestCode != REQ_CONFIGURE) return
        val p = pending ?: return
        if (resultCode == Activity.RESULT_OK) finish(p) else cancel(p)
    }

    private fun finish(p: Pending) {
        pending = null
        val density = activity.resources.displayMetrics.density
        val h = (p.info.minHeight / density).roundToInt().coerceIn(80, 320)
        onAdded(p.id, p.target, h)
    }

    private fun cancel(p: Pending) {
        try {
            host.deleteAppWidgetId(p.id)
        } catch (e: Exception) {
        }
        pending = null
    }

    companion object {
        const val HOST_ID = 1024
        private const val REQ_CONFIGURE = 4242
    }
}
