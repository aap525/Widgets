package com.example.appgroupwidget.data

import android.content.Context
import org.json.JSONObject
import java.util.UUID

class LiveWidgetProfileStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("live_widget_profiles", Context.MODE_PRIVATE)

    fun save(profile: LiveWidgetProfile) {
        prefs.edit()
            .putString(keyFor(profile.id), LiveWidgetJsonMapper.profileToJson(profile).toString())
            .apply()
    }

    fun load(profileId: String): LiveWidgetProfile? {
        val raw = prefs.getString(keyFor(profileId), null) ?: return null
        return try {
            LiveWidgetJsonMapper.profileFromJson(JSONObject(raw), profileId)
        } catch (e: Exception) {
            null
        }
    }

    fun loadOrCreateDefault(profileId: String, defaultName: String = "New Live Widget Profile"): LiveWidgetProfile {
        return load(profileId) ?: LiveWidgetProfile(id = profileId, name = defaultName).also { save(it) }
    }

    fun delete(profileId: String) {
        prefs.edit().remove(keyFor(profileId)).apply()
    }

    fun allProfiles(): List<LiveWidgetProfile> = allProfileIds().mapNotNull { load(it) }

    fun allProfileIds(): List<String> {
        return prefs.all.keys
            .filter { it.startsWith(PREFIX) }
            .map { it.removePrefix(PREFIX) }
    }

    fun newProfileId(): String = UUID.randomUUID().toString()
    fun newGroupId(): String = UUID.randomUUID().toString()
    fun newRuleId(): String = UUID.randomUUID().toString()

    private fun keyFor(profileId: String) = "$PREFIX$profileId"

    companion object {
        private const val PREFIX = "live_profile_"
    }
}
