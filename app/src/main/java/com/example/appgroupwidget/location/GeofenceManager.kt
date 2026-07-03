package com.example.appgroupwidget.location

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.appgroupwidget.data.RuleType
import com.example.appgroupwidget.data.SwitchRule
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

/**
 * Manages Play Services geofences for LOCATION rules. Each geofence's requestId encodes
 * "profileId:ruleId" so GeofenceBroadcastReceiver can look up which profile/rule to apply.
 * profileId is a generic string — this class doesn't care whether it belongs to an
 * app-shortcut profile or a live-widget profile, so it can be shared by both.
 */
class GeofenceManager(private val context: Context) {

    private val geofencingClient: GeofencingClient = LocationServices.getGeofencingClient(context)

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun rearmRules(profileId: String, rules: List<SwitchRule>) {
        if (!hasLocationPermission()) return
        rules.filter { it.type == RuleType.LOCATION && it.enabled }.forEach { rule ->
            addOrUpdateGeofence(profileId, rule)
        }
    }

    fun addOrUpdateGeofence(profileId: String, rule: SwitchRule) {
        if (rule.type != RuleType.LOCATION || !hasLocationPermission()) return

        val geofence = Geofence.Builder()
            .setRequestId(requestIdFor(profileId, rule.id))
            .setCircularRegion(rule.latitude, rule.longitude, rule.radiusMeters)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
            .setLoiteringDelay(30_000) // avoid flapping on brief pass-throughs
            .build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(geofence)
            .build()

        try {
            geofencingClient.addGeofences(request, geofencePendingIntent())
        } catch (e: SecurityException) {
            // Missing background location permission; geofence add will silently fail on some OEMs.
        }
    }

    fun removeGeofence(profileId: String, ruleId: String) {
        geofencingClient.removeGeofences(listOf(requestIdFor(profileId, ruleId)))
    }

    fun removeGeofences(profileId: String, ruleIds: List<String>) {
        val ids = ruleIds.map { requestIdFor(profileId, it) }
        if (ids.isNotEmpty()) geofencingClient.removeGeofences(ids)
    }

    private fun requestIdFor(profileId: String, ruleId: String) = "$profileId:$ruleId"

    private fun geofencePendingIntent(): PendingIntent {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        return PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }
}
