package com.kroos.aistudymentor.ui.quiz

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.data.QuestionRepository
import com.kroos.aistudymentor.databinding.FragmentQuizBinding
import com.kroos.aistudymentor.model.Question
import com.kroos.aistudymentor.util.ChipUtils
import com.kroos.aistudymentor.util.Hashing
import com.kroos.aistudymentor.util.KeyboardUtils
import kotlinx.coroutines.launch

class QuizFragment : Fragment(R.layout.fragment_quiz) {

    private var _b: FragmentQuizBinding? = null
    private val b get() = _b!!

    private lateinit var authRepo: AuthRepository
    private var questionRepo: QuestionRepository? = null
    private lateinit var adapter: SourceQuestionAdapter

    private var availableSubjects: List<String> = emptyList()
    private var selectedSubject: String = ""
    private var selectedDifficulty: String? = null // "EASY", "MODERATE", "HARD"
    private var currentSubjectQuestions: List<Question> = emptyList()

    private var resetScrollOnReturn = false

    private val quizLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            resetScrollOnReturn = true
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _b = FragmentQuizBinding.bind(view)

        authRepo = AuthRepository(requireContext())
        val uid = authRepo.currentUid
        if (uid != null) {
            questionRepo = QuestionRepository(uid, requireContext())
        }

        // Setup keyboard-aware layout and scrolling for Quiz screen (top status bar inset handled by MainActivity toolbar)
        KeyboardUtils.setupKeyboardAwareLayout(
            rootView = b.scrollView,
            scrollContainer = b.scrollView,
            isTopInsetHandledByParent = true,
            extraBottomPaddingDp = 10
        )

        b.scrollView.setOnTouchListener { _, _ ->
            hideKeyboard()
            false
        }

