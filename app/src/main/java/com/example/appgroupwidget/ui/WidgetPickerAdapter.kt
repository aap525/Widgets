package com.example.appgroupwidget.ui

import android.appwidget.AppWidgetProviderInfo
import android.content.pm.PackageManager
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appgroupwidget.databinding.ItemWidgetPickerRowBinding

data class PickableWidget(
    val info: AppWidgetProviderInfo,
    val label: String,
    val appName: String
)

class WidgetPickerAdapter(
    private val packageManager: PackageManager,
    private val onPick: (PickableWidget) -> Unit
) : RecyclerView.Adapter<WidgetPickerAdapter.ViewHolder>() {

    private var items: List<PickableWidget> = emptyList()

    fun submitList(newItems: List<PickableWidget>) {
        items = newItems
        notifyDataSetChanged()
    }

    inner class ViewHolder(val binding: ItemWidgetPickerRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemWidgetPickerRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.binding.widgetLabel.text = item.label
        holder.binding.widgetAppName.text = item.appName
        try {
            holder.binding.widgetIcon.setImageDrawable(item.info.loadIcon(holder.itemView.context, 0))
        } catch (e: Exception) {
            // Some providers throw if their icon resource is missing/invalid; skip silently.
        }
        holder.binding.root.setOnClickListener { onPick(item) }
    }

    override fun getItemCount(): Int = items.size
}
