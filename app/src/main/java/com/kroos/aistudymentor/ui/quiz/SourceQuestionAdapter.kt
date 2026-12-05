package com.kroos.aistudymentor.ui.quiz

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.kroos.aistudymentor.databinding.ItemSourceQuestionBinding
import com.kroos.aistudymentor.model.Question

class SourceQuestionAdapter(
    private val onSelectionChanged: (selectedCount: Int) -> Unit
) : RecyclerView.Adapter<SourceQuestionAdapter.VH>() {

    private val items = mutableListOf<Question>()
    private val selectedIds = mutableSetOf<String>()
    private var allSubjectQuestions = listOf<Question>()

    class VH(val binding: ItemSourceQuestionBinding) : RecyclerView.ViewHolder(binding.root)

    fun submitList(newQuestions: List<Question>) {
        allSubjectQuestions = newQuestions
        items.clear()
        items.addAll(newQuestions)
        selectedIds.clear()
        notifyDataSetChanged()
        onSelectionChanged(selectedIds.size)
    }

    fun filterList(filteredQuestions: List<Question>) {
        items.clear()
        items.addAll(filteredQuestions)
        notifyDataSetChanged()
        onSelectionChanged(selectedIds.size)
    }

    fun selectAll() {
        selectedIds.clear()
        selectedIds.addAll(allSubjectQuestions.mapIndexed { idx, q ->
            if (q.id.isNotBlank()) q.id else "item_$idx"
        })
        notifyDataSetChanged()
        onSelectionChanged(selectedIds.size)
    }

    fun clearSelection() {
        selectedIds.clear()
        notifyDataSetChanged()
        onSelectionChanged(0)
    }

    fun getSelectedQuestionTexts(): ArrayList<String> {
        val selected = allSubjectQuestions.filterIndexed { idx, q ->
            val qId = if (q.id.isNotBlank()) q.id else "item_$idx"
            selectedIds.contains(qId)
        }.map { it.text }
        return ArrayList(selected)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemSourceQuestionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val q = items[position]
        val qId = if (q.id.isNotBlank()) q.id else "item_$position"
        val isSelected = selectedIds.contains(qId)

        holder.binding.txtQuestionText.text = q.text
        holder.binding.checkBox.isChecked = isSelected

        holder.binding.layoutQuestion.setOnClickListener {
            if (selectedIds.contains(qId)) {
                selectedIds.remove(qId)
            } else {
                selectedIds.add(qId)
            }
            notifyItemChanged(position)
            onSelectionChanged(selectedIds.size)
        }
    }

    override fun getItemCount(): Int = items.size
}