        b.edtQuestionCount.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                hideKeyboard()
                b.edtQuestionCount.clearFocus()
                true
            } else {
                false
            }
        }

        b.edtQuestionCount.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                b.scrollView.post {
                    KeyboardUtils.scrollToBottomView(
                        scrollContainer = b.scrollView,
                        targetView = b.btnStartPractice,
                        bottomMarginDp = 10
                    )
                }
            }
        }

        adapter = SourceQuestionAdapter { count ->
            b.txtSelectedCount.text = "Selected: $count questions"
        }

        b.recyclerSourceQuestions.layoutManager = LinearLayoutManager(requireContext())
        b.recyclerSourceQuestions.adapter = adapter

        b.btnSelectAll.setOnClickListener { adapter.selectAll() }
        b.btnClearSelection.setOnClickListener { adapter.clearSelection() }

        b.edtSearchSourceQuestions.doAfterTextChanged {
            filterSourceQuestions(it?.toString().orEmpty())
        }

        setupDifficultyCards()
        setupChipStyles()

        b.btnStartPractice.setOnClickListener { startPractice() }

        loadSubjects()
    }

    override fun onResume() {
        super.onResume()
        if (_b != null) {
            loadSubjects()
            if (resetScrollOnReturn) {
                resetScrollOnReturn = false
                resetQuizConfiguration()
                resetScrollToTop()
            }
        }
    }

    private fun resetQuizConfiguration() {
        _b?.let { binding ->
            // 1. Difficulty: Clear selected difficulty (Easy, Medium, Hard unselected)
            selectedDifficulty = null
            setupDifficultyCards()

            // 2. Subject: Clear selected subject (No subject selected)
            selectedSubject = ""
            buildSubjectChips()

            // 3. Source Questions: Deselect all questions, clear search, set count to 0
            adapter.clearSelection()
            binding.edtSearchSourceQuestions.setText("")
            binding.txtSelectedCount.text = "Selected: 0 questions"
            loadSourceQuestionsForSelectedSubject()

            // 4. Question Types: Clear all selected question types
            setupChipStyles()

            // 5. Number of Questions: Restore original empty/default input state
            binding.edtQuestionCount.setText("")
            binding.tilQuestionCount.error = null
        }
    }

    private fun resetScrollToTop() {
        _b?.let { binding ->
            hideKeyboard()
            binding.layoutQuizContent.requestFocus()
            binding.scrollView.post {
                binding.scrollView.scrollTo(0, 0)
            }
        }
    }

    private fun setupChipStyles() {
        b.chipTypeMultipleChoice.isChecked = false
        b.chipTypeShortAnswer.isChecked = false
        b.chipTypeFillBlank.isChecked = false

        ChipUtils.applyStandardStyle(b.chipTypeMultipleChoice)
        ChipUtils.applyStandardStyle(b.chipTypeShortAnswer)
        ChipUtils.applyStandardStyle(b.chipTypeFillBlank)
    }

    private fun setupDifficultyCards() {
        b.txtSelectedDifficultyValue.text = "Not selected"
        b.txtSelectedDifficultyValue.setTextColor(ContextCompat.getColor(requireContext(), R.color.muted))
        b.txtSelectedDifficultyValue.setTypeface(null, android.graphics.Typeface.NORMAL)

        updateCardSelection(b.cardEasy, isSelected = false)
        updateCardSelection(b.cardModerate, isSelected = false)
        updateCardSelection(b.cardHard, isSelected = false)

        b.cardEasy.setOnClickListener {
            selectedDifficulty = "EASY"
            b.txtSelectedDifficultyValue.text = "Easy (Basic)"
            b.txtSelectedDifficultyValue.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue))
            b.txtSelectedDifficultyValue.setTypeface(null, android.graphics.Typeface.NORMAL)

            updateCardSelection(b.cardEasy, true)
            updateCardSelection(b.cardModerate, false)
            updateCardSelection(b.cardHard, false)
        }

        b.cardModerate.setOnClickListener {
            selectedDifficulty = "MODERATE"
            b.txtSelectedDifficultyValue.text = "Medium (Standard)"
            b.txtSelectedDifficultyValue.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue))
            b.txtSelectedDifficultyValue.setTypeface(null, android.graphics.Typeface.NORMAL)

            updateCardSelection(b.cardEasy, false)
            updateCardSelection(b.cardModerate, true)
            updateCardSelection(b.cardHard, false)
        }

        b.cardHard.setOnClickListener {
            selectedDifficulty = "HARD"
            b.txtSelectedDifficultyValue.text = "Hard (Advanced)"
            b.txtSelectedDifficultyValue.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue))
            b.txtSelectedDifficultyValue.setTypeface(null, android.graphics.Typeface.NORMAL)

            updateCardSelection(b.cardEasy, false)
            updateCardSelection(b.cardModerate, false)
            updateCardSelection(b.cardHard, true)
        }
    }

    private fun updateCardSelection(card: MaterialCardView, isSelected: Boolean) {
        val density = resources.displayMetrics.density
        if (isSelected) {
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.brand_blue_light))
            card.strokeColor = ContextCompat.getColor(requireContext(), R.color.brand_blue)
            card.strokeWidth = (2 * density).toInt()
        } else {
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.card_bg))
            card.strokeColor = ContextCompat.getColor(requireContext(), R.color.divider)
            card.strokeWidth = (1 * density).toInt()
        }
    }

    private fun loadSubjects() {
        val uid = authRepo.currentUid ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val questions = QuestionRepository(uid, requireContext()).recent(100)
            availableSubjects = questions
                .map { it.subject }
                .filter { it.isNotBlank() && !it.equals("Khác", ignoreCase = true) }
                .distinct()
                .sorted()

            if (availableSubjects.isEmpty()) {
                b.txtNoSubjects.isVisible = true
                b.chipQuizSubjects.removeAllViews()
                b.btnStartPractice.isEnabled = false
                adapter.submitList(emptyList())
                updateRecyclerHeight(0)
                return@launch
            }

            b.txtNoSubjects.isVisible = false
            b.btnStartPractice.isEnabled = true

            if (!availableSubjects.contains(selectedSubject)) {
                selectedSubject = ""
            }

            buildSubjectChips()
            loadSourceQuestionsForSelectedSubject()
        }
    }

    private fun buildSubjectChips() {
        b.chipQuizSubjects.removeAllViews()
        availableSubjects.forEach { subject ->
            val chip = Chip(requireContext()).apply {
                text = subject
                isCheckable = true
                isChecked = (subject == selectedSubject)
                ChipUtils.applyStandardStyle(this)
                setOnClickListener {
                    selectedSubject = if (selectedSubject == subject) "" else subject
                    buildSubjectChips()
                    loadSourceQuestionsForSelectedSubject()
                }
            }
            b.chipQuizSubjects.addView(chip)
        }
    }

    private fun loadSourceQuestionsForSelectedSubject() {
        if (selectedSubject.isBlank()) {
            currentSubjectQuestions = emptyList()
            _b?.edtSearchSourceQuestions?.setText("")
            b.txtNoSourceQuestions.text = "Please select a subject to view source questions."
            b.txtNoSourceQuestions.isVisible = true
            adapter.submitList(emptyList())
            updateRecyclerHeight(0)
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            val allQuestions = questionRepo?.recent(100) ?: emptyList()
            currentSubjectQuestions = allQuestions.filter { it.subject == selectedSubject }
            _b?.edtSearchSourceQuestions?.setText("")

            if (currentSubjectQuestions.isEmpty()) {
                b.txtNoSourceQuestions.text = "No questions found for this subject."
                b.txtNoSourceQuestions.isVisible = true
                adapter.submitList(emptyList())
                updateRecyclerHeight(0)
            } else {
                b.txtNoSourceQuestions.isVisible = false
                adapter.submitList(currentSubjectQuestions)
                updateRecyclerHeight(currentSubjectQuestions.size)
            }
        }
    }

    private fun filterSourceQuestions(query: String) {
        val normalized = Hashing.normalize(query.trim())
        val filtered = if (normalized.isEmpty()) {
            currentSubjectQuestions
        } else {
            currentSubjectQuestions.filter { Hashing.normalize(it.text).contains(normalized) }
        }

        if (filtered.isEmpty()) {
            b.txtNoSourceQuestions.isVisible = true
            b.txtNoSourceQuestions.text = "No questions match your search."
            updateRecyclerHeight(0)
        } else {
            b.txtNoSourceQuestions.isVisible = false
            updateRecyclerHeight(filtered.size)
        }
        adapter.filterList(filtered)
    }

    private fun updateRecyclerHeight(itemCount: Int) {
        if (_b == null) return
        val density = resources.displayMetrics.density
        if (itemCount > 3) {
            b.recyclerSourceQuestions.layoutParams.height = (186 * density).toInt()
        } else {
            b.recyclerSourceQuestions.layoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT
        }
        b.recyclerSourceQuestions.requestLayout()
    }

    private fun startPractice() {
        if (selectedDifficulty.isNullOrBlank()) {
            Toast.makeText(requireContext(), "Please select a difficulty level.", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedSubject.isBlank()) {
            Toast.makeText(requireContext(), "Please select a subject.", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedQuestionTexts = adapter.getSelectedQuestionTexts()
        if (selectedQuestionTexts.isEmpty()) {
            Toast.makeText(requireContext(), "Please select at least 1 source question for practice.", Toast.LENGTH_LONG).show()
            return
        }

        val chosenTypes = ArrayList<String>()
        if (b.chipTypeMultipleChoice.isChecked) chosenTypes.add("MULTIPLE_CHOICE")
        if (b.chipTypeShortAnswer.isChecked) chosenTypes.add("SHORT_ANSWER")
        if (b.chipTypeFillBlank.isChecked) chosenTypes.add("FILL_BLANK")

        if (chosenTypes.isEmpty()) {
            Toast.makeText(requireContext(), "Please select at least 1 question type.",
                Toast.LENGTH_SHORT).show()
            return
        }

        val countInputStr = b.edtQuestionCount.text?.toString()?.trim().orEmpty()
        val questionCount = countInputStr.toIntOrNull()

        if (countInputStr.isEmpty() || questionCount == null || questionCount < 1) {
            b.tilQuestionCount.error = "Please enter a question count of 1 or higher."
            return
        } else if (questionCount > 20) {
            b.tilQuestionCount.error = "Maximum 20 questions allowed per practice session."
            return
        } else {
            b.tilQuestionCount.error = null
        }

        hideKeyboard()
        _b?.let { binding ->
            binding.edtQuestionCount.clearFocus()
            binding.edtSearchSourceQuestions.clearFocus()
            binding.scrollView.isFocusableInTouchMode = true
            binding.scrollView.requestFocus()
        }

        quizLauncher.launch(
            Intent(requireContext(), QuizActivity::class.java)
                .putExtra("subject", selectedSubject)
                .putExtra("difficulty", selectedDifficulty!!)
                .putStringArrayListExtra("types", chosenTypes)
                .putExtra("count", questionCount)
                .putStringArrayListExtra("sourceQuestions", selectedQuestionTexts)
        )
    }

    private fun hideKeyboard() {
        val ctx = context ?: return
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return

        _b?.let { binding ->
            binding.edtQuestionCount.clearFocus()
            binding.edtSearchSourceQuestions.clearFocus()
            binding.layoutQuizContent.clearFocus()
            binding.layoutQuizContent.requestFocus()
        }

        val currentFocusView = activity?.currentFocus
        if (currentFocusView != null) {
            imm.hideSoftInputFromWindow(currentFocusView.windowToken, 0)
            currentFocusView.clearFocus()
        }

        val viewToken = view?.windowToken
        if (viewToken != null) {
            imm.hideSoftInputFromWindow(viewToken, 0)
        }

        _b?.scrollView?.windowToken?.let { token ->
            imm.hideSoftInputFromWindow(token, 0)
        }
        _b?.edtQuestionCount?.windowToken?.let { token ->
            imm.hideSoftInputFromWindow(token, 0)
        }
        _b?.edtSearchSourceQuestions?.windowToken?.let { token ->
            imm.hideSoftInputFromWindow(token, 0)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
