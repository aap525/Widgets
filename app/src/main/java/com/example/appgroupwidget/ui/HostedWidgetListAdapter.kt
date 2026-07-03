package com.example.appgroupwidget.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appgroupwidget.data.HostedWidget
import com.example.appgroupwidget.databinding.ItemHostedWidgetRowBinding

class HostedWidgetListAdapter(
    private val onRemove: (HostedWidget) -> Unit
) : RecyclerView.Adapter<HostedWidgetListAdapter.ViewHolder>() {

    private var items: List<HostedWidget> = emptyList()

    fun submitList(newItems: List<HostedWidget>) {
        items = newItems
        notifyDataSetChanged()
    }

    inner class ViewHolder(val binding: ItemHostedWidgetRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemHostedWidgetRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val widget = items[position]
        holder.binding.hostedWidgetLabel.text = widget.label
        holder.binding.hostedWidgetRemoveButton.setOnClickListener { onRemove(widget) }
    }

    override fun getItemCount(): Int = items.size
}
