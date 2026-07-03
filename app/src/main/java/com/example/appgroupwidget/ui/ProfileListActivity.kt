package com.example.appgroupwidget.ui

import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appgroupwidget.R
import com.example.appgroupwidget.data.Profile
import com.example.appgroupwidget.data.ProfileStore
import com.example.appgroupwidget.data.WidgetBindingStore
import com.example.appgroupwidget.databinding.ActivityProfileListBinding

/**
 * Two modes, based on whether we were launched to configure a specific widget:
 *  - Picker mode (EXTRA_APPWIDGET_ID present): choose an existing profile to bind this widget
 *    to (this is what makes "synced widgets" possible — pick the same profile for several
 *    widgets and they'll all show/switch together), or create a new one.
 *  - Management mode (no widgetId, launched from the home-screen app icon): browse, edit,
 *    rename, and delete profiles, independent of any specific widget placement.
 */
class ProfileListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileListBinding
    private lateinit var store: ProfileStore
    private lateinit var bindingStore: WidgetBindingStore
    private lateinit var adapter: ProfileListAdapter
    private var widgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    private val isPickerMode get() = widgetId != AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        store = ProfileStore(this)
        bindingStore = WidgetBindingStore(this)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)

        if (!isPickerMode) {
            binding.profileListTitle.text = getString(R.string.your_profiles)
            binding.profileListSubtitle.text = getString(R.string.manage_profiles_subtitle)
        }

        val actionLabel = if (isPickerMode) R.string.select else R.string.edit
        adapter = ProfileListAdapter(
            actionLabelRes = actionLabel,
            showDelete = !isPickerMode,
            widgetCountFor = { profileId -> bindingStore.widgetIdsForProfile(profileId).size },
            onAction = { profile -> onProfileChosen(profile.id) },
            onDelete = { profile -> confirmDelete(profile) }
        )
        binding.profilesRecycler.layoutManager = LinearLayoutManager(this)
        binding.profilesRecycler.adapter = adapter

        binding.createProfileButton.setOnClickListener { promptCreateProfile() }

        if (isPickerMode) {
            binding.liveWidgetDashboardsButton.visibility = android.view.View.GONE
        } else {
            binding.liveWidgetDashboardsButton.setOnClickListener {
                startActivity(Intent(this, LiveWidgetProfileListActivity::class.java))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        adapter.submitList(store.allProfiles().sortedBy { it.name.lowercase() })
    }

    private fun onProfileChosen(profileId: String) {
        if (isPickerMode) {
            bindingStore.bind(widgetId, profileId)
        }
        val intent = Intent(this, ProfileEditActivity::class.java).apply {
            putExtra(ProfileEditActivity.EXTRA_PROFILE_ID, profileId)
            if (isPickerMode) putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
        if (isPickerMode) {
            editLauncher.launch(intent)
        } else {
            startActivity(intent)
        }
    }

    private val editLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            setResult(RESULT_OK, result.data)
        } else {
            setResult(RESULT_CANCELED)
        }
        finish()
    }

    private fun promptCreateProfile() {
        val input = EditText(this).apply {
            hint = getString(R.string.profile_name_hint)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.create_new_profile)
            .setView(input)
            .setPositiveButton(R.string.save) { _, _ ->
                val name = input.text?.toString()?.trim().orEmpty().ifBlank { getString(R.string.default_profile_name) }
                val newId = store.newProfileId()
                store.save(Profile(id = newId, name = name))
                onProfileChosen(newId)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun confirmDelete(profile: Profile) {
        val linkedCount = bindingStore.widgetIdsForProfile(profile.id).size
        val message = if (linkedCount > 0) {
            getString(R.string.delete_profile_warning_linked, linkedCount)
        } else {
            getString(R.string.delete_profile_warning)
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_profile_title, profile.name))
            .setMessage(message)
            .setPositiveButton(R.string.delete) { _, _ ->
                val ruleIds = profile.rules.map { it.id }
                com.example.appgroupwidget.schedule.TimeRuleScheduler(this).cancelRules(profile.id, ruleIds)
                com.example.appgroupwidget.location.GeofenceManager(this).removeGeofences(profile.id, ruleIds)
                store.delete(profile.id)
                Toast.makeText(this, R.string.profile_deleted, Toast.LENGTH_SHORT).show()
                adapter.submitList(store.allProfiles().sortedBy { it.name.lowercase() })
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
