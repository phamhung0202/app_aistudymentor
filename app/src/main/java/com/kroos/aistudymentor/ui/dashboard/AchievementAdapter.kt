package com.kroos.aistudymentor.ui.dashboard

import android.app.AlertDialog
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.kroos.aistudymentor.databinding.ItemAchievementBadgeBinding
import com.kroos.aistudymentor.model.Achievement
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AchievementAdapter(
    private var items: List<Achievement> = emptyList()
) : RecyclerView.Adapter<AchievementAdapter.ViewHolder>() {

    fun submitList(newList: List<Achievement>) {
        items = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAchievementBadgeBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(private val b: ItemAchievementBadgeBinding) : RecyclerView.ViewHolder(b.root) {

        fun bind(item: Achievement) {
            b.txtBadgeTitle.text = item.title
            b.imgBadgeIcon.setImageResource(item.iconResId)

            if (item.isUnlocked) {
                b.imgBadgeIcon.colorFilter = null
                b.imgLockOverlay.isVisible = false
                b.txtBadgeProgress.text = "Completed"
                b.txtBadgeProgress.setTextColor(b.root.context.getColor(com.kroos.aistudymentor.R.color.brand_blue))
            } else {
                val matrix = ColorMatrix()
                matrix.setSaturation(0f)
                b.imgBadgeIcon.colorFilter = ColorMatrixColorFilter(matrix)
                b.imgLockOverlay.isVisible = true
                b.txtBadgeProgress.text = "${item.currentProgress} / ${item.maxProgress}"
                b.txtBadgeProgress.setTextColor(b.root.context.getColor(com.kroos.aistudymentor.R.color.muted))
            }

            b.cardAchievement.setOnClickListener {
                val statusStr = if (item.isUnlocked) {
                    val dateStr = item.unlockedAt?.let {
                        SimpleDateFormat("MM/dd/yyyy HH:mm", Locale.getDefault()).format(Date(it))
                    } ?: "Unlocked"
                    "Status: Unlocked ($dateStr)"
                } else {
                    "Status: Locked (${item.currentProgress} / ${item.maxProgress})"
                }

                AlertDialog.Builder(b.root.context)
                    .setTitle(item.title)
                    .setMessage("${item.description}\n\n$statusStr")
                    .setPositiveButton("Close", null)
                    .show()
            }
        }
    }
}
