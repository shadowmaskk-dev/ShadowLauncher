package com.shadowmaskk.shadowlauncher

import android.app.PendingIntent
import android.content.Intent
import android.provider.Settings
import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat

/** Your phone's current notifications, grouped by app. Tap to open, x to dismiss. */
@Composable
fun NotificationsScreen(vm: LauncherViewModel) {
    val ctx = LocalContext.current
    val connected = NotificationStore.connected
    val enabled = connected ||
        NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
    val items = NotificationStore.items
    val groups = remember(items) {
        items.groupBy { it.pkg }.entries.sortedByDescending { e -> e.value.maxOf { it.whenMs } }
    }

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
                Text("Notifications", fontSize = 22.sp, modifier = Modifier.weight(1f))
                if (enabled && items.isNotEmpty()) {
                    TextButton(onClick = { NotificationStore.dismissAll() }) { Text("Clear all") }
                }
            }

            if (!enabled) {
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "To show your notifications here, allow ShadowLauncher in " +
                            "Notification access, then come back.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.size(20.dp))
                    Button(onClick = {
                        ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }) { Text("Open notification access") }
                }
            } else if (items.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No notifications", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    groups.forEach { entry ->
                        val pkg = entry.key
                        val app = vm.apps.firstOrNull { it.pkg == pkg }
                        item(key = "h_$pkg") {
                            Row(
                                Modifier.padding(top = 10.dp, start = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (app != null) {
                                    Image(
                                        app.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Text(
                                    app?.label ?: pkg,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        items(entry.value, key = { it.key }) { n ->
                            NotifCard(vm, n)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotifCard(vm: LauncherViewModel, n: NotifItem) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable {
                val pi = n.contentIntent
                if (pi != null) {
                    try {
                        pi.send()
                        if (n.autoCancel && n.clearable) NotificationStore.dismiss(n.key)
                        vm.back()
                    } catch (e: PendingIntent.CanceledException) {
                    }
                }
            }
            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            if (n.title.isNotBlank()) {
                Text(
                    n.title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (n.text.isNotBlank()) {
                Text(
                    n.text,
                    fontSize = 14.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                DateUtils.getRelativeTimeSpanString(
                    n.whenMs, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
                ).toString(),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (n.clearable) {
            Text(
                "x",
                fontSize = 20.sp,
                modifier = Modifier
                    .clickable { NotificationStore.dismiss(n.key) }
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }
    }
}
