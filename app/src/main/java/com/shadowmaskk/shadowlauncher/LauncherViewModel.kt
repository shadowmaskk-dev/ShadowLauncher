package com.shadowmaskk.shadowlauncher

import android.app.Application
import android.appwidget.AppWidgetHost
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

    var pageWidgets by mutableStateOf(prefs.pageWidgets)
        private set
    var homeWidget by mutableStateOf<WidgetRef?>(prefs.homeWidget)
        private set

    var drawerOpen by mutableStateOf(false)
        private set
    var widgetsOpen by mutableStateOf(false)
        private set
    var notificationsOpen by mutableStateOf(false)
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

    fun openWidgets() {
        settingsOpen = false
        widgetsOpen = true
    }

    fun openNotifications() {
        settingsOpen = false
        widgetsOpen = false
        notificationsOpen = true
    }

    fun back() {
        if (settingsOpen) settingsOpen = false
        else if (notificationsOpen) notificationsOpen = false
        else if (widgetsOpen) widgetsOpen = false
        else if (drawerOpen) closeDrawer()
    }

    fun onHomePressed() {
        settingsOpen = false
        widgetsOpen = false
        notificationsOpen = false
        closeDrawer()
    }

    // ---- widgets ----
    private val widgetDeleter = AppWidgetHost(application, WidgetController.HOST_ID)

    private fun deleteWidgetId(id: Int) {
        try {
            widgetDeleter.deleteAppWidgetId(id)
        } catch (e: Exception) {
        }
    }

    /** Called by WidgetController once a widget is bound and configured. */
    fun onWidgetAdded(id: Int, target: String, defaultHeightDp: Int) {
        val ref = WidgetRef(id, defaultHeightDp)
        if (target == "home") {
            homeWidget?.let { deleteWidgetId(it.id) }
            homeWidget = ref
            prefs.homeWidget = ref
        } else {
            pageWidgets = pageWidgets + ref
            prefs.pageWidgets = pageWidgets
        }
    }

    fun removePageWidget(id: Int) {
        deleteWidgetId(id)
        pageWidgets = pageWidgets.filter { it.id != id }
        prefs.pageWidgets = pageWidgets
    }

    fun resizePageWidget(id: Int, deltaDp: Int) {
        pageWidgets = pageWidgets.map {
            if (it.id == id) it.copy(heightDp = (it.heightDp + deltaDp).coerceIn(60, 640)) else it
        }
        prefs.pageWidgets = pageWidgets
    }

    fun removeHomeWidget() {
        homeWidget?.let { deleteWidgetId(it.id) }
        homeWidget = null
        prefs.homeWidget = null
    }

    fun resizeHomeWidget(deltaDp: Int) {
        val cur = homeWidget ?: return
        val next = cur.copy(heightDp = (cur.heightDp + deltaDp).coerceIn(48, 480))
        homeWidget = next
        prefs.homeWidget = next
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

    /** Right-to-left swipe: the widgets page, unless you picked an app in Settings. */
    fun swipeLeft() {
        if (swipeLeftKey == null) openWidgets() else runSwipe(swipeLeftKey, "App not found")
    }

    private fun runSwipe(key: String?, hint: String) {
        if (key == SPECIAL_NOTIFICATIONS) {
            openNotifications()
            return
        }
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

    fun labelFor(key: String?): String? =
        if (key == SPECIAL_NOTIFICATIONS) "Notifications page"
        else key?.let { k -> apps.firstOrNull { it.key == k }?.label }

    private fun toast(msg: String) {
        Toast.makeText(getApplication(), msg, Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val MAX_QUICK = 19

        /** Stored in the swipe-action setting instead of an app key. */
        const val SPECIAL_NOTIFICATIONS = "special:notifications"
    }
}
