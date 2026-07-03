package com.example.appgroupwidget.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.appgroupwidget.data.LiveWidgetProfileStore
import com.example.appgroupwidget.data.RuleType
import com.example.appgroupwidget.data.SwitchRule
import com.example.appgroupwidget.databinding.ActivityRuleEditBinding
import com.example.appgroupwidget.location.GeofenceManager
import com.example.appgroupwidget.schedule.TimeRuleScheduler
import com.google.android.gms.location.LocationServices
import java.util.Calendar

class LiveWidgetRuleEditActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRuleEditBinding
    private lateinit var store: LiveWidgetProfileStore
    private var profileId: String = ""
    private var editingRuleId: String? = null

    private var startMinute = 9 * 60
    private var endMinute = 17 * 60
    private val selectedDays = mutableSetOf<Int>()
    private var pickedLat: Double? = null
    private var pickedLng: Double? = null

    private val dayCheckboxes = mutableListOf<CheckBox>()

    private val locationPermissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) fetchCurrentLocation() else
            Toast.makeText(this, "Location permission needed", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRuleEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        store = LiveWidgetProfileStore(this)
        profileId = intent.getStringExtra(EXTRA_PROFILE_ID) ?: run { finish(); return }
        editingRuleId = intent.getStringExtra(EXTRA_RULE_ID)

        val profile = store.loadOrCreateDefault(profileId)
        val groupNames = profile.groups.map { it.name }
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, groupNames)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.targetGroupSpinner.adapter = spinnerAdapter

        buildDayCheckboxes()

        val existingRule = profile.rules.find { it.id == editingRuleId }
        if (existingRule != null) {
            populateFromRule(existingRule, profile.groups.map { it.id })
        }

        binding.radioTime.setOnClickListener { toggleRuleTypeFields(isTime = true) }
        binding.radioLocation.setOnClickListener { toggleRuleTypeFields(isTime = false) }

        binding.startTimeButton.setOnClickListener { pickTime(isStart = true) }
        binding.endTimeButton.setOnClickListener { pickTime(isStart = false) }

        binding.radiusSeekbar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val meters = maxOf(progress, 50)
                binding.radiusValueText.text = "$meters m"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.useCurrentLocationButton.setOnClickListener { requestLocationAndFetch() }

        binding.cancelRuleButton.setOnClickListener { finish() }
        binding.saveRuleButton.setOnClickListener { saveRule() }
    }

    private fun buildDayCheckboxes() {
        val days = listOf(
            Calendar.SUNDAY to "Su", Calendar.MONDAY to "Mo", Calendar.TUESDAY to "Tu",
            Calendar.WEDNESDAY to "We", Calendar.THURSDAY to "Th", Calendar.FRIDAY to "Fr",
            Calendar.SATURDAY to "Sa"
        )
        binding.daysCheckboxContainer.removeAllViews()
        dayCheckboxes.clear()
        for ((dayConst, label) in days) {
            val cb = CheckBox(this).apply {
                text = label
                tag = dayConst
                isChecked = dayConst in setOf(
                    Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY
                )
            }
            dayCheckboxes.add(cb)
            binding.daysCheckboxContainer.addView(cb)
        }
        selectedDays.addAll(dayCheckboxes.filter { it.isChecked }.map { it.tag as Int })
        dayCheckboxes.forEach { cb ->
            cb.setOnCheckedChangeListener { _, checked ->
                val day = cb.tag as Int
                if (checked) selectedDays.add(day) else selectedDays.remove(day)
            }
        }
    }

    private fun toggleRuleTypeFields(isTime: Boolean) {
        binding.timeFieldsContainer.visibility = if (isTime) android.view.View.VISIBLE else android.view.View.GONE
        binding.locationFieldsContainer.visibility = if (isTime) android.view.View.GONE else android.view.View.VISIBLE
    }

    private fun pickTime(isStart: Boolean) {
        val initial = if (isStart) startMinute else endMinute
        TimePickerDialog(this, { _, hour, minute ->
            val total = hour * 60 + minute
            if (isStart) {
                startMinute = total
                binding.startTimeButton.text = "Start: %02d:%02d".format(hour, minute)
            } else {
                endMinute = total
                binding.endTimeButton.text = "End: %02d:%02d".format(hour, minute)
            }
        }, initial / 60, initial % 60, true).show()
    }

    private fun requestLocationAndFetch() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted) {
            fetchCurrentLocation()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    private fun fetchCurrentLocation() {
        val client = LocationServices.getFusedLocationProviderClient(this)
        try {
            client.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    pickedLat = location.latitude
                    pickedLng = location.longitude
                    binding.locationCoordsText.text =
                        "Lat: %.5f, Lng: %.5f".format(location.latitude, location.longitude)
                } else {
                    Toast.makeText(this, "Couldn't get location — try again outdoors", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: SecurityException) {
            Toast.makeText(this, "Location permission needed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun populateFromRule(rule: SwitchRule, groupIds: List<String>) {
        val idx = groupIds.indexOf(rule.targetGroupId)
        if (idx >= 0) binding.targetGroupSpinner.setSelection(idx)

        if (rule.type == RuleType.TIME) {
            binding.radioTime.isChecked = true
            toggleRuleTypeFields(isTime = true)
            startMinute = rule.startMinuteOfDay
            endMinute = rule.endMinuteOfDay
            binding.startTimeButton.text = "Start: %02d:%02d".format(startMinute / 60, startMinute % 60)
            binding.endTimeButton.text = "End: %02d:%02d".format(endMinute / 60, endMinute % 60)
            selectedDays.clear()
            selectedDays.addAll(rule.daysOfWeek)
            dayCheckboxes.forEach { it.isChecked = (it.tag as Int) in selectedDays }
        } else {
            binding.radioLocation.isChecked = true
            toggleRuleTypeFields(isTime = false)
            binding.locationLabelInput.setText(rule.locationLabel)
            pickedLat = rule.latitude
            pickedLng = rule.longitude
            binding.locationCoordsText.text = "Lat: %.5f, Lng: %.5f".format(rule.latitude, rule.longitude)
            binding.radiusSeekbar.progress = rule.radiusMeters.toInt()
            binding.radiusValueText.text = "${rule.radiusMeters.toInt()} m"
        }
    }

    private fun saveRule() {
        val profile = store.loadOrCreateDefault(profileId)
        if (profile.groups.isEmpty()) {
            Toast.makeText(this, "Create a widget group first", Toast.LENGTH_SHORT).show()
            return
        }
        val targetGroup = profile.groups[binding.targetGroupSpinner.selectedItemPosition]
        val isTime = binding.radioTime.isChecked

        val rule: SwitchRule = if (isTime) {
            if (selectedDays.isEmpty()) {
                Toast.makeText(this, "Select at least one day", Toast.LENGTH_SHORT).show()
                return
            }
            SwitchRule(
                id = editingRuleId ?: store.newRuleId(),
                type = RuleType.TIME,
                targetGroupId = targetGroup.id,
                startMinuteOfDay = startMinute,
                endMinuteOfDay = endMinute,
                daysOfWeek = selectedDays.toSet()
            )
        } else {
            val lat = pickedLat
            val lng = pickedLng
            if (lat == null || lng == null) {
                Toast.makeText(this, "Set a location first", Toast.LENGTH_SHORT).show()
                return
            }
            SwitchRule(
                id = editingRuleId ?: store.newRuleId(),
                type = RuleType.LOCATION,
                targetGroupId = targetGroup.id,
                latitude = lat,
                longitude = lng,
                radiusMeters = maxOf(binding.radiusSeekbar.progress, 50).toFloat(),
                locationLabel = binding.locationLabelInput.text?.toString().orEmpty()
            )
        }

        val newRules = if (editingRuleId != null) {
            profile.rules.map { if (it.id == rule.id) rule else it }
        } else {
            profile.rules + rule
        }
        store.save(profile.copy(rules = newRules))

        if (rule.type == RuleType.TIME) {
            TimeRuleScheduler(this).scheduleRule(profileId, rule)
        } else {
            checkBackgroundLocationThenArm(rule)
        }

        finish()
    }

    private fun checkBackgroundLocationThenArm(rule: SwitchRule) {
        val bgGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_BACKGROUND_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!bgGranted) {
            Toast.makeText(this, getString(com.example.appgroupwidget.R.string.background_location_notice), Toast.LENGTH_LONG).show()
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION), REQUEST_BG_LOCATION
            )
        }
        GeofenceManager(this).addOrUpdateGeofence(profileId, rule)
    }

    companion object {
        const val EXTRA_PROFILE_ID = "extra_profile_id"
        const val EXTRA_RULE_ID = "extra_rule_id"
        private const val REQUEST_BG_LOCATION = 1001
    }
}
