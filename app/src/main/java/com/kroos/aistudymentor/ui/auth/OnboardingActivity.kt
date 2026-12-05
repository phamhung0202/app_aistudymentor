package com.kroos.aistudymentor.ui.auth

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.transition.TransitionManager
import com.google.android.material.chip.Chip
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.databinding.ActivityOnboardingBinding
import com.kroos.aistudymentor.ui.MainActivity
import com.kroos.aistudymentor.util.ChipUtils
import kotlinx.coroutines.launch

class OnboardingActivity : AppCompatActivity() {

    private lateinit var b: ActivityOnboardingBinding
    private val repo = AuthRepository()

    private val levels = listOf("Middle School", "High School", "University")
    private val styles = listOf("Concise", "Step-by-step", "Detailed")
    private val allSubjects = listOf(
        "Math", "Physics", "Chemistry", "Biology", "Programming", "History", "Foreign Language"
    )

    private var selectedLevel: String? = null
    private var selectedStyle: String? = null

    private var isLevelDropdownExpanded = false
    private var isStyleDropdownExpanded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.kroos.aistudymentor.util.StatusBarUtils.setupStatusBar(this, isLightBackground = true)
        b = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(b.root)

        ViewCompat.setOnApplyWindowInsetsListener(b.rootOnboarding) { _, insets ->
            val statusBarInset = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val navBarOrImeInset = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())

