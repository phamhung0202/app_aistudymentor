package com.kroos.aistudymentor.ui.settings

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.TransitionManager
import com.google.firebase.auth.FirebaseAuth
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.databinding.DialogEditLearningBinding
import com.kroos.aistudymentor.databinding.DialogEditPersonalBinding
import com.kroos.aistudymentor.databinding.FragmentSettingsBinding
import com.kroos.aistudymentor.model.UserProfile
import com.kroos.aistudymentor.ui.auth.LoginActivity
import com.kroos.aistudymentor.ui.widget.AvatarWithFrameView
import com.kroos.aistudymentor.util.AvatarStorageHelper
import kotlinx.coroutines.launch
import java.util.Calendar

class SettingsFragment : Fragment(R.layout.fragment_settings) {

    private var _b: FragmentSettingsBinding? = null
    private val b get() = _b!!

    private lateinit var authRepo: AuthRepository
    private lateinit var gamificationRepo: com.kroos.aistudymentor.data.GamificationRepository
    private var currentProfile: UserProfile? = null

    private enum class Section { PERSONAL, LEARNING, NOTIFICATIONS, GUIDE, NONE }
    private var currentExpandedSection: Section = Section.NONE

    private val allSubjects = listOf(
        "Math", "Physics", "Chemistry", "Biology", "Programming", "History", "Foreign Language"
    )

    private var pendingAvatarUri: Uri? = null
    private var dialogAvatarPreview: AvatarWithFrameView? = null

    private val pickAvatarImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingAvatarUri = uri
            dialogAvatarPreview?.setAvatarImage(uri.toString())
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _b = FragmentSettingsBinding.bind(view)

        authRepo = AuthRepository(requireContext())
        gamificationRepo = com.kroos.aistudymentor.data.GamificationRepository(requireContext())

        loadProfile()
        bindNotificationSwitches()

        b.layoutAvatarContainer.setOnClickListener {
            b.btnEditAvatar.isVisible = true
            showAvatarSelectionDialog()
        }
        b.btnEditAvatar.setOnClickListener {
            showAvatarSelectionDialog()
        }

        b.headerPersonal.setOnClickListener { toggleSection(Section.PERSONAL) }
        b.headerLearning.setOnClickListener { toggleSection(Section.LEARNING) }
        b.headerNotifications.setOnClickListener { toggleSection(Section.NOTIFICATIONS) }
        b.headerGuide.setOnClickListener { toggleSection(Section.GUIDE) }
        b.headerLogout.setOnClickListener { showLogoutConfirmationDialog() }

