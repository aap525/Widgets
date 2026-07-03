package com.example.appgroupwidget.data

import android.content.Context

/**
 * Maps each home-screen widget instance (widgetId, assigned by Android) to the Profile
 * it displays. Multiple widgetIds can point to the same profileId — that's how several
 * widgets on the home screen stay in sync with each other.
 */
class WidgetBindingStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("widget_bindings", Context.MODE_PRIVATE)

    fun bind(widgetId: Int, profileId: String) {
        prefs.edit().putString(keyFor(widgetId), profileId).apply()
    }

    fun getProfileId(widgetId: Int): String? = prefs.getString(keyFor(widgetId), null)

    fun unbind(widgetId: Int) {
        prefs.edit().remove(keyFor(widgetId)).apply()
    }

    /** All widgetIds currently bound to the given profile. */
    fun widgetIdsForProfile(profileId: String): List<Int> {
        return prefs.all.entries
            .filter { it.key.startsWith(PREFIX) && it.value == profileId }
            .mapNotNull { it.key.removePrefix(PREFIX).toIntOrNull() }
    }

    /** All widgetId -> profileId bindings currently known (used by BootReceiver etc). */
    fun allBindings(): Map<Int, String> {
        return prefs.all.entries
            .filter { it.key.startsWith(PREFIX) }
            .mapNotNull { entry ->
                val id = entry.key.removePrefix(PREFIX).toIntOrNull() ?: return@mapNotNull null
                val profileId = entry.value as? String ?: return@mapNotNull null
                id to profileId
            }.toMap()
    }

    private fun keyFor(widgetId: Int) = "$PREFIX$widgetId"

    companion object {
        private const val PREFIX = "widget_"
    }
}
