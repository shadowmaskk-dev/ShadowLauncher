package com.shadowmaskk.shadowlauncher

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Tap = [onClick]. Long press = popup menu built by [menu]. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIcon(
    app: AppInfo,
    sizeDp: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    menu: @Composable (close: () -> Unit) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = Modifier
                .size(sizeDp.dp)
                .combinedClickable(onClick = onClick, onLongClick = { open = true }),
        )
        // Only compose the popup while it is open (saves work for every icon on screen)
        if (open) {
            DropdownMenu(expanded = true, onDismissRequest = { open = false }) {
                menu { open = false }
            }
        }
    }
}

@Composable
fun AppMenuItems(vm: LauncherViewModel, app: AppInfo, close: () -> Unit) {
    val inQuick = app.key in vm.quickKeys
    DropdownMenuItem(
        text = { Text(if (inQuick) "Remove from home" else "Add to home") },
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

/** Hexagonal spiral of axial coords: centre first, then ring 1 (6), ring 2 (12)... */
fun hexSpiral(n: Int): List<Pair<Int, Int>> {
    val dirs = listOf(1 to 0, 1 to -1, 0 to -1, -1 to 0, -1 to 1, 0 to 1)
    val out = ArrayList<Pair<Int, Int>>()
    if (n > 0) out.add(0 to 0)
    var ring = 1
    while (out.size < n) {
        var q = -ring
        var r = ring
        for (side in 0 until 6) {
            for (step in 0 until ring) {
                if (out.size < n) out.add(q to r)
                q += dirs[side].first
                r += dirs[side].second
            }
        }
        ring++
    }
    return out
}
