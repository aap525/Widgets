package com.example.appgroupwidget.ui

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appgroupwidget.data.HostedWidget
import com.example.appgroupwidget.databinding.ActivityWidgetPickerBinding
import com.example.appgroupwidget.widget.LiveWidgetHostManager

/**
 * Lets the user pick any widget installed on the device, then drives it through the
 * allocate -> bind -> (optional) configure flow. On success, returns a HostedWidget
 * (already bound and ready to render) to the caller via setResult.
 */
class WidgetPickerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWidgetPickerBinding
    private lateinit var adapter: WidgetPickerAdapter
    private lateinit var appWidgetManager: AppWidgetManager

    private var pendingAppWidgetId: Int = -1
    private var pendingInfo: AppWidgetProviderInfo? = null
    private var pendingLabel: String = ""

    private val bindLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            proceedToConfigureOrFinish()
        } else {
            cleanupPending()
            Toast.makeText(this, "Widget setup cancelled", Toast.LENGTH_SHORT).show()
        }
    }

    private val configureLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            finishWithSuccess()
        } else {
            cleanupPending()
            Toast.makeText(this, "Widget setup cancelled", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWidgetPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        appWidgetManager = AppWidgetManager.getInstance(this)

        adapter = WidgetPickerAdapter(packageManager) { picked -> startBindFlow(picked) }
        binding.widgetsRecycler.layoutManager = LinearLayoutManager(this)
        binding.widgetsRecycler.adapter = adapter

        loadProviders()
    }

    private fun loadProviders() {
        binding.loadingSpinner.visibility = View.VISIBLE
        Thread {
            val providers = try {
                appWidgetManager.installedProviders
            } catch (e: Exception) {
                emptyList()
            }
            val items = providers.mapNotNull { info ->
                try {
                    val label = info.loadLabel(packageManager)
                    val appName = packageManager.getApplicationLabel(
                        packageManager.getApplicationInfo(info.provider.packageName, 0)
                    ).toString()
                    PickableWidget(info, label, appName)
                } catch (e: Exception) {
                    null
                }
            }.sortedBy { it.label.lowercase() }

            runOnUiThread {
                binding.loadingSpinner.visibility = View.GONE
                adapter.submitList(items)
            }
        }.start()
    }

    private fun startBindFlow(picked: PickableWidget) {
        val appWidgetId = LiveWidgetHostManager.allocateAppWidgetId(this)
        pendingAppWidgetId = appWidgetId
        pendingInfo = picked.info
        pendingLabel = picked.label

        val alreadyBound = try {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, picked.info.provider)
        } catch (e: SecurityException) {
            false
        }

        if (alreadyBound) {
            proceedToConfigureOrFinish()
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, picked.info.provider)
            }
            bindLauncher.launch(bindIntent)
        }
    }

    private fun proceedToConfigureOrFinish() {
        val info = pendingInfo ?: return cleanupPending()
        val configureComponent = info.configure
        if (configureComponent == null) {
            finishWithSuccess()
            return
        }
        val configureIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = configureComponent
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingAppWidgetId)
        }
        try {
            configureLauncher.launch(configureIntent)
        } catch (e: Exception) {
            // Some providers declare a configure activity that isn't actually launchable by us;
            // fall back to treating the widget as ready without configuration.
            finishWithSuccess()
        }
    }

    private fun finishWithSuccess() {
        val info = pendingInfo ?: return cleanupPending()
        val hostedWidget = HostedWidget(
            appWidgetId = pendingAppWidgetId,
            providerPackage = info.provider.packageName,
            providerClassName = info.provider.className,
            label = pendingLabel
        )
        val resultIntent = Intent().apply {
            putExtra(EXTRA_APP_WIDGET_ID, hostedWidget.appWidgetId)
            putExtra(EXTRA_PROVIDER_PACKAGE, hostedWidget.providerPackage)
            putExtra(EXTRA_PROVIDER_CLASS, hostedWidget.providerClassName)
            putExtra(EXTRA_LABEL, hostedWidget.label)
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }

    private fun cleanupPending() {
        if (pendingAppWidgetId != -1) {
            LiveWidgetHostManager.deleteAppWidgetId(this, pendingAppWidgetId)
        }
        pendingAppWidgetId = -1
        pendingInfo = null
        pendingLabel = ""
    }

    companion object {
        const val EXTRA_APP_WIDGET_ID = "extra_app_widget_id"
        const val EXTRA_PROVIDER_PACKAGE = "extra_provider_package"
        const val EXTRA_PROVIDER_CLASS = "extra_provider_class"
        const val EXTRA_LABEL = "extra_label"
    }
}
