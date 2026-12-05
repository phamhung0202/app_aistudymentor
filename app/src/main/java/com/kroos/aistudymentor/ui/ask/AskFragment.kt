package com.kroos.aistudymentor.ui.ask

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.ai.AiRepository
import com.kroos.aistudymentor.ai.AiStats
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.data.QuestionRepository
import com.kroos.aistudymentor.databinding.FragmentAskBinding
import com.kroos.aistudymentor.model.Question
import com.kroos.aistudymentor.model.UserProfile
import com.kroos.aistudymentor.util.Hashing
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

class AskFragment : Fragment(R.layout.fragment_ask) {

    private var _b: FragmentAskBinding? = null
    private val b get() = _b!!

    private lateinit var authRepo: AuthRepository
    private val aiRepo = AiRepository()
    private var profile: UserProfile = UserProfile()

    private val chatAdapter = ChatAdapter()
    private val messageList = mutableListOf<ChatMessage>()
    private var selectedImage: Uri? = null

    private var isKeyboardOpen = false

    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImage = uri
            b.imgPreview.setImageURI(uri)
            b.flImagePreview.isVisible = true
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _b = FragmentAskBinding.bind(view)

        authRepo = AuthRepository(requireContext())

        ViewCompat.setOnApplyWindowInsetsListener(b.rootAsk) { _, insets ->
            val keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            val imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            val sysNavBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            val density = resources.displayMetrics.density
            val extraGapPx = (10 * density).toInt()

            isKeyboardOpen = keyboardVisible

            val bottomPadding = if (keyboardVisible) {
                val baseInset = if (imeBottom > sysNavBottom) imeBottom - sysNavBottom else imeBottom
                baseInset + extraGapPx
            } else {
                0
            }

            b.rootAsk.setPadding(
                b.rootAsk.paddingLeft,
                b.rootAsk.paddingTop,
                b.rootAsk.paddingRight,
                bottomPadding
            )

            updateWelcomeState()
            insets
        }

        b.rootAsk.addOnLayoutChangeListener { _, _, _, _, bottom, _, _, _, oldBottom ->
            if (bottom < oldBottom && messageList.isNotEmpty()) {
                b.recyclerChat.post {
                    b.recyclerChat.smoothScrollToPosition(messageList.size - 1)
                }
            }
        }

        b.edtQuestion.setOnFocusChangeListener { _, _ ->
            updateWelcomeState()
        }

        b.edtQuestion.doAfterTextChanged {
            updateWelcomeState()
        }

        b.recyclerChat.layoutManager = LinearLayoutManager(requireContext()).apply {
            stackFromEnd = true
        }
        b.recyclerChat.adapter = chatAdapter

        updateWelcomeState()

        viewLifecycleOwner.lifecycleScope.launch {
            profile = authRepo.profile() ?: UserProfile()
        }

        b.btnAsk.setOnClickListener { ask() }

        b.btnPickImage.setOnClickListener {
            pickImage.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        b.btnClearImage.setOnClickListener {
            clearSelectedImage()
        }
    }

    override fun onPause() {
        super.onPause()
        resetChatSession()
    }

    private fun resetChatSession() {
        messageList.clear()
        chatAdapter.submitList(emptyList())
        clearSelectedImage()
        _b?.edtQuestion?.setText("")
        _b?.let { updateWelcomeState() }
    }

