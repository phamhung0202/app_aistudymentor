package com.kroos.aistudymentor.ui.quiz

import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.data.QuestionRepository
import com.kroos.aistudymentor.data.QuizRepository
import com.kroos.aistudymentor.databinding.ActivityPracticeSetupBinding
import com.kroos.aistudymentor.model.ProgressCalculator
import com.kroos.aistudymentor.model.Question
import com.kroos.aistudymentor.util.ChipUtils
import com.kroos.aistudymentor.util.Hashing
import kotlinx.coroutines.launch

class PracticeSetupActivity : AppCompatActivity() {

    private var _b: ActivityPracticeSetupBinding? = null
    private val b get() = _b!!

    private lateinit var authRepo: AuthRepository
    private var questionRepo: QuestionRepository? = null

    private lateinit var adapter: SourceQuestionAdapter

    private var availableSubjects: List<String> = emptyList()
    private var selectedSubject: String = ""
    private var currentSubjectQuestions: List<Question> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.kroos.aistudymentor.util.StatusBarUtils.setupStatusBar(this, isLightBackground = true)
        _b = ActivityPracticeSetupBinding.inflate(layoutInflater)
        setContentView(b.root)

        ViewCompat.setOnApplyWindowInsetsListener(b.rootPracticeSetup) { _, insets ->
            val statusBarInset = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val navBarInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val isKeyboardOpen = insets.isVisible(WindowInsetsCompat.Type.ime())

            b.toolbar.setPadding(0, statusBarInset.top, 0, 0)

            val extraBottomPadding = (16 * resources.displayMetrics.density).toInt()
            b.layoutBottomAction.setPadding(
                b.layoutBottomAction.paddingLeft,
                b.layoutBottomAction.paddingTop,
                b.layoutBottomAction.paddingRight,
                if (isKeyboardOpen) 0 else (navBarInset.bottom + extraBottomPadding)
            )

            if (isKeyboardOpen && b.edtSearchSourceQuestions.hasFocus()) {
                scrollToSearchField()
            }

            insets
        }

        b.scrollView.addOnLayoutChangeListener { _, _, _, _, bottom, _, _, _, oldBottom ->
            if (bottom < oldBottom && b.edtSearchSourceQuestions.hasFocus()) {
                scrollToSearchField()
            }
        }

        b.toolbar.setNavigationOnClickListener {
            finish()
        }

        authRepo = AuthRepository(this)
        val uid = authRepo.currentUid ?: run {
            finish()
            return
        }
        questionRepo = QuestionRepository(uid, this)

        adapter = SourceQuestionAdapter { count ->
            updateSelectedCountText(count)
        }

        b.recyclerSourceQuestions.layoutManager = LinearLayoutManager(this)
        b.recyclerSourceQuestions.adapter = adapter

        b.btnSelectAll.setOnClickListener { adapter.selectAll() }
        b.btnClearSelection.setOnClickListener { adapter.clearSelection() }

        b.layoutToggleQuestionPanel.setOnClickListener {
            val isPanelVisible = b.layoutQuestionPanelContainer.isVisible
            b.layoutQuestionPanelContainer.isVisible = !isPanelVisible
            b.txtToggleLabel.text = if (isPanelVisible) "Show question list" else "Hide question list"
        }

