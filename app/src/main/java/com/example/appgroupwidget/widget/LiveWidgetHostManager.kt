package com.example.appgroupwidget.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context

/**
 * A regular (non-launcher) app IS allowed to host other apps' widgets — this is how
 * apps like third-party widget lockers work. It just can't place them on the actual
 * home screen (only the launcher app controls that surface). We host them inside our
 * own Activity (LiveWidgetDashboardActivity) instead.
 *
 * This wraps a single, app-wide AppWidgetHost instance. AppWidgetHost.startListening()
 * must be called while a hosting Activity is visible (and stopListening() when it isn't)
 * for the OS to actually push widget content updates to us.
 */
object LiveWidgetHostManager {

    // Arbitrary but fixed id identifying this app as a "widget host" to the OS.
    private const val HOST_ID = 8241

    private var host: AppWidgetHost? = null

    fun getHost(context: Context): AppWidgetHost {
        return host ?: AppWidgetHost(context.applicationContext, HOST_ID).also { host = it }
    }

    fun allocateAppWidgetId(context: Context): Int = getHost(context).allocateAppWidgetId()

    fun deleteAppWidgetId(context: Context, appWidgetId: Int) {
        try {
            getHost(context).deleteAppWidgetId(appWidgetId)
        } catch (e: Exception) {
            // Already gone / never bound — safe to ignore.
        }
    }

    fun getProviderInfo(context: Context, appWidgetId: Int): AppWidgetProviderInfo? {
        return AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)
    }

    fun createHostView(context: Context, appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView {
        return getHost(context).createView(context, appWidgetId, info)
    }

    fun startListening(context: Context) {
        try {
            getHost(context).startListening()
        } catch (e: Exception) {
            // Defensive: some OEMs throw if called in odd lifecycle states.
        }
    }

    fun stopListening(context: Context) {
        try {
            getHost(context).stopListening()
        } catch (e: Exception) {
        }
    }
}
