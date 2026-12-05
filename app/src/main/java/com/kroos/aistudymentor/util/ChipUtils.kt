package com.kroos.aistudymentor.util

import android.content.res.ColorStateList
import android.graphics.Color
import androidx.core.content.ContextCompat
import com.google.android.material.chip.Chip
import com.kroos.aistudymentor.R

object ChipUtils {

    fun applyStandardStyle(chip: Chip) {
        val context = chip.context
        val blueSelectedBg = ContextCompat.getColor(context, R.color.brand_blue_light)
        val blueStroke = ContextCompat.getColor(context, R.color.brand_blue)
        val softGray = Color.parseColor("#F5F6F8")
        val inkColor = ContextCompat.getColor(context, R.color.ink)
        val blackColor = ContextCompat.getColor(context, R.color.black)
        val density = context.resources.displayMetrics.density

        chip.isCheckable = true
        chip.setCheckedIconResource(R.drawable.ic_check_blue)
        chip.isCheckedIconVisible = chip.isChecked
        chip.checkedIconTint = ColorStateList.valueOf(blueStroke)

        val bgColors = ColorStateList(
            arrayOf(
                intArrayOf(android.R.attr.state_checked),
                intArrayOf(-android.R.attr.state_checked)
            ),
            intArrayOf(blueSelectedBg, softGray)
        )

        val textColors = ColorStateList(
            arrayOf(
                intArrayOf(android.R.attr.state_checked),
                intArrayOf(-android.R.attr.state_checked)
            ),
            intArrayOf(blackColor, inkColor)
        )

        val strokeColors = ColorStateList(
            arrayOf(
                intArrayOf(android.R.attr.state_checked),
                intArrayOf(-android.R.attr.state_checked)
            ),
            intArrayOf(blueStroke, Color.TRANSPARENT)
        )

        chip.chipBackgroundColor = bgColors
        chip.setTextColor(textColors)
        chip.chipStrokeColor = strokeColors
        chip.chipStrokeWidth = 2 * density
    }
}
