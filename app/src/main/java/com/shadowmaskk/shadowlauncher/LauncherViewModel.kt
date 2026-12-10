package com.shadowmaskk.shadowlauncher

import android.app.Application
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = AppRepository(application)
    private val prefs = Prefs(application)

    var apps by mutableStateOf<List<AppInfo>>(emptyList())
        private set
    var quickKeys by mutableStateOf(prefs.quickKeys)
        private set
    var layout by mutableStateOf(prefs.layout)
        private set
    var iconDp by mutableStateOf(prefs.iconDp)
        private set
    var swipeLeftKey by mutableStateOf(prefs.swipeLeftKey)
        private set
    var swipeRightKey by mutableStateOf(prefs.swipeRightKey)
        private set
    var showStatusBar by mutableStateOf(prefs.showStatusBar)
        private set
    var showClock by mutableStateOf(prefs.showClock)
        private set

    var drawerLayout by mutableStateOf(prefs.drawerLayout)
        private set
    var listForced by mutableStateOf(false)
        private set
    var drawerSpeed by mutableFloatStateOf(prefs.drawerSpeed)
        private set

    var drawerOpen by mutableStateOf(false)
        private set
    var settingsOpen by mutableStateOf(false)
        private set
    var query by mutableStateOf("")

    val quickApps: List<AppInfo>
        get() {
            val byKey = apps.associateBy { it.key }
            return quickKeys.mapNotNull { byKey[it] }
        }

    private var loadJob: Job? = null

    init {
        repo.register { reload() }
        reload()
    }

    fun reload() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { apps = repo.load() }
    }

    override fun onCleared() {
        repo.unregister()
    }

    // ---- navigation ----
    fun openDrawer() {
        drawerOpen = true
    }

    fun closeDrawer() {
        drawerOpen = false
        query = ""
        listForced = false
    }

    /** From the arch drawer's search button: show the list (with search) once. */
    fun openListSearch() {
        listForced = true
    }

    fun changeDrawerSpeed(v: Float) {
        drawerSpeed = v.coerceIn(0.5f, 4f)
        prefs.drawerSpeed = drawerSpeed
    }

    fun toggleDrawerLayout() {
        drawerLayout = if (drawerLayout == "arch") "list" else "arch"
        prefs.drawerLayout = drawerLayout
    }

    fun openSettings() {
        settingsOpen = true
    }

    fun back() {
        if (settingsOpen) settingsOpen = false else if (drawerOpen) closeDrawer()
    }

    fun onHomePressed() {
        settingsOpen = false
        closeDrawer()
    }

    // ---- apps ----
    fun launch(app: AppInfo) {
        repo.launch(app)
        closeDrawer()
    }

    fun appInfo(app: AppInfo) = repo.appInfo(app)

    fun uninstall(app: AppInfo) = repo.uninstall(app)

    fun toggleQuick(key: String) {
        val list = quickKeys.toMutableList()
        if (key in list) {
            list.remove(key)
        } else {
            if (list.size >= MAX_QUICK) {
                toast("Home is full ($MAX_QUICK apps)")
                return
            }
            list.add(key)
        }
        quickKeys = list
        prefs.quickKeys = list
    }

    // ---- swipe actions ----
    fun swipeRight() = runSwipe(swipeRightKey, "Set a swipe-right app in Settings")

    fun swipeLeft() = runSwipe(
        swipeLeftKey,
        "Widgets page comes in the next step. For now, set an app in Settings"
    )

    private fun runSwipe(key: String?, hint: String) {
        val app = key?.let { k -> apps.firstOrNull { it.key == k } }
        if (app != null) repo.launch(app) else toast(hint)
    }

    // ---- settings ----
    fun toggleLayout() {
        layout = if (layout == "circle") "column" else "circle"
        prefs.layout = layout
    }

    fun changeIconDp(v: Int) {
        iconDp = v.coerceIn(32, 72)
        prefs.iconDp = iconDp
    }

    fun setSwipeLeft(key: String?) {
        swipeLeftKey = key
        prefs.swipeLeftKey = key
    }

    fun setSwipeRight(key: String?) {
        swipeRightKey = key
        prefs.swipeRightKey = key
    }

    fun changeShowStatusBar(v: Boolean) {
        showStatusBar = v
        prefs.showStatusBar = v
    }

    fun changeShowClock(v: Boolean) {
        showClock = v
        prefs.showClock = v
    }

    fun labelFor(key: String?): String? = key?.let { k -> apps.firstOrNull { it.key == k }?.label }

    private fun toast(msg: String) {
        Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val MAX_QUICK = 19
    }
}