        b.btnEditPersonal.setOnClickListener { showEditPersonalDialog() }
        b.btnEditLearning.setOnClickListener { showEditLearningDialog() }
    }

    private fun showAvatarSelectionDialog() {
        val uid = authRepo.currentUid ?: return
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_select_avatar, null)

        val preview = dialogView.findViewById<AvatarWithFrameView>(R.id.avatarPreview)
        val btnPick = dialogView.findViewById<Button>(R.id.btnPickFromGallery)
        val btnCancel = dialogView.findViewById<Button>(R.id.btnCancelAvatar)
        val btnConfirm = dialogView.findViewById<Button>(R.id.btnConfirmAvatar)

        dialogAvatarPreview = preview

        viewLifecycleOwner.lifecycleScope.launch {
            val gData = gamificationRepo.getGamificationData(uid)
            preview.setLevel(gData.levelInfo.level)
        }

        val currentAvatarPath = AvatarStorageHelper.getAvatarPath(requireContext(), uid) ?: currentProfile?.avatarPath
        preview.setAvatarImage(currentAvatarPath)

        pendingAvatarUri = null

        btnPick.setOnClickListener {
            pickAvatarImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()

        btnCancel.setOnClickListener {
            dialogAvatarPreview = null
            pendingAvatarUri = null
            dialog.dismiss()
        }

        btnConfirm.setOnClickListener {
            val uriToSave = pendingAvatarUri
            if (uriToSave != null) {
                val savedPath = AvatarStorageHelper.saveAvatar(requireContext(), uid, uriToSave)
                if (savedPath != null) {
                    viewLifecycleOwner.lifecycleScope.launch {
                        authRepo.updateAvatar(uid, savedPath)
                        b.avatarWithFrame.setAvatarImage(savedPath)
                        b.btnEditAvatar.isVisible = true
                        Toast.makeText(requireContext(), "Avatar updated successfully!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(requireContext(), "Failed to save avatar.", Toast.LENGTH_SHORT).show()
                }
            }
            dialogAvatarPreview = null
            pendingAvatarUri = null
            dialog.dismiss()
        }
    }

    private fun toggleSection(section: Section) {
        val targetSection = if (currentExpandedSection == section) Section.NONE else section
        currentExpandedSection = targetSection

        _b?.layoutSettingsContainer?.let { container ->
            TransitionManager.beginDelayedTransition(container)
        }

        val isPersonalExpanded = (targetSection == Section.PERSONAL)
        b.layoutPersonalContent.isVisible = isPersonalExpanded
        b.btnEditPersonal.isVisible = isPersonalExpanded

        val isLearningExpanded = (targetSection == Section.LEARNING)
        b.layoutLearningContent.isVisible = isLearningExpanded
        b.btnEditLearning.isVisible = isLearningExpanded

        b.layoutNotificationsContent.isVisible = (targetSection == Section.NOTIFICATIONS)
        b.layoutGuideContent.isVisible = (targetSection == Section.GUIDE)
    }

    private fun bindNotificationSwitches() {
        val ctx = requireContext()
        b.switchStudyReminders.isChecked = com.kroos.aistudymentor.data.NotificationPrefs.isCategoryEnabled(ctx, com.kroos.aistudymentor.data.NotificationPrefs.CATEGORY_STUDY_REMINDER)
        b.switchMotivation.isChecked = com.kroos.aistudymentor.data.NotificationPrefs.isCategoryEnabled(ctx, com.kroos.aistudymentor.data.NotificationPrefs.CATEGORY_MOTIVATION)
        b.switchWeeklySummary.isChecked = com.kroos.aistudymentor.data.NotificationPrefs.isCategoryEnabled(ctx, com.kroos.aistudymentor.data.NotificationPrefs.CATEGORY_WEEKLY_SUMMARY)
        b.switchLevelUp.isChecked = com.kroos.aistudymentor.data.NotificationPrefs.isCategoryEnabled(ctx, com.kroos.aistudymentor.data.NotificationPrefs.CATEGORY_LEVEL_UP)

        b.switchStudyReminders.setOnCheckedChangeListener { _, isChecked ->
            com.kroos.aistudymentor.data.NotificationPrefs.setCategoryEnabled(ctx, com.kroos.aistudymentor.data.NotificationPrefs.CATEGORY_STUDY_REMINDER, isChecked)
        }
        b.switchMotivation.setOnCheckedChangeListener { _, isChecked ->
            com.kroos.aistudymentor.data.NotificationPrefs.setCategoryEnabled(ctx, com.kroos.aistudymentor.data.NotificationPrefs.CATEGORY_MOTIVATION, isChecked)
        }
        b.switchWeeklySummary.setOnCheckedChangeListener { _, isChecked ->
            com.kroos.aistudymentor.data.NotificationPrefs.setCategoryEnabled(ctx, com.kroos.aistudymentor.data.NotificationPrefs.CATEGORY_WEEKLY_SUMMARY, isChecked)
        }
        b.switchLevelUp.setOnCheckedChangeListener { _, isChecked ->
            com.kroos.aistudymentor.data.NotificationPrefs.setCategoryEnabled(ctx, com.kroos.aistudymentor.data.NotificationPrefs.CATEGORY_LEVEL_UP, isChecked)
        }
    }

    private fun loadProfile() {
        viewLifecycleOwner.lifecycleScope.launch {
            currentProfile = authRepo.profile()
            val p = currentProfile
            val currentUser = FirebaseAuth.getInstance().currentUser
            val email = currentUser?.email ?: "student@aistudy.com"
            val defaultName = email.substringBefore("@").replaceFirstChar { it.uppercase() }

            b.txtEmail.text = "Email: " + email

            val uid = authRepo.currentUid
            if (uid != null) {
                val gData = gamificationRepo.getGamificationData(uid)
                b.avatarWithFrame.setLevel(gData.levelInfo.level)
                val avatarPath = AvatarStorageHelper.getAvatarPath(requireContext(), uid) ?: p?.avatarPath
                b.avatarWithFrame.setAvatarImage(avatarPath)
                if (!avatarPath.isNullOrBlank()) {
                    b.btnEditAvatar.isVisible = true
                }
            } else {
                b.avatarWithFrame.setLevel(1)
                b.avatarWithFrame.setAvatarImage(null)
            }

            if (p != null) {
                b.txtName.text = p.name.ifBlank { currentUser?.displayName ?: defaultName }
                b.txtLevel.text = "Education Level: " + p.level.ifBlank { "Not provided" }
                b.txtSubjects.text = "Favorite Subjects: " + if (p.subjects.isNotEmpty()) p.subjects.joinToString(", ") else "Not provided"
                b.txtStyle.text = "Explanation Style: " + p.style.ifBlank { "Step-by-step" }

                val displayDob = formatDobForDisplay(p.dob)
                b.txtDob.text = "Date of Birth: " + displayDob.ifBlank { "Not provided" }
                b.txtPhone.text = "Phone Number: " + p.phoneNumber.ifBlank { "Not provided" }
                b.txtBio.text = "Bio: " + p.bio.ifBlank { "Not provided" }
            } else {
                b.txtName.text = currentUser?.displayName ?: defaultName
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
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()

        dialogBinding.btnCancelPersonal.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnSavePersonal.setOnClickListener {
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
            showMultiSelectSubjectsDialog(selectedSubjectsSet) {
                updateSubjectsDisplay()
            }
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()

        dialogBinding.btnCancelLearning.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnSaveLearning.setOnClickListener {
            val level = dialogBinding.spLevel.selectedItem.toString()
            val style = dialogBinding.spStyle.selectedItem.toString()

            saveLearningProfile(level, style, selectedSubjectsSet.toList())
            dialog.dismiss()
        }
    }

    private fun showMultiSelectSubjectsDialog(
        selectedSet: MutableSet<String>,
        onSelectionUpdated: () -> Unit
    ) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_select_subjects, null)

        val recycler = dialogView.findViewById<RecyclerView>(R.id.recyclerSubjects)
        val btnCancel = dialogView.findViewById<Button>(R.id.btnCancelSubjects)
        val btnAgree = dialogView.findViewById<Button>(R.id.btnAgreeSubjects)

        val tempSelectedSet = mutableSetOf<String>().apply { addAll(selectedSet) }

        recycler.layoutManager = LinearLayoutManager(requireContext())

        val adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val itemView = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_select_subject, parent, false)
                return object : RecyclerView.ViewHolder(itemView) {}
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                val subject = allSubjects[position]
                val txtName = holder.itemView.findViewById<TextView>(R.id.txtSubjectName)
                val imgCheckmark = holder.itemView.findViewById<ImageView>(R.id.imgCheckmark)

                txtName.text = subject
                val isSelected = tempSelectedSet.contains(subject)

                if (isSelected) {
                    imgCheckmark.setImageResource(R.drawable.ic_checkbox_checked)
                    imgCheckmark.setColorFilter(ContextCompat.getColor(requireContext(), R.color.brand_blue))
                } else {
                    imgCheckmark.setImageResource(R.drawable.ic_checkbox_unchecked)
                    imgCheckmark.clearColorFilter()
                }

                holder.itemView.setOnClickListener {
                    if (tempSelectedSet.contains(subject)) {
                        tempSelectedSet.remove(subject)
                    } else {
                        tempSelectedSet.add(subject)
                    }
                    notifyItemChanged(position)
                }
            }

            override fun getItemCount(): Int = allSubjects.size
        }

        recycler.adapter = adapter

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnAgree.setOnClickListener {
            selectedSet.clear()
            selectedSet.addAll(tempSelectedSet)
            onSelectionUpdated()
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

    private fun showLogoutConfirmationDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_logout_confirmation, null)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()

        val btnCancel = dialogView.findViewById<Button>(R.id.btnCancelLogout)
        val btnConfirm = dialogView.findViewById<Button>(R.id.btnConfirmLogout)

        btnCancel?.setOnClickListener {
            dialog.dismiss()
        }

        btnConfirm?.setOnClickListener {
            dialog.dismiss()
            authRepo.logout()
            startActivity(Intent(requireContext(), LoginActivity::class.java))
            requireActivity().finishAffinity()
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
