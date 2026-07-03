package com.example.appgroupwidget.data

import org.json.JSONArray
import org.json.JSONObject

object LiveWidgetJsonMapper {

    fun hostedWidgetToJson(w: HostedWidget): JSONObject = JSONObject().apply {
        put("appWidgetId", w.appWidgetId)
        put("providerPackage", w.providerPackage)
        put("providerClassName", w.providerClassName)
        put("label", w.label)
    }

    fun hostedWidgetFromJson(o: JSONObject): HostedWidget = HostedWidget(
        appWidgetId = o.getInt("appWidgetId"),
        providerPackage = o.getString("providerPackage"),
        providerClassName = o.getString("providerClassName"),
        label = o.getString("label")
    )

    fun groupToJson(group: LiveWidgetGroup): JSONObject = JSONObject().apply {
        put("id", group.id)
        put("name", group.name)
        put("widgets", JSONArray(group.widgets.map { hostedWidgetToJson(it) }))
    }

    fun groupFromJson(o: JSONObject): LiveWidgetGroup {
        val arr = o.getJSONArray("widgets")
        val widgets = (0 until arr.length()).map { hostedWidgetFromJson(arr.getJSONObject(it)) }
        return LiveWidgetGroup(id = o.getString("id"), name = o.getString("name"), widgets = widgets)
    }

    fun profileToJson(profile: LiveWidgetProfile): JSONObject = JSONObject().apply {
        put("id", profile.id)
        put("name", profile.name)
        put("groups", JSONArray(profile.groups.map { groupToJson(it) }))
        put("rules", JSONArray(profile.rules.map { JsonMapper.ruleToJson(it) }))
        put("showManualButton", profile.showManualButton)
        put("activeGroupId", profile.activeGroupId ?: JSONObject.NULL)
        put("manualOverride", profile.manualOverride)
    }

    fun profileFromJson(o: JSONObject, id: String): LiveWidgetProfile {
        val groupsArr = o.getJSONArray("groups")
        val groups = (0 until groupsArr.length()).map { groupFromJson(groupsArr.getJSONObject(it)) }
        val rulesArr = o.optJSONArray("rules") ?: JSONArray()
        val rules = (0 until rulesArr.length()).map { JsonMapper.ruleFromJson(rulesArr.getJSONObject(it)) }
        val activeId = if (o.isNull("activeGroupId")) null else o.optString("activeGroupId", null)
        return LiveWidgetProfile(
            id = id,
            name = o.optString("name", "Live Widget Profile"),
            groups = groups,
            rules = rules,
            showManualButton = o.optBoolean("showManualButton", true),
            activeGroupId = activeId,
            manualOverride = o.optBoolean("manualOverride", false)
        )
    }
}
