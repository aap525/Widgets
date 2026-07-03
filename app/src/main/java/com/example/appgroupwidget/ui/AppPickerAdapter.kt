package com.example.appgroupwidget.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appgroupwidget.data.InstalledApp
import com.example.appgroupwidget.databinding.ItemAppRowBinding

class AppPickerAdapter(
    private val onToggle: (InstalledApp, Boolean) -> Unit
) : RecyclerView.Adapter<AppPickerAdapter.ViewHolder>() {

    private var allApps: List<InstalledApp> = emptyList()
    private var filtered: List<InstalledApp> = emptyList()
    private var selectedKeys: MutableSet<String> = mutableSetOf()

    fun submitApps(apps: List<InstalledApp>, selected: Set<String>) {
        allApps = apps
        filtered = apps
        selectedKeys = selected.toMutableSet()
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        filtered = if (query.isBlank()) {
            allApps
        } else {
            allApps.filter { it.label.contains(query, ignoreCase = true) }
        }
        notifyDataSetChanged()
    }

    fun selectedApps(): List<InstalledApp> =
        allApps.filter { keyOf(it) in selectedKeys }

    private fun keyOf(app: InstalledApp) = "${app.packageName}/${app.activityClassName}"

    inner class ViewHolder(val binding: ItemAppRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAppRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val app = filtered[position]
        val key = keyOf(app)
        holder.binding.appLabel.text = app.label
        holder.binding.appIcon.setImageDrawable(app.icon)
        holder.binding.appCheckbox.isChecked = key in selectedKeys

        holder.binding.root.setOnClickListener {
            val nowChecked = key !in selectedKeys
            if (nowChecked) selectedKeys.add(key) else selectedKeys.remove(key)
            holder.binding.appCheckbox.isChecked = nowChecked
            onToggle(app, nowChecked)
        }
    }

    override fun getItemCount(): Int = filtered.size
}