    private fun ask() {
        val text = b.edtQuestion.text.toString().trim()
        val image = selectedImage
        if (text.length < 5 && image == null) {
            b.edtQuestion.error = "Please enter a question or attach an image"
            return
        }

        val uid = authRepo.currentUid ?: return
        val questionRepo = QuestionRepository(uid, requireContext())
        val userText = if (text.isNotBlank()) text else "(photo question)"

        val userMsg = ChatMessage(text = userText, imageUri = image, isUser = true)
        messageList.add(userMsg)

        val loadingMsg = ChatMessage(text = "", isUser = false, isLoading = true)
        messageList.add(loadingMsg)

        chatAdapter.submitList(messageList.toList()) {
            b.recyclerChat.smoothScrollToPosition(messageList.size - 1)
        }

        b.edtQuestion.setText("")
        clearSelectedImage()
        updateWelcomeState()

        if (image != null) {
            viewLifecycleOwner.lifecycleScope.launch {
                AiStats.apiCalls++
                aiRepo.askWithImage(requireContext(), profile, text.ifBlank { "Please solve the problem in this image." }, image)
                    .onSuccess { answer ->
                        replaceLoadingMessage(
                            ChatMessage(
                                text = answer.full,
                                isUser = false,
                                subject = answer.subject
                            )
                        )
                        val qId = questionRepo.save(
                            Question(
                                text = userText,
                                subject = answer.subject,
                                answer = answer.full,
                                hash = ""
                            )
                        )
                        val gamificationRepo = com.kroos.aistudymentor.data.GamificationRepository(requireContext())
                        val awardResult = gamificationRepo.recordQuestionAsked(uid, qId)
                        if (awardResult.levelUpOccurred) {
                            com.kroos.aistudymentor.ui.widget.LevelUpDialog.show(requireContext(), awardResult.newLevel)
                        }
                    }
                    .onFailure { error ->
                        replaceLoadingMessage(
                            ChatMessage(
                                text = error.message ?: "An error occurred while sending the image.",
                                isUser = false
                            )
                        )
                    }
            }
            return
        }

        val hash = Hashing.of(text)

        viewLifecycleOwner.lifecycleScope.launch {
            val cached = questionRepo.findByHash(hash)
            if (cached != null) {
                Log.d("AiCost", "CACHE HIT - khong goi API")
                AiStats.cacheHits++

                val cacheDate = DateFormat.getDateInstance().format(Date(cached.createdAt))
                replaceLoadingMessage(
                    ChatMessage(
                        text = cached.answer,
                        isUser = false,
                        subject = cached.subject,
                        statusMessage = "Retrieved from memory on $cacheDate"
                    )
                )
                return@launch
            }

            Log.d("AiCost", "CACHE MISS - goi API")
            AiStats.apiCalls++

            aiRepo.ask(profile, text)
                .onSuccess { answer ->
                    replaceLoadingMessage(
                        ChatMessage(
                            text = answer.full,
                            isUser = false,
                            subject = answer.subject
                        )
                    )
                    val qId = questionRepo.save(
                        Question(
                            text = text,
                            subject = answer.subject,
                            answer = answer.full,
                            hash = hash
                        )
                    )
                    val gamificationRepo = com.kroos.aistudymentor.data.GamificationRepository(requireContext())
                    val awardResult = gamificationRepo.recordQuestionAsked(uid, qId)
                    if (awardResult.levelUpOccurred) {
                        com.kroos.aistudymentor.ui.widget.LevelUpDialog.show(requireContext(), awardResult.newLevel)
                    }
                }
                .onFailure { error ->
                    replaceLoadingMessage(
                        ChatMessage(
                            text = error.message ?: "No response received from AI.",
                            isUser = false
                        )
                    )
                }
        }
    }

    private fun replaceLoadingMessage(newMsg: ChatMessage) {
        val index = messageList.indexOfLast { !it.isUser && it.isLoading }
        if (index != -1) {
            messageList[index] = newMsg
        } else {
            messageList.add(newMsg)
        }
        chatAdapter.submitList(messageList.toList()) {
            b.recyclerChat.smoothScrollToPosition(messageList.size - 1)
        }
    }

    private fun clearSelectedImage() {
        selectedImage = null
        b.flImagePreview.isVisible = false
        b.imgPreview.setImageURI(null)
    }

    private fun updateWelcomeState() {
        if (_b == null) return
        val hasMessages = messageList.isNotEmpty()
        val hasInputText = b.edtQuestion.text.toString().trim().isNotEmpty()
        val hasFocus = b.edtQuestion.hasFocus()

        val shouldHideWelcome = hasMessages || hasInputText || hasFocus || isKeyboardOpen

        b.layoutWelcome.isVisible = !shouldHideWelcome
        b.recyclerChat.isVisible = hasMessages
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