            val extraPadding = (24 * resources.displayMetrics.density).toInt()
            b.layoutContent.setPadding(
                b.layoutContent.paddingLeft,
                statusBarInset.top + extraPadding,
                b.layoutContent.paddingRight,
                navBarOrImeInset.bottom + extraPadding
            )
            insets
        }

        updateLevelDisplay()
        updateStyleDisplay()

        b.cardSelectLevel.setOnClickListener {
            toggleLevelDropdown()
        }

        b.cardSelectStyle.setOnClickListener {
            toggleStyleDropdown()
        }

        allSubjects.forEach { name ->
            b.chipSubjects.addView(Chip(this).apply {
                text = name
                isCheckable = true
                ChipUtils.applyStandardStyle(this)
            })
        }

        b.btnContinue.setOnClickListener { save() }
    }

    private fun toggleLevelDropdown() {
        if (isStyleDropdownExpanded) {
            collapseStyleDropdown()
        }

        if (isLevelDropdownExpanded) {
            collapseLevelDropdown()
        } else {
            expandLevelDropdown()
        }
    }

    private fun toggleStyleDropdown() {
        if (isLevelDropdownExpanded) {
            collapseLevelDropdown()
        }

        if (isStyleDropdownExpanded) {
            collapseStyleDropdown()
        } else {
            expandStyleDropdown()
        }
    }

    private fun expandLevelDropdown() {
        isLevelDropdownExpanded = true
        renderLevelOptions()

        TransitionManager.beginDelayedTransition(b.layoutContent)
        b.layoutLevelDropdownContainer.isVisible = true
        b.imgDropdownLevel.animate().rotation(45f).setDuration(200).start()
    }

    private fun collapseLevelDropdown() {
        isLevelDropdownExpanded = false

        TransitionManager.beginDelayedTransition(b.layoutContent)
        b.layoutLevelDropdownContainer.isVisible = false
        b.imgDropdownLevel.animate().rotation(0f).setDuration(200).start()
    }

    private fun expandStyleDropdown() {
        isStyleDropdownExpanded = true
        renderStyleOptions()

        TransitionManager.beginDelayedTransition(b.layoutContent)
        b.layoutStyleDropdownContainer.isVisible = true
        b.imgDropdownStyle.animate().rotation(45f).setDuration(200).start()
    }

    private fun collapseStyleDropdown() {
        isStyleDropdownExpanded = false

        TransitionManager.beginDelayedTransition(b.layoutContent)
        b.layoutStyleDropdownContainer.isVisible = false
        b.imgDropdownStyle.animate().rotation(0f).setDuration(200).start()
    }

    private fun renderLevelOptions() {
        b.layoutLevelOptionsGroup.removeAllViews()

        levels.forEachIndexed { index, option ->
            val optionView = createOptionView(
                text = option,
                isSelected = (option == selectedLevel)
            ) {
                selectedLevel = option
                updateLevelDisplay()
                collapseLevelDropdown()
            }
            b.layoutLevelOptionsGroup.addView(optionView)

            if (index < levels.size - 1) {
                b.layoutLevelOptionsGroup.addView(createDividerView())
            }
        }
    }

    private fun renderStyleOptions() {
        b.layoutStyleOptionsGroup.removeAllViews()

        styles.forEachIndexed { index, option ->
            val optionView = createOptionView(
                text = option,
                isSelected = (option == selectedStyle)
            ) {
                selectedStyle = option
                updateStyleDisplay()
                collapseStyleDropdown()
            }
            b.layoutStyleOptionsGroup.addView(optionView)

            if (index < styles.size - 1) {
                b.layoutStyleOptionsGroup.addView(createDividerView())
            }
        }
    }

    private fun createOptionView(
        text: String,
        isSelected: Boolean,
        onClick: () -> Unit
    ): View {
        val row = LayoutInflater.from(this).inflate(R.layout.item_select_subject, b.layoutLevelOptionsGroup, false)
        val txtName = row.findViewById<TextView>(R.id.txtSubjectName)
        val imgCheckmark = row.findViewById<ImageView>(R.id.imgCheckmark)

        txtName.text = text

        val density = resources.displayMetrics.density
        row.setPadding(
            (14 * density).toInt(),
            (12 * density).toInt(),
            (14 * density).toInt(),
            (12 * density).toInt()
        )

        if (isSelected) {
            txtName.setTextColor(ContextCompat.getColor(this, R.color.brand_blue))
            txtName.setTypeface(null, Typeface.NORMAL)
            row.setBackgroundColor(ContextCompat.getColor(this, R.color.brand_blue_light))

            imgCheckmark.setImageResource(R.drawable.ic_check_blue)
            imgCheckmark.setColorFilter(ContextCompat.getColor(this, R.color.brand_blue))
            imgCheckmark.isVisible = true
        } else {
            txtName.setTextColor(ContextCompat.getColor(this, R.color.black))
            txtName.setTypeface(null, Typeface.NORMAL)
            row.setBackgroundColor(ContextCompat.getColor(this, R.color.white))

            imgCheckmark.isVisible = false
        }

        row.setOnClickListener {
            onClick()
        }

        return row
    }

    private fun createDividerView(): View {
        return View(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (1 * resources.displayMetrics.density).toInt()
            )
            setBackgroundColor(ContextCompat.getColor(this@OnboardingActivity, R.color.divider))
        }
    }

    private fun updateLevelDisplay() {
        if (selectedLevel.isNullOrBlank()) {
            b.txtSelectedLevelDisplay.text = "Select education level"
            b.txtSelectedLevelDisplay.setTextColor(ContextCompat.getColor(this, R.color.muted))
            b.txtSelectedLevelDisplay.setTypeface(null, Typeface.NORMAL)
        } else {
            b.txtSelectedLevelDisplay.text = selectedLevel
            b.txtSelectedLevelDisplay.setTextColor(ContextCompat.getColor(this, R.color.black))
            b.txtSelectedLevelDisplay.setTypeface(null, Typeface.NORMAL)
        }
    }

    private fun updateStyleDisplay() {
        if (selectedStyle.isNullOrBlank()) {
            b.txtSelectedStyleDisplay.text = "Select explanation style"
            b.txtSelectedStyleDisplay.setTextColor(ContextCompat.getColor(this, R.color.muted))
            b.txtSelectedStyleDisplay.setTypeface(null, Typeface.NORMAL)
        } else {
            b.txtSelectedStyleDisplay.text = selectedStyle
            b.txtSelectedStyleDisplay.setTextColor(ContextCompat.getColor(this, R.color.black))
            b.txtSelectedStyleDisplay.setTypeface(null, Typeface.NORMAL)
        }
    }

    private fun save() {
        if (selectedLevel.isNullOrBlank()) {
            Toast.makeText(this, "Please select education level", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedStyle.isNullOrBlank()) {
            Toast.makeText(this, "Please select explanation style", Toast.LENGTH_SHORT).show()
            return
        }

        val chosen = allSubjects.filterIndexed { i, _ ->
            (b.chipSubjects.getChildAt(i) as Chip).isChecked
        }

        if (chosen.isEmpty()) {
            Toast.makeText(this, "Please select at least 1 subject", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            repo.saveOnboarding(
                level    = selectedLevel!!,
                subjects = chosen,
                style    = selectedStyle!!
            ).onSuccess {
                startActivity(Intent(this@OnboardingActivity, MainActivity::class.java))
                finishAffinity()
            }.onFailure {
                Toast.makeText(this@OnboardingActivity,
                    "Failed to save: " + (it.message ?: ""), Toast.LENGTH_LONG).show()
            }
            setLoading(false)
        }
    }

    private fun setLoading(loading: Boolean) {
        b.progress.isVisible      = loading
        b.btnContinue.isEnabled   = !loading
    }
}
