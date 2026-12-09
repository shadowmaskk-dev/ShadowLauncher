package com.shadowmaskk.shadowlauncher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Comfer-style drawer: apps sit on one horseshoe path (up the left edge, over the top,
 * down the right edge). [pos] is the index of the app currently at the top centre.
 * Swipe sideways = rotate like a clock, double-tap centre = open top app, tap any app = open.
 */
@Composable
fun ArchDrawer(vm: LauncherViewModel) {
    val apps = vm.apps
    val n = apps.size
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var pos by remember { mutableFloatStateOf(0f) }
    var job by remember { mutableStateOf<Job?>(null) }
    val tracker = remember { VelocityTracker() }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    fun fling(velocity: Float) {
        job?.cancel()
        job = scope.launch {
            val a = Animatable(pos)
            a.animateDecay(velocity, exponentialDecay(frictionMultiplier = 1.6f)) { pos = value }
            a.animateTo(
                a.value.roundToInt().toFloat(),
                spring(stiffness = Spring.StiffnessMediumLow)
            ) { pos = value }
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .pointerInput(vm) {
                val pxPerApp = 36.dp.toPx()
                val closeDist = 110.dp.toPx()
                var dx = 0f
                var dy = 0f
                var axis = 0 // 0 undecided, 1 horizontal (rotate), 2 vertical
                var startX = 0f
                detectDragGestures(
                    onDragStart = { o ->
                        startX = o.x
                        dx = 0f
                        dy = 0f
                        axis = 0
                        tracker.resetTracking()
                        job?.cancel()
                    },
                    onDragCancel = { axis = 0 },
                    onDragEnd = {
                        if (axis == 1) {
                            fling(-tracker.calculateVelocity().x / pxPerApp)
                        } else if (axis == 2 && dy > closeDist &&
                            startX > size.width * 0.2f && startX < size.width * 0.8f
                        ) {
                            vm.closeDrawer()
                        }
                    },
                    onDrag = { change, amount ->
                        tracker.addPosition(change.uptimeMillis, change.position)
                        dx += amount.x
                        dy += amount.y
                        if (axis == 0 && (abs(dx) > 10f || abs(dy) > 10f)) {
                            axis = if (abs(dx) >= abs(dy)) 1 else 2
                        }
                        // finger moving right = clockwise = previous app comes to the top
                        if (axis == 1) pos -= amount.x / pxPerApp
                    },
                )
            }
    ) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val baseDp = 44
        val base = with(density) { baseDp.dp.toPx() }
        val mx = with(density) { 30.dp.toPx() }
        val apexY = with(density) { (topInset + 78.dp).toPx() }
        val botY = h - with(density) { (bottomInset + 100.dp).toPx() }
        val cx = w / 2f
        val r = cx - mx
        val cy = apexY + r
        val colLen = max(0f, botY - cy)
        val arcLen = PI.toFloat() * r
        val len = 2f * colLen + arcLen
        val gap = base * 1.3f
        val extra = base * 0.55f

        fun pointAt(s: Float): Offset = when {
            s <= colLen -> Offset(mx, botY - s)
            s <= colLen + arcLen -> {
                val t = (s - colLen) / r
                Offset(cx - r * cos(t), cy - r * sin(t))
            }
            else -> Offset(w - mx, cy + (s - colLen - arcLen))
        }

        if (n == 0) {
            Text(
                "Loading apps...",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            // Double-tap the middle of the arch to open the app at the top centre.
            val left = mx + base
            val right = w - mx - base
            val top = apexY + base * 1.6f
            val bottom = botY - base
            if (right > left && bottom > top) {
                Box(
                    Modifier
                        .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                        .size(
                            with(density) { (right - left).toDp() },
                            with(density) { (bottom - top).toDp() },
                        )
                        .pointerInput(n) {
                            detectTapGestures(onDoubleTap = {
                                if (n > 0) vm.launch(apps[Math.floorMod(pos.roundToInt(), n)])
                            })
                        }
                )
            }

            val jmax = max(1f, (len / 2f - extra) / gap) + 1f
            val baseIdx = floor(pos).toInt()
            val span = ceil(jmax).toInt() + 1
            for (k in -span..span) {
                val idx = baseIdx + k
                val j = idx - pos
                if (j < -n / 2f || j >= n / 2f) continue
                val aj = abs(j)
                val dist = gap * aj + extra * min(aj, 1f)
                val s = len / 2f + (if (j < 0f) -dist else dist)
                val edge = min(s, len - s)
                val fade = ((edge + gap * 0.5f) / gap).coerceIn(0f, 1f)
                if (fade <= 0f) continue
                val app = apps[Math.floorMod(idx, n)]
                val p = pointAt(s)
                val scale = 1f + 0.8f * max(0f, 1f - aj)
                key(app.key) {
                    AppIcon(
                        app,
                        baseDp,
                        onClick = { vm.launch(app) },
                        modifier = Modifier
                            .zIndex(2f - min(aj, 1f))
                            .offset {
                                IntOffset(
                                    (p.x - base / 2f).roundToInt(),
                                    (p.y - base / 2f).roundToInt()
                                )
                            }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = fade
                            },
                    ) { close -> AppMenuItems(vm, app, close) }
                }
            }

            // Name of the app at the top centre
            val nearest = pos.roundToInt()
            val labelAlpha = (1f - 2f * abs(pos - nearest)).coerceIn(0f, 1f)
            Text(
                apps[Math.floorMod(nearest, n)].label,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, (apexY + base * 0.9f + 6.dp.toPx()).roundToInt()) }
                    .graphicsLayer { this.alpha = labelAlpha },
            )
        }

        // Search: opens the list drawer with the keyboard
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomInset + 28.dp)
                .size(48.dp)
                .background(Color.White.copy(alpha = 0.12f), CircleShape)
                .clickable { vm.openListSearch() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Search, contentDescription = "Search apps")
        }
    }
}
