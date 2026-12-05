package com.kroos.aistudymentor.ui.history

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.data.QuestionRepository
import com.kroos.aistudymentor.databinding.FragmentHistoryBinding
import com.kroos.aistudymentor.model.Question
import com.kroos.aistudymentor.util.AnswerFormatter
import com.kroos.aistudymentor.util.HistoryFilter
import kotlinx.coroutines.launch

class HistoryFragment : Fragment(R.layout.fragment_history) {

    private var _b: FragmentHistoryBinding? = null
    private val b get() = _b!!

    private lateinit var authRepo: AuthRepository
    private var repo: QuestionRepository? = null

    private lateinit var adapter: QuestionAdapter

    private var all: List<Question> = emptyList()
    private var subjectFilter: String? = null
    private var onlyBookmarked = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _b = FragmentHistoryBinding.bind(view)

        authRepo = AuthRepository(requireContext())
        val uid = authRepo.currentUid ?: return
        repo = QuestionRepository(uid, requireContext())

        adapter = QuestionAdapter(
            onBookmark = { q -> toggleBookmark(q) },
            onOpen     = { q -> recordAnswerReview(q) }
        )

        b.recycler.layoutManager = LinearLayoutManager(requireContext())
        b.recycler.adapter = adapter

        b.edtSearch.doAfterTextChanged { applyFilters() }

        load()
    }

    override fun onResume() {
        super.onResume()
        if (_b != null) load()
    }

    private fun load() {
        viewLifecycleOwner.lifecycleScope.launch {
            all = repo?.recent() ?: emptyList()
            buildSubjectChips()
            applyFilters()
        }
    }

    private fun buildSubjectChips() {
        b.chipSubjects.removeAllViews()

        b.chipSubjects.addView(Chip(requireContext()).apply {
            text = "★ Bookmarked (" + all.count { it.bookmarked } + ")"
            isCheckable = true
            isChecked = onlyBookmarked
            com.kroos.aistudymentor.util.ChipUtils.applyStandardStyle(this)
            setOnClickListener {
                onlyBookmarked = isChecked
                applyFilters()
            }
        })

        all.map { it.subject }.distinct().sorted().forEach { name ->
            val count = all.count { it.subject == name }
            val displayName = AnswerFormatter.sanitizeSubject(name)
            b.chipSubjects.addView(Chip(requireContext()).apply {
                text = displayName + " (" + count + ")"
                isCheckable = true
                isChecked = (subjectFilter == name)
                com.kroos.aistudymentor.util.ChipUtils.applyStandardStyle(this)
                setOnClickListener {
                    subjectFilter = if (isChecked) name else null
                    applyFilters()
                }
            })
        }
    }

    private fun applyFilters() {
        val shown = HistoryFilter.filter(
            questions = all,
            query = b.edtSearch.text.toString(),
            subjectFilter = subjectFilter,
            onlyBookmarked = onlyBookmarked
        )
        adapter.submitList(shown)
        b.txtEmpty.isVisible = shown.isEmpty()
        b.txtCount.text = "Showing " + shown.size + " / " + all.size + " questions"
    }

    private fun toggleBookmark(q: Question) {
        viewLifecycleOwner.lifecycleScope.launch {
            repo?.setBookmark(q.id, !q.bookmarked)
            all = all.map { if (it.id == q.id) it.copy(bookmarked = !q.bookmarked) else it }
            applyFilters()
        }
    }

    private fun recordAnswerReview(q: Question) {
        val uid = authRepo.currentUid ?: return
        if (q.id.isNotBlank()) {
            viewLifecycleOwner.lifecycleScope.launch {
                val gamificationRepo = com.kroos.aistudymentor.data.GamificationRepository(requireContext())
                val result = gamificationRepo.recordAnswerReview(uid, q.id)
                if (result.levelUpOccurred) {
                    com.kroos.aistudymentor.ui.widget.LevelUpDialog.show(requireContext(), result.newLevel)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
