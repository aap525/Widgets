package com.example.appgroupwidget.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appgroupwidget.R
import com.example.appgroupwidget.data.LiveWidgetProfile
import com.example.appgroupwidget.data.LiveWidgetProfileStore
import com.example.appgroupwidget.databinding.ActivityProfileListBinding
import com.example.appgroupwidget.location.GeofenceManager
import com.example.appgroupwidget.schedule.TimeRuleScheduler
import com.example.appgroupwidget.widget.LiveWidgetHostManager

/**
 * Lists live-widget dashboard profiles. Tapping one opens ProfileEdit-equivalent
 * (LiveWidgetProfileEditActivity) to manage its groups/rules, from which you can also
 * jump straight into the live dashboard itself.
 */
class LiveWidgetProfileListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileListBinding
    private lateinit var store: LiveWidgetProfileStore
    private lateinit var adapter: LiveWidgetProfileListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        store = LiveWidgetProfileStore(this)

        binding.profileListTitle.text = getString(R.string.live_widget_dashboards)
        binding.profileListSubtitle.text = getString(R.string.live_widget_dashboards_subtitle)

        adapter = LiveWidgetProfileListAdapter(
            actionLabelRes = R.string.edit,
            showDelete = true,
            onAction = { profile -> openEditor(profile.id) },
            onDelete = { profile -> confirmDelete(profile) }
        )
        binding.profilesRecycler.layoutManager = LinearLayoutManager(this)
        binding.profilesRecycler.adapter = adapter

        binding.createProfileButton.text = getString(R.string.create_new_dashboard)
        binding.createProfileButton.setOnClickListener { promptCreateProfile() }
    }

    override fun onResume() {
        super.onResume()
        adapter.submitList(store.allProfiles().sortedBy { it.name.lowercase() })
    }

    private fun openEditor(profileId: String) {
        val intent = Intent(this, LiveWidgetProfileEditActivity::class.java).apply {
            putExtra(LiveWidgetProfileEditActivity.EXTRA_PROFILE_ID, profileId)
        }
        startActivity(intent)
    }

    private fun promptCreateProfile() {
        val input = EditText(this).apply {
            hint = getString(R.string.profile_name_hint)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.create_new_dashboard)
            .setView(input)
            .setPositiveButton(R.string.save) { _, _ ->
                val name = input.text?.toString()?.trim().orEmpty().ifBlank { getString(R.string.default_profile_name) }
                val newId = store.newProfileId()
                store.save(LiveWidgetProfile(id = newId, name = name))
                openEditor(newId)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun confirmDelete(profile: LiveWidgetProfile) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_profile_title, profile.name))
            .setMessage(R.string.delete_dashboard_warning)
            .setPositiveButton(R.string.delete) { _, _ ->
                val ruleIds = profile.rules.map { it.id }
                TimeRuleScheduler(this).cancelRules(profile.id, ruleIds)
                GeofenceManager(this).removeGeofences(profile.id, ruleIds)
                // Release every hosted widget id this profile owned so the OS can reclaim them.
                profile.groups.flatMap { it.widgets }.forEach { widget ->
                    LiveWidgetHostManager.deleteAppWidgetId(this, widget.appWidgetId)
                }
                store.delete(profile.id)
                Toast.makeText(this, R.string.profile_deleted, Toast.LENGTH_SHORT).show()
                adapter.submitList(store.allProfiles().sortedBy { it.name.lowercase() })
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
