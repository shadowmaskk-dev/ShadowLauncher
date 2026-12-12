package com.shadowmaskk.shadowlauncher

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

@Composable
fun LauncherRoot(vm: LauncherViewModel) {
    StatusBarEffect(vm.showStatusBar)
    BackHandler(
        enabled = vm.settingsOpen || vm.notificationsOpen || vm.widgetsOpen || vm.drawerOpen
    ) { vm.back() }

    Box(Modifier.fillMaxSize()) {
        HomeScreen(vm)
        AnimatedVisibility(
            visible = vm.drawerOpen,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(90)),
        ) {
            DrawerScreen(vm)
        }
        AnimatedVisibility(
            visible = vm.widgetsOpen,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(90)),
        ) {
            WidgetsScreen(vm)
        }
        AnimatedVisibility(
            visible = vm.notificationsOpen,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(90)),
        ) {
            NotificationsScreen(vm)
        }
        AnimatedVisibility(
            visible = vm.settingsOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            SettingsScreen(vm)
        }
    }
}

@Composable
private fun StatusBarEffect(show: Boolean) {
    val view = LocalView.current
    LaunchedEffect(show) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (show) {
            controller.show(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.statusBars())
        }
    }
}
