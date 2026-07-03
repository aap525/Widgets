package com.example.appgroupwidget.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appgroupwidget.data.RuleType
import com.example.appgroupwidget.data.SwitchRule
import com.example.appgroupwidget.databinding.ItemRuleRowBinding
import java.util.Calendar
import java.util.Locale

class RuleListAdapter(
    private val onClick: (SwitchRule) -> Unit,
    private val onDelete: (SwitchRule) -> Unit
) : RecyclerView.Adapter<RuleListAdapter.ViewHolder>() {

    private var items: List<SwitchRule> = emptyList()
    private var groupNames: Map<String, String> = emptyMap()

    /** groupNames maps a targetGroupId to its display name — works for AppGroup or LiveWidgetGroup alike. */
    fun submitList(newItems: List<SwitchRule>, groupNames: Map<String, String>) {
        items = newItems
        this.groupNames = groupNames
        notifyDataSetChanged()
    }

    inner class ViewHolder(val binding: ItemRuleRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRuleRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val rule = items[position]
        val groupName = groupNames[rule.targetGroupId] ?: "?"
        holder.binding.ruleSummaryText.text = summarize(rule, groupName)
        holder.binding.root.setOnClickListener { onClick(rule) }
        holder.binding.ruleDeleteButton.setOnClickListener { onDelete(rule) }
    }

    override fun getItemCount(): Int = items.size

    private fun summarize(rule: SwitchRule, groupName: String): String {
        return when (rule.type) {
            RuleType.TIME -> {
                val start = minuteOfDayToTime(rule.startMinuteOfDay)
                val end = minuteOfDayToTime(rule.endMinuteOfDay)
                val days = rule.daysOfWeek.sorted().joinToString(",") { dayAbbrev(it) }
                "⏰ $start–$end ($days) → $groupName"
            }
            RuleType.LOCATION -> {
                val label = rule.locationLabel.ifBlank { "pinned location" }
                "📍 Near $label (${rule.radiusMeters.toInt()}m) → $groupName"
            }
        }
    }

    private fun minuteOfDayToTime(minute: Int): String {
        val h = minute / 60
        val m = minute % 60
        return String.format(Locale.getDefault(), "%02d:%02d", h, m)
    }

    private fun dayAbbrev(calendarDay: Int): String = when (calendarDay) {
        Calendar.SUNDAY -> "Su"
        Calendar.MONDAY -> "Mo"
        Calendar.TUESDAY -> "Tu"
        Calendar.WEDNESDAY -> "We"
        Calendar.THURSDAY -> "Th"
        Calendar.FRIDAY -> "Fr"
        Calendar.SATURDAY -> "Sa"
        else -> "?"
    }
}
