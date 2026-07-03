package com.example.appgroupwidget.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appgroupwidget.data.LiveWidgetGroup
import com.example.appgroupwidget.databinding.ItemGroupRowBinding

class LiveWidgetGroupListAdapter(
    private val onClick: (LiveWidgetGroup) -> Unit,
    private val onDelete: (LiveWidgetGroup) -> Unit
) : RecyclerView.Adapter<LiveWidgetGroupListAdapter.ViewHolder>() {

    private var items: List<LiveWidgetGroup> = emptyList()

    fun submitList(newItems: List<LiveWidgetGroup>) {
        items = newItems
        notifyDataSetChanged()
    }

    inner class ViewHolder(val binding: ItemGroupRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemGroupRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val group = items[position]
        holder.binding.groupNameText.text = group.name
        holder.binding.groupAppCountText.text = "${group.widgets.size} widget${if (group.widgets.size == 1) "" else "s"}"
        holder.binding.root.setOnClickListener { onClick(group) }
        holder.binding.groupDeleteButton.setOnClickListener { onDelete(group) }
    }

    override fun getItemCount(): Int = items.size
}
