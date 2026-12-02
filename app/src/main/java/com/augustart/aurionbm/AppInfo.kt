package com.augustart.aurionbm

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable

data class AppInfo(val label: String, val pkg: String, val icon: Drawable)

object AppStore {
    fun load(c: Context): List<AppInfo> {
        val pm = c.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != c.packageName }
            .map { ri -> AppInfo(ri.loadLabel(pm).toString(), ri.activityInfo.packageName, ri.loadIcon(pm)) }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
    }

    // 0 = récent, 1 = A vers Z, 2 = Z vers A
    fun sorted(c: Context, list: List<AppInfo>, mode: Int): List<AppInfo> = when (mode) {
        1 -> list.sortedBy { it.label.lowercase() }
        2 -> list.sortedByDescending { it.label.lowercase() }
        else -> {
            val p = Style.prefs(c)
            list.sortedByDescending { p.getLong("used_" + it.pkg, 0L) }
        }
    }

    fun launch(c: Context, pkg: String) {
        Style.prefs(c).edit().putLong("used_" + pkg, System.currentTimeMillis()).apply()
        c.packageManager.getLaunchIntentForPackage(pkg)?.let { c.startActivity(it) }
    }
}
