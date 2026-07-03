package com.example.appgroupwidget.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appgroupwidget.data.LiveWidgetProfileStore
import com.example.appgroupwidget.databinding.ActivityLiveWidgetProfileEditBinding
import com.example.appgroupwidget.location.GeofenceManager
import com.example.appgroupwidget.schedule.TimeRuleScheduler
import com.example.appgroupwidget.widget.LiveWidgetHostManager

class LiveWidgetProfileEditActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLiveWidgetProfileEditBinding
    private lateinit var store: LiveWidgetProfileStore
    private var profileId: String = ""

    private lateinit var groupsAdapter: LiveWidgetGroupListAdapter
    private lateinit var rulesAdapter: RuleListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLiveWidgetProfileEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        store = LiveWidgetProfileStore(this)
        profileId = intent.getStringExtra(EXTRA_PROFILE_ID) ?: run { finish(); return }

        groupsAdapter = LiveWidgetGroupListAdapter(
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
        binding.openDashboardButton.setOnClickListener { openDashboard() }
        binding.doneButton.setOnClickListener { finishEditing() }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val profile = store.loadOrCreateDefault(profileId)
        if (binding.profileNameInput.text.isNullOrBlank()) {
            binding.profileNameInput.setText(profile.name)
        }
        groupsAdapter.submitList(profile.groups)
        rulesAdapter.submitList(profile.rules, profile.groups.associate { it.id to it.name })
        binding.showManualButtonCheckbox.isChecked = profile.showManualButton
    }

    private fun openGroupEditor(groupId: String?) {
        val intent = Intent(this, LiveWidgetGroupEditActivity::class.java).apply {
            putExtra(LiveWidgetGroupEditActivity.EXTRA_PROFILE_ID, profileId)
            groupId?.let { putExtra(LiveWidgetGroupEditActivity.EXTRA_GROUP_ID, it) }
        }
        startActivity(intent)
    }

    private fun openRuleEditor(ruleId: String?) {
        val profile = store.loadOrCreateDefault(profileId)
        if (profile.groups.isEmpty()) {
            android.widget.Toast.makeText(this, "Create a widget group first", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(this, LiveWidgetRuleEditActivity::class.java).apply {
            putExtra(LiveWidgetRuleEditActivity.EXTRA_PROFILE_ID, profileId)
            ruleId?.let { putExtra(LiveWidgetRuleEditActivity.EXTRA_RULE_ID, it) }
        }
        startActivity(intent)
    }

    private fun openDashboard() {
        saveCurrentState()
        val intent = Intent(this, LiveWidgetDashboardActivity::class.java).apply {
            putExtra(LiveWidgetDashboardActivity.EXTRA_PROFILE_ID, profileId)
        }
        startActivity(intent)
    }

    private fun deleteGroup(groupId: String) {
        val profile = store.loadOrCreateDefault(profileId)
        val group = profile.groups.find { it.id == groupId }
        group?.widgets?.forEach { LiveWidgetHostManager.deleteAppWidgetId(this, it.appWidgetId) }

        val newGroups = profile.groups.filterNot { it.id == groupId }
        val newRules = profile.rules.filterNot { it.targetGroupId == groupId }
        val newActive = if (profile.activeGroupId == groupId) newGroups.firstOrNull()?.id else profile.activeGroupId
        store.save(profile.copy(groups = newGroups, rules = newRules, activeGroupId = newActive))
        refresh()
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

    private fun saveCurrentState() {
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
    }

    private fun finishEditing() {
        saveCurrentState()
        finish()
    }

    companion object {
        const val EXTRA_PROFILE_ID = "extra_profile_id"
    }
}
