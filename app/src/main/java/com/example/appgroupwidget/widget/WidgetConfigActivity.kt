package com.example.appgroupwidget.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.appgroupwidget.ui.ProfileListActivity

/**
 * Required by the widget framework: Android launches this when the user drops the widget
 * on their home screen (because app_group_widget_info.xml declares android:configure=...).
 * We forward into ProfileListActivity (picker mode) so the user can choose an existing
 * profile to sync with, or create a new one, then finish once that flow completes.
 */
class WidgetConfigActivity : ComponentActivity() {

    private var widgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    private val pickerLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            setResult(RESULT_OK, resultValue)

            val appWidgetManager = AppWidgetManager.getInstance(this)
            AppGroupWidgetProvider.renderWidget(this, appWidgetManager, widgetId)
        } else {
            setResult(RESULT_CANCELED)
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        widgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setResult(RESULT_CANCELED)

        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val intent = Intent(this, ProfileListActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
        pickerLauncher.launch(intent)
    }
}
