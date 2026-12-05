package com.kroos.aistudymentor.ui.notification

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.data.NotificationModel
import com.kroos.aistudymentor.data.NotificationPrefs
import com.kroos.aistudymentor.databinding.ItemNotificationBinding

class NotificationAdapter(
    private var items: List<NotificationModel> = emptyList(),
    private val onItemClick: (NotificationModel) -> Unit,
    private val onDeleteClick: (NotificationModel) -> Unit
) : RecyclerView.Adapter<NotificationAdapter.ViewHolder>() {

    fun submitList(newList: List<NotificationModel>) {
        items = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemNotificationBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val b: ItemNotificationBinding) : RecyclerView.ViewHolder(b.root) {

        fun bind(item: NotificationModel) {
            b.txtCategoryLabel.text = item.categoryLabel
            b.txtTitle.text = item.title
            b.txtDescription.text = item.description

            val timeAgo = DateUtils.getRelativeTimeSpanString(
                item.createdAt,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS
            )
            b.txtTimeAgo.text = timeAgo

            val iconRes = when (item.category) {
                NotificationPrefs.CATEGORY_STUDY_REMINDER -> R.drawable.ic_badge_question
                NotificationPrefs.CATEGORY_MOTIVATION -> R.drawable.ic_badge_perfect
                NotificationPrefs.CATEGORY_WEEKLY_SUMMARY -> R.drawable.ic_badge_calendar
                NotificationPrefs.CATEGORY_LEVEL_UP -> R.drawable.ic_badge_quiz
                else -> R.drawable.ic_badge_question
            }
            b.imgCategoryIcon.setImageResource(iconRes)

            b.viewUnreadDot.isVisible = !item.isRead
            b.cardNotification.setCardBackgroundColor(
                ContextCompat.getColor(
                    b.root.context,
                    if (!item.isRead) R.color.bg else R.color.card_bg
                )
            )

            b.cardNotification.setOnClickListener {
                onItemClick(item)
            }

            b.btnDeleteNotification.setOnClickListener {
                onDeleteClick(item)
            }
        }
    }
}

