package com.example.appgroupwidget.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Manual JSON mapping using org.json (built into Android, no extra deps needed).
 */
object JsonMapper {

    fun appToJson(app: AppShortcut): JSONObject = JSONObject().apply {
        put("packageName", app.packageName)
        put("activityClassName", app.activityClassName)
        put("label", app.label)
    }

    fun appFromJson(o: JSONObject): AppShortcut = AppShortcut(
        packageName = o.getString("packageName"),
        activityClassName = o.getString("activityClassName"),
        label = o.getString("label")
    )

    fun groupToJson(group: AppGroup): JSONObject = JSONObject().apply {
        put("id", group.id)
        put("name", group.name)
        put("apps", JSONArray(group.apps.map { appToJson(it) }))
    }

    fun groupFromJson(o: JSONObject): AppGroup {
        val appsArr = o.getJSONArray("apps")
        val apps = (0 until appsArr.length()).map { appFromJson(appsArr.getJSONObject(it)) }
        return AppGroup(
            id = o.getString("id"),
            name = o.getString("name"),
            apps = apps
        )
    }

    fun ruleToJson(rule: SwitchRule): JSONObject = JSONObject().apply {
        put("id", rule.id)
        put("type", rule.type.name)
        put("targetGroupId", rule.targetGroupId)
        put("startMinuteOfDay", rule.startMinuteOfDay)
        put("endMinuteOfDay", rule.endMinuteOfDay)
        put("daysOfWeek", JSONArray(rule.daysOfWeek.toList()))
        put("latitude", rule.latitude)
        put("longitude", rule.longitude)
        put("radiusMeters", rule.radiusMeters)
        put("locationLabel", rule.locationLabel)
        put("enabled", rule.enabled)
    }

    fun ruleFromJson(o: JSONObject): SwitchRule {
        val daysArr = o.getJSONArray("daysOfWeek")
        val days = (0 until daysArr.length()).map { daysArr.getInt(it) }.toSet()
        return SwitchRule(
            id = o.getString("id"),
            type = RuleType.valueOf(o.getString("type")),
            targetGroupId = o.getString("targetGroupId"),
            startMinuteOfDay = o.optInt("startMinuteOfDay", 0),
            endMinuteOfDay = o.optInt("endMinuteOfDay", 0),
            daysOfWeek = days,
            latitude = o.optDouble("latitude", 0.0),
            longitude = o.optDouble("longitude", 0.0),
            radiusMeters = o.optDouble("radiusMeters", 150.0).toFloat(),
            locationLabel = o.optString("locationLabel", ""),
            enabled = o.optBoolean("enabled", true)
        )
    }

    fun appearanceToJson(a: WidgetAppearance): JSONObject = JSONObject().apply {
        put("backgroundType", a.backgroundType.name)
        put("color1", a.color1)
        put("color2", a.color2)
        put("opacityPercent", a.opacityPercent)
        put("pattern", a.pattern.name)
        put("cornerRadiusDp", a.cornerRadiusDp)
    }

    fun appearanceFromJson(o: JSONObject?): WidgetAppearance {
        if (o == null) return WidgetAppearance()
        return WidgetAppearance(
            backgroundType = try {
                BackgroundType.valueOf(o.optString("backgroundType", "SOLID"))
            } catch (e: Exception) { BackgroundType.SOLID },
            color1 = o.optInt("color1", 0xFF1E1E2E.toInt()),
            color2 = o.optInt("color2", 0xFF3A3A5C.toInt()),
            opacityPercent = o.optInt("opacityPercent", 80),
            pattern = try {
                PatternType.valueOf(o.optString("pattern", "NONE"))
            } catch (e: Exception) { PatternType.NONE },
            cornerRadiusDp = o.optInt("cornerRadiusDp", 16)
        )
    }

    fun profileToJson(profile: Profile): JSONObject = JSONObject().apply {
        put("id", profile.id)
        put("name", profile.name)
        put("groups", JSONArray(profile.groups.map { groupToJson(it) }))
        put("rules", JSONArray(profile.rules.map { ruleToJson(it) }))
        put("appearance", appearanceToJson(profile.appearance))
        put("showManualButton", profile.showManualButton)
        put("activeGroupId", profile.activeGroupId ?: JSONObject.NULL)
        put("manualOverride", profile.manualOverride)
    }

    fun profileFromJson(o: JSONObject, id: String): Profile {
        val groupsArr = o.getJSONArray("groups")
        val groups = (0 until groupsArr.length()).map { groupFromJson(groupsArr.getJSONObject(it)) }
        val rulesArr = o.optJSONArray("rules") ?: JSONArray()
        val rules = (0 until rulesArr.length()).map { ruleFromJson(rulesArr.getJSONObject(it)) }
        val activeId = if (o.isNull("activeGroupId")) null else o.optString("activeGroupId", null)
        return Profile(
            id = id,
            name = o.optString("name", "Profile"),
            groups = groups,
            rules = rules,
            appearance = appearanceFromJson(o.optJSONObject("appearance")),
            showManualButton = o.optBoolean("showManualButton", true),
            activeGroupId = activeId,
            manualOverride = o.optBoolean("manualOverride", false)
        )
    }
}
