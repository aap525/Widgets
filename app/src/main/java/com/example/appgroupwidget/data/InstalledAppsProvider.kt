package com.example.appgroupwidget.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable

data class InstalledApp(
    val packageName: String,
    val activityClassName: String,
    val label: String,
    val icon: Drawable
)

object InstalledAppsProvider {

    /** Returns all apps with a launcher entry, sorted alphabetically by label. */
    fun getLaunchableApps(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)

        return resolveInfos.mapNotNull { ri ->
            try {
                InstalledApp(
                    packageName = ri.activityInfo.packageName,
                    activityClassName = ri.activityInfo.name,
                    label = ri.loadLabel(pm).toString(),
                    icon = ri.loadIcon(pm)
                )
            } catch (e: Exception) {
                null
            }
        }.distinctBy { it.packageName + it.activityClassName }
            .sortedBy { it.label.lowercase() }
    }

    fun toShortcut(app: InstalledApp): AppShortcut =
        AppShortcut(app.packageName, app.activityClassName, app.label)
}
