package com.kroos.aistudymentor.ui.profile

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.databinding.DialogEditLearningBinding
import com.kroos.aistudymentor.databinding.DialogEditPersonalBinding
import com.kroos.aistudymentor.databinding.FragmentProfileBinding
import com.kroos.aistudymentor.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.util.Calendar

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private var _b: FragmentProfileBinding? = null
    private val b get() = _b!!

    private lateinit var authRepo: AuthRepository
    private var currentProfile: UserProfile? = null

    private val allSubjects = listOf(
        "Math", "Physics", "Chemistry", "Biology", "Programming", "History", "Foreign Language"
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _b = FragmentProfileBinding.bind(view)

        authRepo = AuthRepository(requireContext())

        val currentUser = FirebaseAuth.getInstance().currentUser
        val email = currentUser?.email ?: "student@aistudy.com"
        b.txtProfileEmail.text = "Email: " + email

        loadProfile()

        b.btnEditPersonal.setOnClickListener {
            showEditPersonalDialog()
        }

        b.btnEditLearning.setOnClickListener {
            showEditLearningDialog()
        }
    }

    private fun loadProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            currentProfile = authRepo.profile()
            val p = currentProfile
            val currentUser = FirebaseAuth.getInstance().currentUser
            val email = currentUser?.email ?: "student@aistudy.com"
            val defaultName = email.substringBefore("@").replaceFirstChar { it.uppercase() }

            if (p != null) {
                b.txtProfileName.text = p.name.ifBlank { currentUser?.displayName ?: defaultName }
                b.txtLevel.text = "Education Level: " + p.level.ifBlank { "Not provided" }
                b.txtSubjects.text = "Favorite Subjects: " + if (p.subjects.isNotEmpty()) p.subjects.joinToString(", ") else "Not provided"
                b.txtStyle.text = "Explanation Style: " + p.style.ifBlank { "Step-by-step" }

                val displayDob = formatDobForDisplay(p.dob)
                b.txtDob.text = "Date of Birth: " + displayDob.ifBlank { "Not provided" }
                b.txtPhone.text = "Phone Number: " + p.phoneNumber.ifBlank { "Not provided" }
                b.txtBio.text = "Bio: " + p.bio.ifBlank { "Not provided" }
            } else {
                b.txtProfileName.text = currentUser?.displayName ?: defaultName
                b.txtLevel.text = "Education Level: Not provided"
                b.txtSubjects.text = "Favorite Subjects: Not provided"
                b.txtStyle.text = "Explanation Style: Not provided"
                b.txtDob.text = "Date of Birth: Not provided"
                b.txtPhone.text = "Phone Number: Not provided"
                b.txtBio.text = "Bio: Not provided"
            }
        }
    }

    private fun showEditPersonalDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_personal, null)
        val dialogBinding = DialogEditPersonalBinding.bind(dialogView)

        val currentUser = FirebaseAuth.getInstance().currentUser
        val email = currentUser?.email ?: "student@aistudy.com"
        val defaultName = email.substringBefore("@").replaceFirstChar { it.uppercase() }
        val curName = currentProfile?.name?.ifBlank { currentUser?.displayName ?: defaultName } ?: defaultName

        dialogBinding.edtName.setText(curName)
        val curDob = currentProfile?.dob.orEmpty()
        dialogBinding.edtDob.setText(formatDobForDisplay(curDob))
        dialogBinding.edtPhone.setText(currentProfile?.phoneNumber.orEmpty())
        dialogBinding.edtBio.setText(currentProfile?.bio.orEmpty())

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()

        val btnSavePersonal = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        val btnCancelPersonal = dialog.getButton(AlertDialog.BUTTON_NEGATIVE)

        btnSavePersonal?.setTextColor(android.graphics.Color.BLACK)
        btnSavePersonal?.setTypeface(null, android.graphics.Typeface.BOLD)
        btnCancelPersonal?.setTextColor(android.graphics.Color.BLACK)
        btnCancelPersonal?.setTypeface(null, android.graphics.Typeface.BOLD)

        btnSavePersonal?.setOnClickListener {
            val name = dialogBinding.edtName.text.toString().trim()
            val phone = dialogBinding.edtPhone.text.toString().trim()
            val bio = dialogBinding.edtBio.text.toString().trim()

            val rawDobInput = dialogBinding.edtDob.text.toString().trim()
            val dobValidation = validateDob(rawDobInput)

            if (!dobValidation.isValid) {
                dialogBinding.tilDob.error = dobValidation.errorMessage
                return@setOnClickListener
            } else {
                dialogBinding.tilDob.error = null
            }

            savePersonalProfile(name, dobValidation.formattedForStorage, phone, bio)
            dialog.dismiss()
        }
    }

    private fun showEditLearningDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_learning, null)
        val dialogBinding = DialogEditLearningBinding.bind(dialogView)

        val levels = arrayOf("Middle School", "High School", "University")
        val styles = arrayOf("Concise", "Step-by-step", "Detailed")

        val levelAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, levels)
        val styleAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, styles)

        dialogBinding.spLevel.adapter = levelAdapter
        dialogBinding.spStyle.adapter = styleAdapter

        val curLevel = currentProfile?.level ?: levels[1]
        val curStyle = currentProfile?.style ?: styles[1]

        dialogBinding.spLevel.setSelection(levels.indexOf(curLevel).coerceAtLeast(0))
        dialogBinding.spStyle.setSelection(styles.indexOf(curStyle).coerceAtLeast(0))

        val selectedSubjectsSet = mutableSetOf<String>()
        selectedSubjectsSet.addAll(currentProfile?.subjects ?: emptyList())

        fun updateSubjectsDisplay() {
            if (selectedSubjectsSet.isEmpty()) {
                dialogBinding.txtSelectedSubjectsDisplay.text = "No subjects selected"
            } else {
                dialogBinding.txtSelectedSubjectsDisplay.text = selectedSubjectsSet.joinToString(", ")
            }
        }

        updateSubjectsDisplay()

        dialogBinding.cardSelectSubjects.setOnClickListener {
            val builder = AlertDialog.Builder(requireContext())
            val checkedItems = BooleanArray(allSubjects.size) { i -> selectedSubjectsSet.contains(allSubjects[i]) }
            builder.setTitle("Favorite Subjects")
            builder.setMultiChoiceItems(allSubjects.toTypedArray(), checkedItems) { _, which, isChecked ->
                val subject = allSubjects[which]
                if (isChecked) selectedSubjectsSet.add(subject) else selectedSubjectsSet.remove(subject)
            }
            builder.setPositiveButton("OK") { _, _ -> updateSubjectsDisplay() }
            builder.setNegativeButton("Cancel", null)
            val d = builder.create()
            d.show()
            d.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(android.graphics.Color.BLACK)
            d.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(android.graphics.Color.BLACK)
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()

        val btnSaveLearning = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        val btnCancelLearning = dialog.getButton(AlertDialog.BUTTON_NEGATIVE)

        btnSaveLearning?.setTextColor(android.graphics.Color.BLACK)
        btnSaveLearning?.setTypeface(null, android.graphics.Typeface.BOLD)
        btnCancelLearning?.setTextColor(android.graphics.Color.BLACK)
        btnCancelLearning?.setTypeface(null, android.graphics.Typeface.BOLD)

        btnSaveLearning?.setOnClickListener {
            val level = dialogBinding.spLevel.selectedItem.toString()
            val style = dialogBinding.spStyle.selectedItem.toString()

            saveLearningProfile(level, style, selectedSubjectsSet.toList())
            dialog.dismiss()
        }
    }

    private fun savePersonalProfile(name: String, dob: String, phone: String, bio: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            authRepo.updatePersonalProfile(name, dob, phone, bio)
                .onSuccess {
                    Toast.makeText(requireContext(), "Personal profile updated successfully!", Toast.LENGTH_SHORT).show()
                    loadProfile()
                }
                .onFailure {
                    Toast.makeText(requireContext(), "Error: " + (it.message ?: ""), Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun saveLearningProfile(level: String, style: String, subjects: List<String>) {
        viewLifecycleOwner.lifecycleScope.launch {
            authRepo.updateLearningProfile(level, style, subjects)
                .onSuccess {
                    Toast.makeText(requireContext(), "Learning profile updated successfully!", Toast.LENGTH_SHORT).show()
                    loadProfile()
                }
                .onFailure {
                    Toast.makeText(requireContext(), "Error: " + (it.message ?: ""), Toast.LENGTH_SHORT).show()
                }
        }
    }

    private data class DobValidationResult(
        val isValid: Boolean,
        val formattedForStorage: String = "",
        val errorMessage: String? = null
    )

    private fun validateDob(input: String): DobValidationResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return DobValidationResult(isValid = true, formattedForStorage = "")
        }

        val parts = trimmed.split("/", "-")
        if (parts.size != 3) {
            return DobValidationResult(
                isValid = false,
                errorMessage = "Format must be DD/MM/YYYY (e.g. 16/02/2012)"
            )
        }

        val day = parts[0].toIntOrNull()
        val month = parts[1].toIntOrNull()
        val year = parts[2].toIntOrNull()

        if (day == null || month == null || year == null || year < 1900 || parts[2].length != 4) {
            return DobValidationResult(
                isValid = false,
                errorMessage = "Invalid date of birth (e.g. 16/02/2012)"
            )
        }

        val cal = Calendar.getInstance()
        cal.isLenient = false
        try {
            cal.set(Calendar.YEAR, year)
            cal.set(Calendar.MONTH, month - 1)
            cal.set(Calendar.DAY_OF_MONTH, day)
            cal.time
        } catch (e: Exception) {
            return DobValidationResult(
                isValid = false,
                errorMessage = "Date of birth does not exist on calendar (e.g. 32/15/2012)"
            )
        }

        val today = Calendar.getInstance()
        if (cal.after(today)) {
            return DobValidationResult(
                isValid = false,
                errorMessage = "Date of birth cannot be in the future"
            )
        }

        val formattedDay = day.toString().padStart(2, '0')
        val formattedMonth = month.toString().padStart(2, '0')
        val storageFormat = "$year-$formattedMonth-$formattedDay"

        return DobValidationResult(
            isValid = true,
            formattedForStorage = storageFormat
        )
    }

    private fun formatDobForDisplay(dob: String): String {
        if (dob.isBlank()) return ""
        return if (dob.contains("-")) {
            val parts = dob.split("-")
            if (parts.size == 3 && parts[0].length == 4) {
                "${parts[2]}/${parts[1]}/${parts[0]}"
            } else dob
        } else dob
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
