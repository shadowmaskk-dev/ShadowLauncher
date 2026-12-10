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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private class Slot(
    val x: Float,
    val y: Float,
    val scale: Float,
    val alpha: Float,
    val z: Float,
)

/**
 * Comfer-style drawer: apps sit on one horseshoe path (up the left edge, over the top,
 * down the right edge). [pos] is the index of the app currently at the top centre.
 * Swipe sideways = rotate like a clock, double-tap centre = open top app, tap any app = open.
 *
 * Performance: icons are positioned in the placement phase (reading [pos] there), so
 * rotating does NOT recompose anything; only re-places the icons.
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
    val baseIdx by remember { derivedStateOf { floor(pos).toInt() } }
    val nearest by remember { derivedStateOf { pos.roundToInt() } }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    fun fling(velocity: Float) {
        job?.cancel()
        job = scope.launch {
            val a = Animatable(pos)
            a.animateDecay(velocity, exponentialDecay(frictionMultiplier = 1.3f)) { pos = value }
            a.animateTo(
                a.value.roundToInt().toFloat(),
                spring(stiffness = Spring.StiffnessMedium)
            ) { pos = value }
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .pointerInput(vm) {
                val basePerApp = 36.dp.toPx()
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
                            val perApp = basePerApp / vm.drawerSpeed
                            fling(-tracker.calculateVelocity().x / perApp)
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
                        if (axis == 1) pos -= amount.x / (basePerApp / vm.drawerSpeed)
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

        /** Where app number [idx] sits when the dial is at [p]; null = hidden. */
        fun slot(idx: Int, p: Float): Slot? {
            val j = idx - p
            if (j < -n / 2f || j >= n / 2f) return null
            val aj = abs(j)
            val dist = gap * aj + extra * min(aj, 1f)
            val s = len / 2f + (if (j < 0f) -dist else dist)
            val fade = ((min(s, len - s) + gap * 0.5f) / gap).coerceIn(0f, 1f)
            if (fade <= 0f) return null
            val c = pointAt(s)
            return Slot(c.x, c.y, 1f + 0.8f * max(0f, 1f - aj), fade, 2f - min(aj, 1f))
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
                                vm.launch(apps[Math.floorMod(pos.roundToInt(), n)])
                            })
                        }
                )
            }

            val jmax = max(1f, (len / 2f - extra) / gap) + 1f
            val span = ceil(jmax).toInt() + 1
            for (k in -span..span) {
                val idx = baseIdx + k
                val app = apps[Math.floorMod(idx, n)]
                key(idx) {
                    AppIcon(
                        app,
                        baseDp,
                        onClick = { vm.launch(app) },
                        modifier = Modifier.layout { measurable, constraints ->
                            val pl = measurable.measure(constraints)
                            layout(pl.width, pl.height) {
                                // reading `pos` here = placement phase only, no recomposition
                                val sl = slot(idx, pos)
                                if (sl == null) {
                                    pl.placeWithLayer(-10000, -10000) { alpha = 0f }
                                } else {
                                    pl.placeWithLayer(
                                        (sl.x - pl.width / 2f).roundToInt(),
                                        (sl.y - pl.height / 2f).roundToInt(),
                                        sl.z,
                                    ) {
                                        scaleX = sl.scale
                                        scaleY = sl.scale
                                        alpha = sl.alpha
                                    }
                                }
                            }
                        },
                    ) { close -> AppMenuItems(vm, app, close) }
                }
            }

            // Name of the app at the top centre
            Text(
                apps[Math.floorMod(nearest, n)].label,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, (apexY + base * 0.9f + 6.dp.toPx()).roundToInt()) }
                    .graphicsLayer {
                        alpha = (1f - 2f * abs(pos - pos.roundToInt())).coerceIn(0f, 1f)
                    },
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
