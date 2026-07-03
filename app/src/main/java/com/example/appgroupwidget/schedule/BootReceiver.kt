package com.example.appgroupwidget.schedule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.appgroupwidget.data.LiveWidgetProfileStore
import com.example.appgroupwidget.data.ProfileStore
import com.example.appgroupwidget.location.GeofenceManager

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val timeScheduler = TimeRuleScheduler(context)
        val geofenceManager = GeofenceManager(context)

        // Re-arm app-shortcut widget profiles
        val appGroupStore = ProfileStore(context)
        for (profile in appGroupStore.allProfiles()) {
            timeScheduler.rearmRules(profile.id, profile.rules)
            geofenceManager.rearmRules(profile.id, profile.rules)
        }

        // Re-arm live-widget dashboard profiles
        val liveStore = LiveWidgetProfileStore(context)
        for (profile in liveStore.allProfiles()) {
            timeScheduler.rearmRules(profile.id, profile.rules)
            geofenceManager.rearmRules(profile.id, profile.rules)
        }
    }
}
