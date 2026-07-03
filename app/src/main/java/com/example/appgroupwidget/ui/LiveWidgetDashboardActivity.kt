package com.example.appgroupwidget.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.appgroupwidget.data.HostedWidget
import com.example.appgroupwidget.data.LiveWidgetGroup
import com.example.appgroupwidget.data.LiveWidgetProfileStore
import com.example.appgroupwidget.databinding.ActivityLiveWidgetDashboardBinding
import com.example.appgroupwidget.widget.LiveWidgetHostManager
import com.example.appgroupwidget.widget.LiveWidgetUpdateBroadcaster

/**
 * The actual "live widget" screen: shows the active group's real, live widgets
 * (weather, calendar, whatever the user picked), switching per time/location rule or
 * the manual button. This can't live on the home screen (see README for why), but it's
 * a real, functioning widget host — the widgets shown here are genuinely live and update
 * exactly like they would anywhere else.
 */
class LiveWidgetDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLiveWidgetDashboardBinding
    private lateinit var store: LiveWidgetProfileStore
    private var profileId: String = ""

    private val profileChangedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val changedId = intent.getStringExtra(LiveWidgetUpdateBroadcaster.EXTRA_PROFILE_ID)
            if (changedId == profileId) refresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLiveWidgetDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        store = LiveWidgetProfileStore(this)
        profileId = intent.getStringExtra(EXTRA_PROFILE_ID) ?: run { finish(); return }

        binding.dashboardCycleButton.setOnClickListener { cycleToNextGroup() }
    }

    override fun onStart() {
        super.onStart()
        LiveWidgetHostManager.startListening(this)
    }

    override fun onStop() {
        super.onStop()
        LiveWidgetHostManager.stopListening(this)
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter(LiveWidgetUpdateBroadcaster.ACTION_PROFILE_CHANGED)
        ContextCompat.registerReceiver(this, profileChangedReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        refresh()
    }

    override fun onPause() {
        super.onPause()
        try {
            unregisterReceiver(profileChangedReceiver)
        } catch (e: Exception) {
            // Not registered — fine.
        }
    }

    private fun cycleToNextGroup() {
        val profile = store.loadOrCreateDefault(profileId)
        if (profile.groups.isEmpty()) return
        val currentIndex = profile.groups.indexOfFirst { it.id == profile.activeGroupId }
        val nextIndex = if (currentIndex == -1) 0 else (currentIndex + 1) % profile.groups.size
        val nextGroup = profile.groups[nextIndex]
        store.save(profile.copy(activeGroupId = nextGroup.id, manualOverride = true))
        refresh()
    }

    private fun refresh() {
        val profile = store.loadOrCreateDefault(profileId)
        val activeGroup: LiveWidgetGroup? = profile.groups.find { it.id == profile.activeGroupId }
            ?: profile.groups.firstOrNull()

        binding.dashboardGroupName.text = activeGroup?.name ?: getString(com.example.appgroupwidget.R.string.no_group_configured)
        binding.dashboardCycleButton.visibility = if (profile.showManualButton) View.VISIBLE else View.GONE

        binding.dashboardWidgetContainer.removeAllViews()

        if (activeGroup == null || activeGroup.widgets.isEmpty()) {
            binding.dashboardEmptyText.visibility = View.VISIBLE
            return
        }
        binding.dashboardEmptyText.visibility = View.GONE

        val density = resources.displayMetrics.density
        for (hosted: HostedWidget in activeGroup.widgets) {
            val info = LiveWidgetHostManager.getProviderInfo(this, hosted.appWidgetId)
            if (info == null) {
                addUnavailablePlaceholder(hosted)
                continue
            }
            val hostView = LiveWidgetHostManager.createHostView(this, hosted.appWidgetId, info)
            val heightPx = (info.minHeight.coerceAtLeast(80) * density).toInt()
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                heightPx
            ).apply {
                bottomMargin = (12 * density).toInt()
            }
            binding.dashboardWidgetContainer.addView(hostView, params)
        }
    }

    private fun addUnavailablePlaceholder(hosted: HostedWidget) {
        val text = TextView(this).apply {
            text = getString(com.example.appgroupwidget.R.string.widget_unavailable, hosted.label)
            setPadding(24, 24, 24, 24)
        }
        binding.dashboardWidgetContainer.addView(text)
    }

    companion object {
        const val EXTRA_PROFILE_ID = "extra_profile_id"
    }
}
