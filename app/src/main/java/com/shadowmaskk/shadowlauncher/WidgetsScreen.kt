package com.shadowmaskk.shadowlauncher

import android.appwidget.AppWidgetProviderInfo
import android.os.Bundle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** The page you reach with the right-to-left swipe: widgets stacked vertically. */
@Composable
fun WidgetsScreen(vm: LauncherViewModel) {
    var edit by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    val widgets = LocalWidgets.current

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    modifier = Modifier
                        .clickable { vm.back() }
                        .padding(8.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text("Widgets", fontSize = 22.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { edit = !edit }) { Text(if (edit) "Done" else "Edit") }
                TextButton(onClick = { picking = true }) { Text("+ Add") }
            }

            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (vm.pageWidgets.isEmpty()) {
                    item {
                        Text(
                            "No widgets yet. Tap + Add to put one here.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 24.dp),
                        )
                    }
                }
                items(vm.pageWidgets, key = { it.id }) { ref ->
                    Box {
                        WidgetHostView(ref, Modifier.fillMaxWidth())
                        if (edit) {
                            // Block touches on the widget while editing, show controls
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.Black.copy(alpha = 0.35f))
                                    .pointerInput(Unit) { detectTapGestures { } }
                            )
                            Row(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(onClick = { vm.resizePageWidget(ref.id, -40) }) {
                                    Text("-", fontSize = 20.sp)
                                }
                                TextButton(onClick = { vm.resizePageWidget(ref.id, 40) }) {
                                    Text("+", fontSize = 20.sp)
                                }
                                TextButton(onClick = { vm.removePageWidget(ref.id) }) {
                                    Text("Remove")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (picking) {
        WidgetPicker(
            onPick = { info ->
                picking = false
                widgets.add(info, "page")
            },
            onNone = null,
            onDismiss = { picking = false },
        )
    }
}

/** Shows one real Android widget at a fixed height. */
@Composable
fun WidgetHostView(ref: WidgetRef, modifier: Modifier = Modifier) {
    val widgets = LocalWidgets.current
    val info = remember(ref.id) { widgets.manager.getAppWidgetInfo(ref.id) }
    if (info == null) return // provider was uninstalled
    BoxWithConstraints(
        modifier
            .height(ref.heightDp.dp)
            .clip(RoundedCornerShape(20.dp))
    ) {
        val wDp = maxWidth.value.roundToInt()
        val hDp = ref.heightDp
        AndroidView(
            factory = { ctx -> widgets.host.createView(ctx, ref.id, info) },
            update = { view -> view.updateAppWidgetSize(Bundle(), wDp, hDp, wDp, hDp) },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

private class Choice(
    val info: AppWidgetProviderInfo,
    val label: String,
    val app: String,
    val sizeText: String,
    val icon: ImageBitmap?,
)

/** Lists every widget installed apps offer. [onNone] adds a "None (remove)" row when set. */
@Composable
fun WidgetPicker(
    onPick: (AppWidgetProviderInfo) -> Unit,
    onNone: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val widgets = LocalWidgets.current
    var choices by remember { mutableStateOf<List<Choice>?>(null) }

    LaunchedEffect(Unit) {
        choices = withContext(Dispatchers.Default) {
            val pm = ctx.packageManager
            val density = ctx.resources.displayMetrics.density
            widgets.providers().mapNotNull { info ->
                try {
                    val pkg = info.provider.packageName
                    val appLabel = try {
                        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                    } catch (e: Exception) {
                        pkg
                    }
                    val w = (info.minWidth / density).roundToInt()
                    val h = (info.minHeight / density).roundToInt()
                    Choice(
                        info = info,
                        label = info.loadLabel(pm).toString(),
                        app = appLabel,
                        sizeText = "${w}x${h} dp",
                        icon = info.loadIcon(ctx, 0)?.toBitmap(96, 96)?.asImageBitmap(),
                    )
                } catch (e: Exception) {
                    null
                }
            }.sortedWith(compareBy({ it.app.lowercase() }, { it.label.lowercase() }))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("Add widget") },
        text = {
            val list = choices
            if (list == null) {
                Text("Loading widgets...")
            } else {
                LazyColumn(Modifier.heightIn(max = 440.dp)) {
                    if (onNone != null) {
                        item {
                            Text(
                                "None (remove)",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNone() }
                                    .padding(vertical = 12.dp),
                            )
                        }
                    }
                    items(list, key = { it.info.provider.flattenToString() }) { c ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onPick(c.info) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (c.icon != null) {
                                Image(c.icon, contentDescription = null, modifier = Modifier.size(36.dp))
                            } else {
                                Spacer(Modifier.size(36.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${c.app}  -  ${c.sizeText}",
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}
