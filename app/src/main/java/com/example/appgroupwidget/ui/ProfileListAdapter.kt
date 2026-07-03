package com.example.appgroupwidget.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appgroupwidget.data.Profile
import com.example.appgroupwidget.databinding.ItemProfileRowBinding

class ProfileListAdapter(
    private val actionLabelRes: Int,
    private val showDelete: Boolean,
    private val widgetCountFor: (String) -> Int,
    private val onAction: (Profile) -> Unit,
    private val onDelete: (Profile) -> Unit
) : RecyclerView.Adapter<ProfileListAdapter.ViewHolder>() {

    private var items: List<Profile> = emptyList()

    fun submitList(newItems: List<Profile>) {
        items = newItems
        notifyDataSetChanged()
    }

    inner class ViewHolder(val binding: ItemProfileRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemProfileRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val profile = items[position]
        val widgetCount = widgetCountFor(profile.id)
        holder.binding.profileNameText.text = profile.name
        holder.binding.profileDetailText.text =
            "${profile.groups.size} groups · $widgetCount linked widget${if (widgetCount == 1) "" else "s"}"
        holder.binding.profileActionButton.setText(actionLabelRes)
        holder.binding.profileActionButton.setOnClickListener { onAction(profile) }
        holder.binding.root.setOnClickListener { onAction(profile) }
        holder.binding.profileDeleteButton.visibility = if (showDelete) View.VISIBLE else View.GONE
        holder.binding.profileDeleteButton.setOnClickListener { onDelete(profile) }
    }

    override fun getItemCount(): Int = items.size
}
