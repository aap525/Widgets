package com.example.appgroupwidget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.DisplayMetrics
import android.view.View
import android.widget.RemoteViews
import com.example.appgroupwidget.R
import com.example.appgroupwidget.data.AppGroup
import com.example.appgroupwidget.data.ProfileStore
import com.example.appgroupwidget.data.WidgetBindingStore
import com.example.appgroupwidget.location.GeofenceManager
import com.example.appgroupwidget.schedule.TimeRuleScheduler

class AppGroupWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            renderWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle?
    ) {
        // Widget was resized — re-render so the appearance bitmap matches the new size.
        renderWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val appWidgetManager = AppWidgetManager.getInstance(context)

        when (intent.action) {
            ACTION_CYCLE_GROUP -> {
                val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
                if (widgetId != -1) {
                    val profileId = WidgetBindingStore(context).getProfileId(widgetId)
                    if (profileId != null) {
                        cycleToNextGroup(context, profileId)
                        renderAllForProfile(context, profileId)
                    }
                }
            }
            ACTION_LAUNCH_APP -> {
                val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME)
                val className = intent.getStringExtra(EXTRA_CLASS_NAME)
                if (packageName != null && className != null) {
                    launchApp(context, packageName, className)
                }
            }
            AppWidgetManager.ACTION_APPWIDGET_UPDATE -> {
                val ids = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
                ids?.forEach { renderWidget(context, appWidgetManager, it) }
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val bindingStore = WidgetBindingStore(context)
        for (widgetId in appWidgetIds) {
            val profileId = bindingStore.getProfileId(widgetId)
            bindingStore.unbind(widgetId)

            // If no other widget still uses this profile, stop its scheduled work.
            // The profile's data itself is kept (it can be reused or managed from the app icon).
            if (profileId != null && bindingStore.widgetIdsForProfile(profileId).isEmpty()) {
                val profile = ProfileStore(context).load(profileId)
                val ruleIds = profile?.rules?.map { it.id } ?: emptyList()
                TimeRuleScheduler(context).cancelRules(profileId, ruleIds)
                GeofenceManager(context).removeGeofences(profileId, ruleIds)
            }
        }
    }

    companion object {
        const val ACTION_CYCLE_GROUP = "com.example.appgroupwidget.ACTION_CYCLE_GROUP"
        const val ACTION_LAUNCH_APP = "com.example.appgroupwidget.ACTION_LAUNCH_APP"
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_CLASS_NAME = "extra_class_name"

        /** Re-renders every widget instance bound to the given profile (keeps synced widgets in sync). */
        fun renderAllForProfile(context: Context, profileId: String) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val widgetIds = WidgetBindingStore(context).widgetIdsForProfile(profileId)
            for (id in widgetIds) {
                renderWidget(context, appWidgetManager, id)
            }
        }

        /**
         * Renders one widget instance's current state (its bound profile's active group + appearance)
         * into its RemoteViews.
         */
        fun renderWidget(context: Context, appWidgetManager: AppWidgetManager, widgetId: Int) {
            val bindingStore = WidgetBindingStore(context)
            val profileId = bindingStore.getProfileId(widgetId)
            val views = RemoteViews(context.packageName, R.layout.widget_app_group)

            if (profileId == null) {
                // Not yet configured (shouldn't normally happen since config is required to place a widget)
                views.setTextViewText(R.id.widget_group_name, context.getString(R.string.no_group_configured))
                views.setViewVisibility(R.id.widget_cycle_button, View.GONE)
                appWidgetManager.updateAppWidget(widgetId, views)
                return
            }

            val store = ProfileStore(context)
            val profile = store.loadOrCreateDefault(profileId)

            val activeGroup: AppGroup? = profile.groups.find { it.id == profile.activeGroupId }
                ?: profile.groups.firstOrNull()

            views.setTextViewText(
                R.id.widget_group_name,
                activeGroup?.name ?: context.getString(R.string.no_group_configured)
            )

            // Manual cycle button, shown/hidden per the profile's setting
            if (profile.showManualButton) {
                views.setViewVisibility(R.id.widget_cycle_button, View.VISIBLE)
                val cycleIntent = Intent(context, AppGroupWidgetProvider::class.java).apply {
                    action = ACTION_CYCLE_GROUP
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    data = android.net.Uri.parse("widget://cycle/$widgetId")
                }
                val cyclePendingIntent = PendingIntent.getBroadcast(
                    context, widgetId, cycleIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_cycle_button, cyclePendingIntent)
            } else {
                views.setViewVisibility(R.id.widget_cycle_button, View.GONE)
            }

            // Background appearance bitmap, sized to the widget's actual current footprint
            val options = appWidgetManager.getAppWidgetOptions(widgetId)
            val metrics = context.resources.displayMetrics
            val minWidthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180) ?: 180
            val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110) ?: 110
            val widthPx = (minWidthDp * metrics.density).toInt().coerceAtLeast(60)
            val heightPx = (minHeightDp * metrics.density).toInt().coerceAtLeast(40)
            val bitmap = WidgetAppearanceRenderer.render(profile.appearance, widthPx, heightPx, metrics.density)
            views.setImageViewBitmap(R.id.widget_background_image, bitmap)

            // App grid via RemoteViewsService (adapter), so it can hold N apps of varying icons
            val adapterIntent = Intent(context, WidgetAppGridService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                data = android.net.Uri.parse("widget://grid/$widgetId")
            }
            views.setRemoteAdapter(R.id.widget_app_grid, adapterIntent)

            // Template pending intent: each grid item fills in its own package/class extras
            val launchTemplateIntent = Intent(context, AppGroupWidgetProvider::class.java).apply {
                action = ACTION_LAUNCH_APP
            }
            val launchTemplatePendingIntent = PendingIntent.getBroadcast(
                context, 0, launchTemplateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.widget_app_grid, launchTemplatePendingIntent)

            appWidgetManager.updateAppWidget(widgetId, views)
            appWidgetManager.notifyAppWidgetViewDataChanged(widgetId, R.id.widget_app_grid)
        }

        private fun cycleToNextGroup(context: Context, profileId: String) {
            val store = ProfileStore(context)
            val profile = store.loadOrCreateDefault(profileId)
            if (profile.groups.isEmpty()) return

            val currentIndex = profile.groups.indexOfFirst { it.id == profile.activeGroupId }
            val nextIndex = if (currentIndex == -1) 0 else (currentIndex + 1) % profile.groups.size
            val nextGroup = profile.groups[nextIndex]

            // Manual override blocks auto time/location switches until the next rule explicitly fires
            store.save(profile.copy(activeGroupId = nextGroup.id, manualOverride = true))
        }

        private fun launchApp(context: Context, packageName: String, className: String) {
            try {
                val intent = Intent().apply {
                    setClassName(packageName, className)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                val fallback = context.packageManager.getLaunchIntentForPackage(packageName)
                fallback?.let {
                    it.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    context.startActivity(it)
                }
            }
        }
    }
}
