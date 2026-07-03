package com.example.appgroupwidget.ui

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appgroupwidget.data.ProfileStore
import com.example.appgroupwidget.databinding.ActivityProfileEditBinding
import com.example.appgroupwidget.location.GeofenceManager
import com.example.appgroupwidget.schedule.TimeRuleScheduler
import com.example.appgroupwidget.widget.AppGroupWidgetProvider

/**
 * Edits ONE profile's groups, rules, widget settings, and appearance.
 * If EXTRA_APPWIDGET_ID is present, we arrived here via the widget-placement flow and
 * "Done" finalizes that specific widget. If absent, we arrived from ProfileListActivity's
 * management mode and "Done" just saves and returns.
 */
class ProfileEditActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileEditBinding
    private lateinit var store: ProfileStore
    private var profileId: String = ""
    private var widgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    private lateinit var groupsAdapter: GroupListAdapter
    private lateinit var rulesAdapter: RuleListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        store = ProfileStore(this)
        profileId = intent.getStringExtra(EXTRA_PROFILE_ID) ?: run { finish(); return }
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)

        groupsAdapter = GroupListAdapter(
            onClick = { group -> openGroupEditor(group.id) },
            onDelete = { group -> deleteGroup(group.id) }
        )
        binding.groupsRecycler.layoutManager = LinearLayoutManager(this)
        binding.groupsRecycler.adapter = groupsAdapter

        rulesAdapter = RuleListAdapter(
            onClick = { rule -> openRuleEditor(rule.id) },
            onDelete = { rule -> deleteRule(rule.id) }
        )
        binding.rulesRecycler.layoutManager = LinearLayoutManager(this)
        binding.rulesRecycler.adapter = rulesAdapter

        binding.addGroupButton.setOnClickListener { openGroupEditor(null) }
        binding.addRuleButton.setOnClickListener { openRuleEditor(null) }
        binding.customizeAppearanceButton.setOnClickListener { openAppearanceEditor() }
        binding.doneButton.setOnClickListener { finishEditing() }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val profile = store.loadOrCreateDefault(profileId)
        // Only set the name field text if the user isn't actively mid-edit (avoid cursor jump);
        // simplest safe approach: set it once when empty, otherwise leave user's typing alone.
        if (binding.profileNameInput.text.isNullOrBlank()) {
            binding.profileNameInput.setText(profile.name)
        }
        groupsAdapter.submitList(profile.groups)
        rulesAdapter.submitList(profile.rules, profile.groups.associate { it.id to it.name })
        binding.showManualButtonCheckbox.isChecked = profile.showManualButton
    }

    private fun openGroupEditor(groupId: String?) {
        val intent = Intent(this, GroupEditActivity::class.java).apply {
            putExtra(GroupEditActivity.EXTRA_PROFILE_ID, profileId)
            groupId?.let { putExtra(GroupEditActivity.EXTRA_GROUP_ID, it) }
        }
        startActivity(intent)
    }

    private fun openRuleEditor(ruleId: String?) {
        val profile = store.loadOrCreateDefault(profileId)
        if (profile.groups.isEmpty()) {
            android.widget.Toast.makeText(this, "Create a group first", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(this, RuleEditActivity::class.java).apply {
            putExtra(RuleEditActivity.EXTRA_PROFILE_ID, profileId)
            ruleId?.let { putExtra(RuleEditActivity.EXTRA_RULE_ID, it) }
        }
        startActivity(intent)
    }

    private fun openAppearanceEditor() {
        val intent = Intent(this, AppearanceEditActivity::class.java).apply {
            putExtra(AppearanceEditActivity.EXTRA_PROFILE_ID, profileId)
        }
        startActivity(intent)
    }

    private fun deleteGroup(groupId: String) {
        val profile = store.loadOrCreateDefault(profileId)
        val newGroups = profile.groups.filterNot { it.id == groupId }
        val newRules = profile.rules.filterNot { it.targetGroupId == groupId }
        val newActive = if (profile.activeGroupId == groupId) newGroups.firstOrNull()?.id else profile.activeGroupId
        store.save(profile.copy(groups = newGroups, rules = newRules, activeGroupId = newActive))
        refresh()
        AppGroupWidgetProvider.renderAllForProfile(this, profileId)
    }

    private fun deleteRule(ruleId: String) {
        val profile = store.loadOrCreateDefault(profileId)
        val rule = profile.rules.find { it.id == ruleId }
        store.save(profile.copy(rules = profile.rules.filterNot { it.id == ruleId }))
        if (rule != null) {
            TimeRuleScheduler(this).cancelRule(profileId, rule.id)
            GeofenceManager(this).removeGeofence(profileId, rule.id)
        }
        refresh()
    }

    private fun finishEditing() {
        val profile = store.loadOrCreateDefault(profileId)
        val name = binding.profileNameInput.text?.toString()?.trim()?.ifBlank { profile.name } ?: profile.name
        val activeId = profile.activeGroupId ?: profile.groups.firstOrNull()?.id

        store.save(
            profile.copy(
                name = name,
                activeGroupId = activeId,
                showManualButton = binding.showManualButtonCheckbox.isChecked
            )
        )

        TimeRuleScheduler(this).rearmRules(profileId, profile.rules)
        GeofenceManager(this).rearmRules(profileId, profile.rules)
        AppGroupWidgetProvider.renderAllForProfile(this, profileId)

        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            setResult(RESULT_OK, resultValue)
        }
        finish()
    }

    companion object {
        const val EXTRA_PROFILE_ID = "extra_profile_id"
    }
}
