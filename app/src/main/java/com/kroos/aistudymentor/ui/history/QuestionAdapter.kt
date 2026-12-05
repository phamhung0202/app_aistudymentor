package com.kroos.aistudymentor.ui.history

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.TransitionManager
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.databinding.ItemQuestionBinding
import com.kroos.aistudymentor.model.Question
import com.kroos.aistudymentor.util.AnswerFormatter
import java.text.DateFormat
import java.util.Date

class QuestionAdapter(
    private val onBookmark: (Question) -> Unit,
    private val onOpen: (Question) -> Unit
) : ListAdapter<Question, QuestionAdapter.VH>(DIFF) {

    private val expandedIds = mutableSetOf<String>()

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Question>() {
            override fun areItemsTheSame(a: Question, b: Question) = a.id == b.id
            override fun areContentsTheSame(a: Question, b: Question) = a == b
        }
    }

    class VH(val v: ItemQuestionBinding) : RecyclerView.ViewHolder(v.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemQuestionBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val q = getItem(position)
        val qId = if (q.id.isNotBlank()) q.id else "item_$position"

        val cleanSub = AnswerFormatter.sanitizeSubject(q.subject)
        holder.v.txtQuestion.text = q.text
        holder.v.txtSubject.text  = "Subject: " + cleanSub
        holder.v.txtDate.text     = DateFormat.getDateInstance().format(Date(q.createdAt))

        holder.v.btnBookmark.setImageResource(
            if (q.bookmarked) R.drawable.ic_star_filled else R.drawable.ic_star_outline
        )

        holder.v.btnBookmark.setOnClickListener {
            onBookmark(q)
        }

        val isExpanded = expandedIds.contains(qId)
        holder.v.layoutDetailContainer.isVisible = isExpanded

        if (isExpanded) {
            val cleanedAnswer = AnswerFormatter.cleanAnswerWithoutSubject(q.answer)
            holder.v.txtAnswerDetail.text = AnswerFormatter.toSpanned(cleanedAnswer)
        }

        holder.v.layoutQuestionHeader.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos == RecyclerView.NO_POSITION) return@setOnClickListener

            (holder.itemView.parent as? ViewGroup)?.let { parentView ->
                TransitionManager.beginDelayedTransition(parentView)
            }

            if (expandedIds.contains(qId)) {
                expandedIds.remove(qId)
            } else {
                expandedIds.add(qId)
                onOpen(q)
            }

            notifyItemChanged(pos)
        }
    }
}
