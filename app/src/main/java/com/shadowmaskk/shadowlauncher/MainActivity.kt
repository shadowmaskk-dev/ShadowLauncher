package com.shadowmaskk.shadowlauncher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider

class MainActivity : ComponentActivity() {

    private val vm: LauncherViewModel by viewModels()

    private val widgets = WidgetController(this) { id, target, h ->
        vm.onWidgetAdded(id, target, h)
    }

    override fun onStart() {
        super.onStart()
        try {
            widgets.host.startListening()
        } catch (e: Exception) {
        }
    }

    override fun onStop() {
        super.onStop()
        try {
            widgets.host.stopListening()
        } catch (e: Exception) {
        }
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        widgets.onActivityResult(requestCode, resultCode)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            CompositionLocalProvider(LocalWidgets provides widgets) {
                ShadowTheme {
                    LauncherRoot(vm)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home button pressed while we are already the foreground launcher
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            vm.onHomePressed()
        }
    }
}
