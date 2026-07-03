package com.example.appgroupwidget.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.appgroupwidget.data.RuleType
import com.example.appgroupwidget.data.SwitchRule
import java.util.Calendar

/**
 * Schedules exact alarms for each TIME rule's start minute, on each selected day of week.
 * Alarms are keyed by profileId (a generic string id — could belong to an app-shortcut
 * profile OR a live-widget profile; this class doesn't care which). Firing an alarm just
 * broadcasts (profileId, ruleId); TimeRuleReceiver figures out which kind of profile it is
 * and what to do about it.
 *
 * This class intentionally has no dependency on any specific profile storage — callers pass
 * in the rules to (re)schedule directly, so it can be shared across different profile types.
 */
class TimeRuleScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun rearmRules(profileId: String, rules: List<SwitchRule>) {
        rules.filter { it.type == RuleType.TIME && it.enabled }.forEach { rule ->
            scheduleRule(profileId, rule)
        }
    }

    fun scheduleRule(profileId: String, rule: SwitchRule) {
        if (rule.type != RuleType.TIME) return
        cancelRule(profileId, rule.id) // clear any previous alarms for this rule first
        for (day in rule.daysOfWeek) {
            scheduleOneDay(profileId, rule, day)
        }
    }

    private fun scheduleOneDay(profileId: String, rule: SwitchRule, dayOfWeek: Int) {
        val triggerTime = nextTriggerTimeMillis(dayOfWeek, rule.startMinuteOfDay)

        val intent = Intent(context, TimeRuleReceiver::class.java).apply {
            putExtra(EXTRA_PROFILE_ID, profileId)
            putExtra(EXTRA_RULE_ID, rule.id)
            putExtra(EXTRA_DAY_OF_WEEK, dayOfWeek)
            action = ACTION_PREFIX + profileId + "_" + rule.id + "_" + dayOfWeek
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode(profileId, rule.id, dayOfWeek),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
        } catch (e: SecurityException) {
            // Exact-alarm permission not granted (rare on 12+); fall back to inexact
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
        }
    }

    fun cancelRule(profileId: String, ruleId: String) {
        for (day in Calendar.SUNDAY..Calendar.SATURDAY) {
            val intent = Intent(context, TimeRuleReceiver::class.java).apply {
                action = ACTION_PREFIX + profileId + "_" + ruleId + "_" + day
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context, requestCode(profileId, ruleId, day), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        }
    }

    fun cancelRules(profileId: String, ruleIds: List<String>) {
        ruleIds.forEach { cancelRule(profileId, it) }
    }

    /** Computes the next occurrence (in millis) of the given day-of-week + minute-of-day, at least a few seconds in the future. */
    private fun nextTriggerTimeMillis(dayOfWeek: Int, minuteOfDay: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, dayOfWeek)
            set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
            set(Calendar.MINUTE, minuteOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.before(now) || target.timeInMillis - now.timeInMillis < 5000) {
            target.add(Calendar.DAY_OF_YEAR, 7)
        }
        return target.timeInMillis
    }

    private fun requestCode(profileId: String, ruleId: String, day: Int): Int =
        (profileId + ruleId + day).hashCode()

    companion object {
        const val EXTRA_PROFILE_ID = "extra_profile_id"
        const val EXTRA_RULE_ID = "extra_rule_id"
        const val EXTRA_DAY_OF_WEEK = "extra_day_of_week"
        const val ACTION_PREFIX = "com.example.appgroupwidget.TIME_RULE_"
    }
}
