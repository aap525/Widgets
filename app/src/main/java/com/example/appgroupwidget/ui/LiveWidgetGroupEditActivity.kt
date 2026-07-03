package com.example.appgroupwidget.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appgroupwidget.data.HostedWidget
import com.example.appgroupwidget.data.LiveWidgetGroup
import com.example.appgroupwidget.data.LiveWidgetProfileStore
import com.example.appgroupwidget.databinding.ActivityLiveWidgetGroupEditBinding
import com.example.appgroupwidget.widget.LiveWidgetHostManager

class LiveWidgetGroupEditActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLiveWidgetGroupEditBinding
    private lateinit var store: LiveWidgetProfileStore
    private lateinit var adapter: HostedWidgetListAdapter
    private var profileId: String = ""
    private var editingGroupId: String? = null
    private val currentWidgets = mutableListOf<HostedWidget>()

    private val pickerLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val data = result.data ?: return@registerForActivityResult
            val appWidgetId = data.getIntExtra(WidgetPickerActivity.EXTRA_APP_WIDGET_ID, -1)
            val providerPackage = data.getStringExtra(WidgetPickerActivity.EXTRA_PROVIDER_PACKAGE)
            val providerClass = data.getStringExtra(WidgetPickerActivity.EXTRA_PROVIDER_CLASS)
            val label = data.getStringExtra(WidgetPickerActivity.EXTRA_LABEL)
            if (appWidgetId != -1 && providerPackage != null && providerClass != null && label != null) {
                currentWidgets.add(HostedWidget(appWidgetId, providerPackage, providerClass, label))
                adapter.submitList(currentWidgets.toList())
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLiveWidgetGroupEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        store = LiveWidgetProfileStore(this)
        profileId = intent.getStringExtra(EXTRA_PROFILE_ID) ?: run { finish(); return }
        editingGroupId = intent.getStringExtra(EXTRA_GROUP_ID)

        val profile = store.loadOrCreateDefault(profileId)
        val existingGroup = profile.groups.find { it.id == editingGroupId }
        existingGroup?.let {
            binding.groupNameInput.setText(it.name)
            currentWidgets.addAll(it.widgets)
        }

        adapter = HostedWidgetListAdapter(onRemove = { widget -> removeWidget(widget) })
        binding.hostedWidgetsRecycler.layoutManager = LinearLayoutManager(this)
        binding.hostedWidgetsRecycler.adapter = adapter
        adapter.submitList(currentWidgets.toList())

        binding.addWidgetButton.setOnClickListener {
            pickerLauncher.launch(Intent(this, WidgetPickerActivity::class.java))
        }

        binding.cancelButton.setOnClickListener {
            // Release any widgets added during this session that we're not keeping
            // (only matters for newly-added ones not already saved in the group).
            finish()
        }
        binding.saveButton.setOnClickListener { saveGroup() }
    }

    private fun removeWidget(widget: HostedWidget) {
        currentWidgets.remove(widget)
        adapter.submitList(currentWidgets.toList())
        LiveWidgetHostManager.deleteAppWidgetId(this, widget.appWidgetId)
    }

    private fun saveGroup() {
        val name = binding.groupNameInput.text?.toString()?.trim().orEmpty()
        if (name.isEmpty()) {
            binding.groupNameInput.error = "Enter a name"
            return
        }
        if (currentWidgets.isEmpty()) {
            Toast.makeText(this, "Add at least one widget", Toast.LENGTH_SHORT).show()
            return
        }

        val profile = store.loadOrCreateDefault(profileId)
        val groupId = editingGroupId ?: store.newGroupId()
        val newGroup = LiveWidgetGroup(id = groupId, name = name, widgets = currentWidgets.toList())

        val newGroups = if (editingGroupId != null) {
            profile.groups.map { if (it.id == groupId) newGroup else it }
        } else {
            profile.groups + newGroup
        }

        val newActive = profile.activeGroupId ?: groupId
        store.save(profile.copy(groups = newGroups, activeGroupId = newActive))
        finish()
    }

    companion object {
        const val EXTRA_PROFILE_ID = "extra_profile_id"
        const val EXTRA_GROUP_ID = "extra_group_id"
    }
}
