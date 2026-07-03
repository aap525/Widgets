package com.example.appgroupwidget.data

import android.content.Context
import org.json.JSONObject
import java.util.UUID

/**
 * Persists Profile objects, one per profile, in SharedPreferences.
 * A profile can be shared by multiple widget instances (see WidgetBindingStore),
 * which is what makes "synced widgets" possible: they all read/write the same Profile.
 */
class ProfileStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("profiles", Context.MODE_PRIVATE)

    fun save(profile: Profile) {
        prefs.edit()
            .putString(keyFor(profile.id), JsonMapper.profileToJson(profile).toString())
            .apply()
    }

    fun load(profileId: String): Profile? {
        val raw = prefs.getString(keyFor(profileId), null) ?: return null
        return try {
            JsonMapper.profileFromJson(JSONObject(raw), profileId)
        } catch (e: Exception) {
            null
        }
    }

    fun loadOrCreateDefault(profileId: String, defaultName: String = "New Profile"): Profile {
        return load(profileId) ?: Profile(id = profileId, name = defaultName).also { save(it) }
    }

    fun delete(profileId: String) {
        prefs.edit().remove(keyFor(profileId)).apply()
    }

    fun allProfiles(): List<Profile> {
        return allProfileIds().mapNotNull { load(it) }
    }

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
        private const val PREFIX = "profile_"
    }
}
