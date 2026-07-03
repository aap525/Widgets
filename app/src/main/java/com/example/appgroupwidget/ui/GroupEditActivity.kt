package com.example.appgroupwidget.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appgroupwidget.data.AppGroup
import com.example.appgroupwidget.data.InstalledAppsProvider
import com.example.appgroupwidget.data.ProfileStore
import com.example.appgroupwidget.databinding.ActivityGroupEditBinding
import com.example.appgroupwidget.widget.AppGroupWidgetProvider

class GroupEditActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGroupEditBinding
    private lateinit var store: ProfileStore
    private lateinit var adapter: AppPickerAdapter
    private var profileId: String = ""
    private var editingGroupId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGroupEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        store = ProfileStore(this)
        profileId = intent.getStringExtra(EXTRA_PROFILE_ID) ?: run { finish(); return }
        editingGroupId = intent.getStringExtra(EXTRA_GROUP_ID)

        val profile = store.loadOrCreateDefault(profileId)
        val existingGroup = profile.groups.find { it.id == editingGroupId }
        val preselected = existingGroup?.apps?.map { "${it.packageName}/${it.activityClassName}" }?.toSet() ?: emptySet()

        existingGroup?.let { binding.groupNameInput.setText(it.name) }

        adapter = AppPickerAdapter(onToggle = { _, _ -> })
        binding.appsRecycler.layoutManager = LinearLayoutManager(this)
        binding.appsRecycler.adapter = adapter

        // Loading installed apps can take a moment on devices with many apps; do it off the main thread.
        Thread {
            val apps = InstalledAppsProvider.getLaunchableApps(this)
            runOnUiThread {
                adapter.submitApps(apps, preselected)
            }
        }.start()

        binding.appSearchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                adapter.filter(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.cancelButton.setOnClickListener { finish() }
        binding.saveButton.setOnClickListener { saveGroup() }
    }

    private fun saveGroup() {
        val name = binding.groupNameInput.text?.toString()?.trim().orEmpty()
        if (name.isEmpty()) {
            binding.groupNameInput.error = "Enter a name"
            return
        }
        val selected = adapter.selectedApps().map { InstalledAppsProvider.toShortcut(it) }
        if (selected.isEmpty()) {
            android.widget.Toast.makeText(this, "Select at least one app", android.widget.Toast.LENGTH_SHORT).show()
            return
        }

        val profile = store.loadOrCreateDefault(profileId)
        val groupId = editingGroupId ?: store.newGroupId()
        val newGroup = AppGroup(id = groupId, name = name, apps = selected)

        val newGroups = if (editingGroupId != null) {
            profile.groups.map { if (it.id == groupId) newGroup else it }
        } else {
            profile.groups + newGroup
        }

        val newActive = profile.activeGroupId ?: groupId
        store.save(profile.copy(groups = newGroups, activeGroupId = newActive))
        AppGroupWidgetProvider.renderAllForProfile(this, profileId)
        finish()
    }

    companion object {
        const val EXTRA_PROFILE_ID = "extra_profile_id"
        const val EXTRA_GROUP_ID = "extra_group_id"
    }
}