        b.edtSearchSourceQuestions.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                scrollToSearchField()
            }
        }

        b.edtSearchSourceQuestions.doAfterTextChanged {
            filterSourceQuestions(it?.toString().orEmpty())
        }

        setupChipStyles()

        b.btnStartPractice.setOnClickListener { startPractice() }

        updateQuestionResultsState(emptyList(), isSubjectEmpty = true)

        loadSubjects()
    }

    private fun scrollToSearchField() {
        b.scrollView.post {
            if (_b == null) return@post
            val rect = Rect()
            b.edtSearchSourceQuestions.getDrawingRect(rect)
            b.scrollView.offsetDescendantRectToMyCoords(b.edtSearchSourceQuestions, rect)
            val density = resources.displayMetrics.density
            val targetY = (rect.top - (12 * density).toInt()).coerceAtLeast(0)
            b.scrollView.smoothScrollTo(0, targetY)
        }
    }

    private fun setupChipStyles() {
        ChipUtils.applyStandardStyle(b.chipTypeMultipleChoice)
        ChipUtils.applyStandardStyle(b.chipTypeShortAnswer)
        ChipUtils.applyStandardStyle(b.chipTypeFillBlank)

        ChipUtils.applyStandardStyle(b.chipCount5)
        ChipUtils.applyStandardStyle(b.chipCount10)
        ChipUtils.applyStandardStyle(b.chipCount15)
        ChipUtils.applyStandardStyle(b.chipCount20)
    }

    private fun loadSubjects() {
        val uid = authRepo.currentUid ?: return
        lifecycleScope.launch {
            val questions = QuestionRepository(uid, this@PracticeSetupActivity).recent()
            val quizzes = QuizRepository(uid, this@PracticeSetupActivity).all()
            val p = ProgressCalculator.compute(questions, quizzes)

            availableSubjects = p.subjectStats
                .map { it.subject }
                .filter { it.isNotBlank() && !it.equals("Khác", ignoreCase = true) && !it.equals("Other", ignoreCase = true) }

            if (availableSubjects.isEmpty()) {
                updateQuestionResultsState(emptyList(), isSubjectEmpty = true)
                Toast.makeText(this@PracticeSetupActivity, "Please ask a few questions in academic subjects before starting practice.", Toast.LENGTH_LONG).show()
                return@launch
            }

            val preselected = intent.getStringExtra("subject") ?: availableSubjects.first()
            selectedSubject = if (availableSubjects.contains(preselected)) preselected else availableSubjects.first()

            buildSubjectChips()
            loadSourceQuestionsForSelectedSubject()
        }
    }

    private fun buildSubjectChips() {
        b.chipSubjects.removeAllViews()
        availableSubjects.forEach { subject ->
            val chip = Chip(this).apply {
                text = subject
                isCheckable = true
                isChecked = (subject == selectedSubject)
                ChipUtils.applyStandardStyle(this)
                setOnClickListener {
                    if (selectedSubject != subject) {
                        selectedSubject = subject
                        buildSubjectChips()
                        loadSourceQuestionsForSelectedSubject()
                    }
                }
            }
            b.chipSubjects.addView(chip)
        }
    }

    private fun loadSourceQuestionsForSelectedSubject() {
        lifecycleScope.launch {
            val allQuestions = questionRepo?.recent(100) ?: emptyList()
            currentSubjectQuestions = allQuestions.filter { it.subject == selectedSubject }
            b.edtSearchSourceQuestions.setText("")

            updateQuestionResultsState(currentSubjectQuestions, isSubjectEmpty = currentSubjectQuestions.isEmpty())
        }
    }

    private fun filterSourceQuestions(query: String) {
        val normalized = Hashing.normalize(query.trim())
        val filtered = if (normalized.isEmpty()) {
            currentSubjectQuestions
        } else {
            currentSubjectQuestions.filter { Hashing.normalize(it.text).contains(normalized) }
        }

        updateQuestionResultsState(filtered, isSubjectEmpty = currentSubjectQuestions.isEmpty())
    }

    private fun updateQuestionResultsState(filteredQuestions: List<Question>, isSubjectEmpty: Boolean) {
        val hasMatchingQuestions = filteredQuestions.isNotEmpty()

        if (hasMatchingQuestions) {
            b.txtNoSourceQuestions.isVisible = false
            b.layoutToggleQuestionPanel.isVisible = true
            b.layoutSectionQuestionTypes.isVisible = true
            b.layoutSectionQuestionCount.isVisible = true
            b.layoutBottomAction.isVisible = true
            adapter.filterList(filteredQuestions)

            val density = resources.displayMetrics.density
            val itemCount = filteredQuestions.size
            if (itemCount > 3) {
                b.recyclerSourceQuestions.layoutParams.height = (186 * density).toInt()
            } else {
                b.recyclerSourceQuestions.layoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT
            }
            b.recyclerSourceQuestions.requestLayout()
        } else {
            b.txtNoSourceQuestions.isVisible = true
            b.txtNoSourceQuestions.text = if (isSubjectEmpty) {
                "No questions found for this subject."
            } else {
                "No questions match your search."
            }
            b.layoutToggleQuestionPanel.isVisible = false
            b.layoutQuestionPanelContainer.isVisible = false
            b.layoutSectionQuestionTypes.isVisible = false
            b.layoutSectionQuestionCount.isVisible = false
            b.layoutBottomAction.isVisible = false
            adapter.filterList(emptyList())
        }
    }

    private fun updateSelectedCountText(count: Int) {
        b.txtSelectedCount.text = "Selected: $count questions"
    }

    private fun startPractice() {
        if (selectedSubject.isBlank()) {
            Toast.makeText(this, "Please select a subject.", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedQuestionTexts = adapter.getSelectedQuestionTexts()
        if (selectedQuestionTexts.isEmpty()) {
            Toast.makeText(this, "Please select at least 1 source question for practice.", Toast.LENGTH_LONG).show()
            return
        }

        val chosenTypes = ArrayList<String>()
        if (b.chipTypeMultipleChoice.isChecked) chosenTypes.add("MULTIPLE_CHOICE")
        if (b.chipTypeShortAnswer.isChecked) chosenTypes.add("SHORT_ANSWER")
        if (b.chipTypeFillBlank.isChecked) chosenTypes.add("FILL_BLANK")

        if (chosenTypes.isEmpty()) {
            Toast.makeText(this, "Please select at least 1 question type.", Toast.LENGTH_SHORT).show()
            return
        }

        val questionCount = when {
            b.chipCount5.isChecked -> 5
            b.chipCount10.isChecked -> 10
            b.chipCount15.isChecked -> 15
            b.chipCount20.isChecked -> 20
            else -> 5
        }

        val difficulty = intent.getStringExtra("difficulty") ?: "MODERATE"

        startActivity(
            Intent(this, QuizActivity::class.java)
                .putExtra("subject", selectedSubject)
                .putExtra("difficulty", difficulty)
                .putStringArrayListExtra("types", chosenTypes)
                .putExtra("count", questionCount)
                .putStringArrayListExtra("sourceQuestions", selectedQuestionTexts)
        )
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        _b = null
    }
}
