package com.shadowmaskk.shadowlauncher

import android.text.format.DateFormat
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs

@Composable
fun HomeScreen(vm: LauncherViewModel) {
    val density = LocalDensity.current
    val threshold = with(density) { 90.dp.toPx() }
    var menuOpen by remember { mutableStateOf(false) }
    val overlayOpen =
        vm.drawerOpen || vm.settingsOpen || vm.widgetsOpen || vm.notificationsOpen
    val quick = vm.quickApps

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(vm, overlayOpen) {
                if (overlayOpen) return@pointerInput
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = { dx = 0f; dy = 0f },
                    onDragCancel = { dx = 0f; dy = 0f },
                    onDragEnd = {
                        if (abs(dy) > abs(dx)) {
                            if (dy < -threshold) vm.openDrawer()
                        } else if (dx > threshold) {
                            vm.swipeRight()
                        } else if (dx < -threshold) {
                            vm.swipeLeft()
                        }
                    },
                    onDrag = { _, amount ->
                        dx += amount.x
                        dy += amount.y
                    },
                )
            }
            .pointerInput(overlayOpen) {
                if (overlayOpen) return@pointerInput
                detectTapGestures(onLongPress = { menuOpen = true })
            }
    ) {
        if (vm.showClock) {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ClockBlock()
            }
        }

        // One widget on the home screen (add it in Settings > Home widget)
        vm.homeWidget?.let { ref ->
            WidgetHostView(
                ref,
                Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            )
        }

        if (quick.isEmpty()) {
            Text(
                "Swipe up for all apps\nLong-press an app to add it here",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 96.dp),
            )
        } else if (vm.layout == "circle") {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 72.dp)
            ) {
                QuickCircle(vm, quick)
            }
        } else {
            Column(
                Modifier
                    .align(Alignment.CenterEnd)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(end = 14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                quick.forEach { app ->
                    AppIcon(app, vm.iconDp, onClick = { vm.launch(app) }) { close ->
                        QuickMenu(vm, app, close)
                    }
                }
            }
        }

        Box(Modifier.align(Alignment.Center)) {
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Settings") },
                    onClick = { menuOpen = false; vm.openSettings() },
                )
                DropdownMenuItem(
                    text = { Text("All apps") },
                    onClick = { menuOpen = false; vm.openDrawer() },
                )
                DropdownMenuItem(
                    text = { Text("Widgets") },
                    onClick = { menuOpen = false; vm.openWidgets() },
                )
                DropdownMenuItem(
                    text = { Text("Notifications") },
                    onClick = { menuOpen = false; vm.openNotifications() },
                )
            }
        }
    }
}

@Composable
private fun QuickMenu(vm: LauncherViewModel, app: AppInfo, close: () -> Unit) {
    DropdownMenuItem(
        text = { Text("Remove from home") },
        onClick = { vm.toggleQuick(app.key); close() },
    )
    DropdownMenuItem(
        text = { Text("App info") },
        onClick = { vm.appInfo(app); close() },
    )
    DropdownMenuItem(
        text = { Text("Uninstall") },
        onClick = { vm.uninstall(app); close() },
    )
}

@Composable
private fun QuickCircle(vm: LauncherViewModel, apps: List<AppInfo>) {
    val iconDp = vm.iconDp
    val spacing = iconDp * 1.2f
    val pts = remember(apps.size, iconDp) {
        hexSpiral(apps.size).map { (q, r) ->
            Pair(spacing * (q + r / 2f), spacing * 0.866f * r)
        }
    }
    val minX = pts.minOf { it.first }
    val maxX = pts.maxOf { it.first }
    val minY = pts.minOf { it.second }
    val maxY = pts.maxOf { it.second }

    Box(Modifier.size((maxX - minX + iconDp).dp, (maxY - minY + iconDp).dp)) {
        apps.forEachIndexed { i, app ->
            AppIcon(
                app,
                iconDp,
                onClick = { vm.launch(app) },
                modifier = Modifier.offset((pts[i].first - minX).dp, (pts[i].second - minY).dp),
            ) { close -> QuickMenu(vm, app, close) }
        }
    }
}

@Composable
private fun ClockBlock() {
    val ctx = LocalContext.current
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(60_000L - (System.currentTimeMillis() % 60_000L) + 50L)
        }
    }
    val pattern = if (DateFormat.is24HourFormat(ctx)) "HH:mm" else "h:mm"
    Text(
        now.format(DateTimeFormatter.ofPattern(pattern)),
        fontSize = 64.sp,
        fontWeight = FontWeight.Light,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
        now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
        fontSize = 16.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
