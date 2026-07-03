package com.example.appgroupwidget.location

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.appgroupwidget.data.LiveWidgetProfileStore
import com.example.appgroupwidget.data.ProfileStore
import com.example.appgroupwidget.widget.AppGroupWidgetProvider
import com.example.appgroupwidget.widget.LiveWidgetUpdateBroadcaster
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent

class GeofenceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent) ?: return
        if (geofencingEvent.hasError()) return
        if (geofencingEvent.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER) return

        val appGroupStore = ProfileStore(context)
        val liveStore = LiveWidgetProfileStore(context)

        for (triggeredGeofence in geofencingEvent.triggeringGeofences.orEmpty()) {
            val parts = triggeredGeofence.requestId.split(":", limit = 2)
            if (parts.size != 2) continue
            val profileId = parts[0]
            val ruleId = parts[1]

            val appGroupProfile = appGroupStore.load(profileId)
            if (appGroupProfile != null) {
                val rule = appGroupProfile.rules.find { it.id == ruleId } ?: continue
                if (rule.enabled) {
                    appGroupStore.save(appGroupProfile.copy(activeGroupId = rule.targetGroupId, manualOverride = false))
                    AppGroupWidgetProvider.renderAllForProfile(context, profileId)
                }
                continue
            }

            val liveProfile = liveStore.load(profileId)
            if (liveProfile != null) {
                val rule = liveProfile.rules.find { it.id == ruleId } ?: continue
                if (rule.enabled) {
                    liveStore.save(liveProfile.copy(activeGroupId = rule.targetGroupId, manualOverride = false))
                    LiveWidgetUpdateBroadcaster.notifyProfileChanged(context, profileId)
                }
            }
        }
    }
}
