package com.emojibattery.icon

import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.emojibattery.icon.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: Prefs
    private var awaitingOverlayPermission = false

    private val palette = intArrayOf(
        0xFFE53935.toInt(), 0xFFFFB300.toInt(), 0xFF43A047.toInt(),
        0xFF1E88E5.toInt(), 0xFF8E24AA.toInt(), 0xFF00ACC1.toInt(),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = Prefs(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        populateEmojiGrid()
        setupColorButtons()
        binding.switchPersistentIcon.isChecked = prefs.serviceEnabled
        binding.switchOverlayIcon.isChecked = prefs.overlayEnabled
        binding.switchShowPercentage.isChecked = prefs.showPercentage
        binding.editCustomEmoji.setText(prefs.emoji)

        binding.buttonUseCustomEmoji.setOnClickListener {
            val text = binding.editCustomEmoji.text?.toString()?.trim().orEmpty()
            if (text.isNotEmpty()) {
                prefs.emoji = text
                refreshPreview()
            }
        }

        binding.switchPersistentIcon.setOnCheckedChangeListener { _, checked ->
            prefs.serviceEnabled = checked
            BatteryIconService.refresh(this, prefs)
        }

        binding.switchOverlayIcon.setOnCheckedChangeListener { switchView, checked ->
            if (checked && !Settings.canDrawOverlays(this)) {
                switchView.isChecked = false
                awaitingOverlayPermission = true
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            } else {
                prefs.overlayEnabled = checked
                BatteryIconService.refresh(this, prefs)
            }
        }

        binding.switchShowPercentage.setOnCheckedChangeListener { _, checked ->
            prefs.showPercentage = checked
        }

        binding.buttonApply.setOnClickListener {
            BatteryWidgetProvider.updateAll(this)
            BatteryIconService.refresh(this, prefs)
            refreshPreview()
        }

        refreshPreview()
    }

    override fun onResume() {
        super.onResume()
        if (awaitingOverlayPermission) {
            awaitingOverlayPermission = false
            if (Settings.canDrawOverlays(this)) {
                prefs.overlayEnabled = true
                binding.switchOverlayIcon.isChecked = true
                BatteryIconService.refresh(this, prefs)
            }
        }
        refreshPreview()
    }

    private fun populateEmojiGrid() {
        binding.emojiGrid.removeAllViews()
        Prefs.PRESET_EMOJIS.forEach { emoji ->
            val button = Button(this)
            button.text = emoji
            button.textSize = 22f
            button.layoutParams = ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).also { it.setMargins(8, 8, 8, 8) }
            button.setOnClickListener {
                prefs.emoji = emoji
                binding.editCustomEmoji.setText(emoji)
                refreshPreview()
            }
            binding.emojiGrid.addView(button)
        }
    }

    private fun setupColorButtons() {
        binding.buttonLowColor.setBackgroundColor(prefs.lowColor)
        binding.buttonMediumColor.setBackgroundColor(prefs.mediumColor)
        binding.buttonHighColor.setBackgroundColor(prefs.highColor)

        binding.buttonLowColor.setOnClickListener {
            prefs.lowColor = nextColor(prefs.lowColor)
            binding.buttonLowColor.setBackgroundColor(prefs.lowColor)
            refreshPreview()
        }
        binding.buttonMediumColor.setOnClickListener {
            prefs.mediumColor = nextColor(prefs.mediumColor)
            binding.buttonMediumColor.setBackgroundColor(prefs.mediumColor)
            refreshPreview()
        }
        binding.buttonHighColor.setOnClickListener {
            prefs.highColor = nextColor(prefs.highColor)
            binding.buttonHighColor.setBackgroundColor(prefs.highColor)
            refreshPreview()
        }
    }

    private fun nextColor(current: Int): Int {
        val index = palette.indexOf(current)
        return palette[(index + 1).mod(palette.size)]
    }

    private fun refreshPreview() {
        val percent = currentBatteryPercent()
        val color = prefs.colorForLevel(percent)
        val bitmap = BatteryIconRenderer.render(prefs.emoji, percent, color, sizePx = 256)
        binding.previewIcon.setImageBitmap(bitmap)
        binding.previewLabel.text = getString(R.string.preview_label, percent)
    }

    private fun currentBatteryPercent(): Int {
        val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }
}
