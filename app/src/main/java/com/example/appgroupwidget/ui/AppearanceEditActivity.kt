package com.example.appgroupwidget.ui

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import com.example.appgroupwidget.R
import com.example.appgroupwidget.data.BackgroundType
import com.example.appgroupwidget.data.PatternType
import com.example.appgroupwidget.data.ProfileStore
import com.example.appgroupwidget.data.WidgetAppearance
import com.example.appgroupwidget.databinding.ActivityAppearanceEditBinding
import com.example.appgroupwidget.databinding.DialogCustomColorBinding
import com.example.appgroupwidget.widget.AppGroupWidgetProvider
import com.example.appgroupwidget.widget.WidgetAppearanceRenderer

class AppearanceEditActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAppearanceEditBinding
    private lateinit var store: ProfileStore
    private var profileId: String = ""

    private var current: WidgetAppearance = WidgetAppearance()

    private val patternOptions = listOf(
        PatternType.NONE to "None",
        PatternType.DOTS to "Dots",
        PatternType.STRIPES to "Stripes",
        PatternType.GRID to "Grid"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAppearanceEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        store = ProfileStore(this)
        profileId = intent.getStringExtra(EXTRA_PROFILE_ID) ?: run { finish(); return }

        val profile = store.loadOrCreateDefault(profileId)
        current = profile.appearance

        setupBackgroundTypeControls()
        setupSwatches()
        setupOpacity()
        setupPattern()
        setupCornerRadius()

        applyCurrentToControls()
        renderPreview()

        binding.cancelAppearanceButton.setOnClickListener { finish() }
        binding.saveAppearanceButton.setOnClickListener { saveAndFinish() }
    }

    private fun setupBackgroundTypeControls() {
        binding.backgroundTypeGroup.setOnCheckedChangeListener { _, checkedId ->
            current = current.copy(
                backgroundType = when (checkedId) {
                    R.id.radio_transparent -> BackgroundType.TRANSPARENT
                    R.id.radio_gradient -> BackgroundType.GRADIENT
                    else -> BackgroundType.SOLID
                }
            )
            binding.color2Container.visibility =
                if (current.backgroundType == BackgroundType.GRADIENT) View.VISIBLE else View.GONE
            renderPreview()
        }
    }

    private fun setupSwatches() {
        addSwatches(binding.color1SwatchContainer, WidgetAppearanceRenderer.PRESET_COLORS) { color ->
            current = current.copy(color1 = color)
            renderPreview()
        }
        addSwatches(binding.color2SwatchContainer, WidgetAppearanceRenderer.PRESET_COLORS) { color ->
            current = current.copy(color2 = color)
            renderPreview()
        }
        binding.color1CustomButton.setOnClickListener {
            showCustomColorDialog(current.color1) { color ->
                current = current.copy(color1 = color)
                renderPreview()
            }
        }
        binding.color2CustomButton.setOnClickListener {
            showCustomColorDialog(current.color2) { color ->
                current = current.copy(color2 = color)
                renderPreview()
            }
        }
    }

    private fun addSwatches(container: LinearLayout, colors: List<Int>, onPick: (Int) -> Unit) {
        container.removeAllViews()
        val sizePx = (36 * resources.displayMetrics.density).toInt()
        val marginPx = (6 * resources.displayMetrics.density).toInt()
        for (color in colors) {
            val swatch = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                    setStroke((1 * resources.displayMetrics.density).toInt(), 0x33000000)
                }
                setOnClickListener { onPick(color) }
            }
            val params = LinearLayout.LayoutParams(sizePx, sizePx).apply {
                marginEnd = marginPx
            }
            container.addView(swatch, params)
        }
    }

    private fun showCustomColorDialog(initialColor: Int, onPicked: (Int) -> Unit) {
        val dialogBinding = DialogCustomColorBinding.inflate(layoutInflater)
        dialogBinding.redSeekbar.progress = Color.red(initialColor)
        dialogBinding.greenSeekbar.progress = Color.green(initialColor)
        dialogBinding.blueSeekbar.progress = Color.blue(initialColor)

        fun currentPreviewColor() = Color.rgb(
            dialogBinding.redSeekbar.progress,
            dialogBinding.greenSeekbar.progress,
            dialogBinding.blueSeekbar.progress
        )
        fun updatePreview() {
            dialogBinding.customColorPreview.setBackgroundColor(currentPreviewColor())
        }
        updatePreview()

        val listener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) = updatePreview()
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        dialogBinding.redSeekbar.setOnSeekBarChangeListener(listener)
        dialogBinding.greenSeekbar.setOnSeekBarChangeListener(listener)
        dialogBinding.blueSeekbar.setOnSeekBarChangeListener(listener)

        AlertDialog.Builder(this)
            .setTitle(R.string.custom_color)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.use_this_color) { _, _ -> onPicked(currentPreviewColor()) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun setupOpacity() {
        binding.opacitySeekbar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                current = current.copy(opacityPercent = progress)
                binding.opacityValueText.text = "$progress%"
                renderPreview()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun setupPattern() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, patternOptions.map { it.second })
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.patternSpinner.adapter = adapter
        binding.patternSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                current = current.copy(pattern = patternOptions[position].first)
                renderPreview()
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    private fun setupCornerRadius() {
        binding.cornerRadiusSeekbar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                current = current.copy(cornerRadiusDp = progress)
                binding.cornerRadiusValueText.text = "${progress}dp"
                renderPreview()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun applyCurrentToControls() {
        binding.backgroundTypeGroup.check(
            when (current.backgroundType) {
                BackgroundType.TRANSPARENT -> R.id.radio_transparent
                BackgroundType.GRADIENT -> R.id.radio_gradient
                BackgroundType.SOLID -> R.id.radio_solid
            }
        )
        binding.color2Container.visibility =
            if (current.backgroundType == BackgroundType.GRADIENT) View.VISIBLE else View.GONE
        binding.opacitySeekbar.progress = current.opacityPercent
        binding.opacityValueText.text = "${current.opacityPercent}%"
        binding.cornerRadiusSeekbar.progress = current.cornerRadiusDp
        binding.cornerRadiusValueText.text = "${current.cornerRadiusDp}dp"
        val patternIndex = patternOptions.indexOfFirst { it.first == current.pattern }.coerceAtLeast(0)
        binding.patternSpinner.setSelection(patternIndex)
    }

    private fun renderPreview() {
        val density = resources.displayMetrics.density
        val widthPx = (280 * density).toInt()
        val heightPx = (140 * density).toInt()
        val bitmap = WidgetAppearanceRenderer.render(current, widthPx, heightPx, density)
        binding.previewImage.setImageBitmap(bitmap)
    }

    private fun saveAndFinish() {
        val profile = store.loadOrCreateDefault(profileId)
        store.save(profile.copy(appearance = current))
        AppGroupWidgetProvider.renderAllForProfile(this, profileId)
        finish()
    }

    companion object {
        const val EXTRA_PROFILE_ID = "extra_profile_id"
    }
}
