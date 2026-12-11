package com.shadowmaskk.shadowlauncher

import android.content.Context

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("shadowlauncher", Context.MODE_PRIVATE)

    var quickKeys: List<String>
        get() = (sp.getString("quick", "") ?: "").split("|").filter { it.isNotBlank() }
        set(v) {
            sp.edit().putString("quick", v.joinToString("|")).apply()
        }

    /** "circle" or "column" */
    var layout: String
        get() = sp.getString("layout", "circle") ?: "circle"
        set(v) {
            sp.edit().putString("layout", v).apply()
        }

    /** "arch" or "list" */
    var drawerLayout: String
        get() = sp.getString("drawerLayout", "arch") ?: "arch"
        set(v) {
            sp.edit().putString("drawerLayout", v).apply()
        }

    /** Arch drawer rotation sensitivity, 1.0 = original */
    var drawerSpeed: Float
        get() = sp.getFloat("drawerSpeed", 1.5f)
        set(v) {
            sp.edit().putFloat("drawerSpeed", v).apply()
        }

    /** Widgets on the widgets page, stored as "id:heightDp|id:heightDp" */
    var pageWidgets: List<WidgetRef>
        get() = decodeWidgets(sp.getString("pageWidgets", ""))
        set(v) {
            sp.edit().putString("pageWidgets", encodeWidgets(v)).apply()
        }

    /** The single widget on the home screen (or none). */
    var homeWidget: WidgetRef?
        get() = decodeWidgets(sp.getString("homeWidget", "")).firstOrNull()
        set(v) {
            sp.edit().putString("homeWidget", encodeWidgets(listOfNotNull(v))).apply()
        }

    private fun encodeWidgets(l: List<WidgetRef>): String =
        l.joinToString("|") { "${it.id}:${it.heightDp}" }

    private fun decodeWidgets(s: String?): List<WidgetRef> =
        (s ?: "").split("|").mapNotNull { part ->
            val p = part.split(":")
            val id = p.getOrNull(0)?.toIntOrNull()
            val h = p.getOrNull(1)?.toIntOrNull()
            if (id != null && h != null) WidgetRef(id, h) else null
        }

    var iconDp: Int
        get() = sp.getInt("iconDp", 48)
        set(v) {
            sp.edit().putInt("iconDp", v).apply()
        }

    var swipeLeftKey: String?
        get() = sp.getString("swipeLeft", null)
        set(v) {
            sp.edit().putString("swipeLeft", v).apply()
        }

    var swipeRightKey: String?
        get() = sp.getString("swipeRight", null)
        set(v) {
            sp.edit().putString("swipeRight", v).apply()
        }

    var showStatusBar: Boolean
        get() = sp.getBoolean("statusBar", true)
        set(v) {
            sp.edit().putBoolean("statusBar", v).apply()
        }

    var showClock: Boolean
        get() = sp.getBoolean("clock", true)
        set(v) {
            sp.edit().putBoolean("clock", v).apply()
        }
}
