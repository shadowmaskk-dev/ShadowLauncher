package com.shadowmaskk.shadowlauncher

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(vm: LauncherViewModel) {
    val ctx = LocalContext.current
    var picking by remember { mutableStateOf<String?>(null) }
    var pickHome by remember { mutableStateOf(false) }
    val widgets = LocalWidgets.current

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                SettingRow(
                    Icons.Default.Menu, "Quick Apps layout",
                    if (vm.layout == "circle") "Circle" else "Column",
                    onClick = { vm.toggleLayout() },
                )
                SettingRow(
                    Icons.Default.Menu, "Drawer layout",
                    if (vm.drawerLayout == "arch") "Arch" else "List",
                    onClick = { vm.toggleDrawerLayout() },
                )
                SettingRow(
                    Icons.Default.Refresh, "Arch rotation speed", "Swipe sensitivity of the arch",
                    trailing = {
                        TextButton(onClick = { vm.changeDrawerSpeed(vm.drawerSpeed - 0.25f) }) {
                            Text("-", fontSize = 22.sp)
                        }
                        Text("${(vm.drawerSpeed * 100).roundToInt() / 100f}x")
                        TextButton(onClick = { vm.changeDrawerSpeed(vm.drawerSpeed + 0.25f) }) {
                            Text("+", fontSize = 22.sp)
                        }
                    },
                )
                SettingRow(
                    Icons.Default.Search, "Icon size", "App icon size on home",
                    trailing = {
                        TextButton(onClick = { vm.changeIconDp(vm.iconDp - 4) }) { Text("-", fontSize = 22.sp) }
                        Text("${vm.iconDp} dp")
                        TextButton(onClick = { vm.changeIconDp(vm.iconDp + 4) }) { Text("+", fontSize = 22.sp) }
                    },
                )
                SettingRow(
                    Icons.AutoMirrored.Filled.ArrowBack, "Left swipe action",
                    vm.labelFor(vm.swipeLeftKey) ?: "Widgets page (default)",
                    onClick = { picking = "left" },
                )
                SettingRow(
                    Icons.AutoMirrored.Filled.ArrowForward, "Right swipe action",
                    vm.labelFor(vm.swipeRightKey) ?: "Not set",
                    onClick = { picking = "right" },
                )
                SettingRow(
                    Icons.Default.Menu, "Widgets page", "Open your widgets",
                    onClick = { vm.openWidgets() },
                )
                SettingRow(
                    Icons.Default.Info, "Notifications page", "See and dismiss notifications",
                    onClick = { vm.openNotifications() },
                )
                SettingRow(
                    Icons.Default.Home, "Home widget",
                    vm.homeWidget?.let { ref ->
                        widgets.manager.getAppWidgetInfo(ref.id)?.loadLabel(ctx.packageManager)
                    } ?: "None",
                    onClick = { pickHome = true },
                    trailing = {
                        val ref = vm.homeWidget
                        if (ref != null) {
                            TextButton(onClick = { vm.resizeHomeWidget(-20) }) {
                                Text("-", fontSize = 22.sp)
                            }
                            Text("${ref.heightDp} dp")
                            TextButton(onClick = { vm.resizeHomeWidget(20) }) {
                                Text("+", fontSize = 22.sp)
                            }
                        }
                    },
                )
                SettingRow(
                    Icons.Default.Info, "Status bar", "Show/Hide status bar",
                    onClick = { vm.changeShowStatusBar(!vm.showStatusBar) },
                    trailing = {
                        Switch(checked = vm.showStatusBar, onCheckedChange = { vm.changeShowStatusBar(it) })
                    },
                )
                SettingRow(
                    Icons.Default.DateRange, "Clock and date", "Show on home screen",
                    onClick = { vm.changeShowClock(!vm.showClock) },
                    trailing = {
                        Switch(checked = vm.showClock, onCheckedChange = { vm.changeShowClock(it) })
                    },
                )
                SettingRow(
                    Icons.Default.Star, "Wallpaper", "Change wallpaper",
                    onClick = {
                        ctx.startActivity(
                            Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Wallpaper")
                        )
                    },
                )
                SettingRow(
                    Icons.Default.Home, "Default launcher", "Choose your Home app",
                    onClick = { ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) },
                )
                SettingRow(
                    Icons.Default.Refresh, "Refresh app icons", null,
                    onClick = { vm.reload() },
                )
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { vm.back() }
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                Spacer(Modifier.width(26.dp))
                Text("Settings", fontSize = 24.sp)
            }
        }
    }

    when (picking) {
        "left" -> AppPicker(
            vm, "Left swipe action", "Widgets page (default)",
            onPick = { vm.setSwipeLeft(it); picking = null },
            onDismiss = { picking = null },
        )
        "right" -> AppPicker(
            vm, "Right swipe action", "None",
            onPick = { vm.setSwipeRight(it); picking = null },
            onDismiss = { picking = null },
        )
    }

    if (pickHome) {
        WidgetPicker(
            onPick = { info ->
                pickHome = false
                widgets.add(info, "home")
            },
            onNone = { pickHome = false; vm.removeHomeWidget() },
            onDismiss = { pickHome = false },
        )
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(26.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 18.sp)
            if (subtitle != null) {
                Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
private fun AppPicker(
    vm: LauncherViewModel,
    title: String,
    noneLabel: String,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text(title) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                item {
                    Text(
                        noneLabel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(null) }
                            .padding(vertical = 12.dp),
                    )
                }
                item {
                    Text(
                        "Notifications page",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(LauncherViewModel.SPECIAL_NOTIFICATIONS) }
                            .padding(vertical = 12.dp),
                    )
                }
                items(vm.apps, key = { it.key }) { app ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(app.key) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(app.icon, contentDescription = null, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(14.dp))
                        Text(app.label)
                    }
                }
            }
        },
    )
}
