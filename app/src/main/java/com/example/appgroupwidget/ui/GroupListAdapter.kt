package com.example.appgroupwidget.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appgroupwidget.data.AppGroup
import com.example.appgroupwidget.databinding.ItemGroupRowBinding

class GroupListAdapter(
    private val onClick: (AppGroup) -> Unit,
    private val onDelete: (AppGroup) -> Unit
) : RecyclerView.Adapter<GroupListAdapter.ViewHolder>() {

    private var items: List<AppGroup> = emptyList()

    fun submitList(newItems: List<AppGroup>) {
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
        holder.binding.groupAppCountText.text = "${group.apps.size} apps"
        holder.binding.root.setOnClickListener { onClick(group) }
        holder.binding.groupDeleteButton.setOnClickListener { onDelete(group) }
    }

    override fun getItemCount(): Int = items.size
}
