package com.example.appgroupwidget.widget

import android.content.Context
import android.content.Intent

/**
 * Since the live-widget dashboard is a regular Activity (not a home-screen widget that
 * the OS keeps updated for us), something needs to tell it "your profile just changed"
 * if it happens to be open when a time/location rule fires or the user cycles manually.
 * This sends an app-internal broadcast (restricted to our own package) for that purpose.
 */
object LiveWidgetUpdateBroadcaster {
    const val ACTION_PROFILE_CHANGED = "com.example.appgroupwidget.LIVE_WIDGET_PROFILE_CHANGED"
    const val EXTRA_PROFILE_ID = "extra_profile_id"

    fun notifyProfileChanged(context: Context, profileId: String) {
        val intent = Intent(ACTION_PROFILE_CHANGED).apply {
            putExtra(EXTRA_PROFILE_ID, profileId)
            setPackage(context.packageName) // keep this broadcast internal to our own app
        }
        context.sendBroadcast(intent)
    }
}
