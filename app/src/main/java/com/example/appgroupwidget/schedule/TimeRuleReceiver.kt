package com.example.appgroupwidget.schedule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.appgroupwidget.data.LiveWidgetProfileStore
import com.example.appgroupwidget.data.ProfileStore
import com.example.appgroupwidget.widget.AppGroupWidgetProvider
import com.example.appgroupwidget.widget.LiveWidgetUpdateBroadcaster

class TimeRuleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val profileId = intent.getStringExtra(TimeRuleScheduler.EXTRA_PROFILE_ID) ?: return
        val ruleId = intent.getStringExtra(TimeRuleScheduler.EXTRA_RULE_ID) ?: return
        val dayOfWeek = intent.getIntExtra(TimeRuleScheduler.EXTRA_DAY_OF_WEEK, -1)

        // A profileId belongs to exactly one of the two profile "kinds" — try the
        // app-shortcut widget store first, then the live-widget dashboard store.
        val appGroupStore = ProfileStore(context)
        val appGroupProfile = appGroupStore.load(profileId)

        if (appGroupProfile != null) {
            val rule = appGroupProfile.rules.find { it.id == ruleId }
            if (rule != null && rule.enabled) {
                appGroupStore.save(appGroupProfile.copy(activeGroupId = rule.targetGroupId, manualOverride = false))
                AppGroupWidgetProvider.renderAllForProfile(context, profileId)
            }
            if (rule != null && dayOfWeek != -1) {
                TimeRuleScheduler(context).scheduleRule(profileId, rule)
            }
            return
        }

        val liveStore = LiveWidgetProfileStore(context)
        val liveProfile = liveStore.load(profileId)
        if (liveProfile != null) {
            val rule = liveProfile.rules.find { it.id == ruleId }
            if (rule != null && rule.enabled) {
                liveStore.save(liveProfile.copy(activeGroupId = rule.targetGroupId, manualOverride = false))
                LiveWidgetUpdateBroadcaster.notifyProfileChanged(context, profileId)
            }
            if (rule != null && dayOfWeek != -1) {
                TimeRuleScheduler(context).scheduleRule(profileId, rule)
            }
        }
    }
}
