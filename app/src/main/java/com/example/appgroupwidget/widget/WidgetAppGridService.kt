package com.example.appgroupwidget.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.appgroupwidget.R
import com.example.appgroupwidget.data.AppGroup
import com.example.appgroupwidget.data.AppShortcut
import com.example.appgroupwidget.data.ProfileStore
import com.example.appgroupwidget.data.WidgetBindingStore

class WidgetAppGridService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        return AppGridFactory(applicationContext, widgetId)
    }
}

class AppGridFactory(
    private val context: android.content.Context,
    private val widgetId: Int
) : RemoteViewsService.RemoteViewsFactory {

    private var apps: List<AppShortcut> = emptyList()

    override fun onCreate() {
        loadApps()
    }

    override fun onDataSetChanged() {
        loadApps()
    }

    private fun loadApps() {
        val profileId = WidgetBindingStore(context).getProfileId(widgetId) ?: run { apps = emptyList(); return }
        val store = ProfileStore(context)
        val profile = store.loadOrCreateDefault(profileId)
        val activeGroup: AppGroup? = profile.groups.find { it.id == profile.activeGroupId }
            ?: profile.groups.firstOrNull()
        apps = activeGroup?.apps ?: emptyList()
    }

    override fun onDestroy() {
        apps = emptyList()
    }

    override fun getCount(): Int = apps.size

    override fun getViewAt(position: Int): RemoteViews {
        val app = apps[position]
        val views = RemoteViews(context.packageName, R.layout.widget_app_item)
        views.setTextViewText(R.id.app_label, app.label)

        val icon: Drawable? = try {
            context.packageManager.getActivityIcon(
                android.content.ComponentName(app.packageName, app.activityClassName)
            )
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
        if (icon != null) {
            views.setImageViewBitmap(R.id.app_icon, drawableToBitmap(icon))
        }

        // Fill in the per-item extras for the pending intent template set on the parent GridView
        val fillInIntent = Intent().apply {
            putExtra(AppGroupWidgetProvider.EXTRA_PACKAGE_NAME, app.packageName)
            putExtra(AppGroupWidgetProvider.EXTRA_CLASS_NAME, app.activityClassName)
        }
        views.setOnClickFillInIntent(R.id.app_icon, fillInIntent)

        return views
    }

    private fun drawableToBitmap(drawable: Drawable): android.graphics.Bitmap {
        val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
        val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96
        val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = position.toLong()
    override fun hasStableIds(): Boolean = true
}
