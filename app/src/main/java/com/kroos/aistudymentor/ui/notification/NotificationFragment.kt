package com.kroos.aistudymentor.ui.notification

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.data.NotificationModel
import com.kroos.aistudymentor.data.NotificationPrefs
import com.kroos.aistudymentor.data.NotificationRepository
import com.kroos.aistudymentor.data.QuestionRepository
import com.kroos.aistudymentor.databinding.FragmentNotificationsBinding
import kotlinx.coroutines.launch

class NotificationFragment : Fragment(R.layout.fragment_notifications) {

    private var _b: FragmentNotificationsBinding? = null
    private val b get() = _b!!

    private lateinit var authRepo: AuthRepository
    private lateinit var notificationRepo: NotificationRepository

    private lateinit var adapter: NotificationAdapter
    private var allNotifications: List<NotificationModel> = emptyList()
    private var currentFilter = FILTER_ALL

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _b = FragmentNotificationsBinding.bind(view)

        authRepo = AuthRepository(requireContext())
        notificationRepo = NotificationRepository(requireContext())

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(b.rootNotifications) { _, insets ->
            val statusBarInset = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars())
            val density = resources.displayMetrics.density
            b.layoutHeader.setPadding(
                b.layoutHeader.paddingLeft,
                statusBarInset.top + (8 * density).toInt(),
                b.layoutHeader.paddingRight,
                b.layoutHeader.paddingBottom
            )
            insets
        }

        b.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        adapter = NotificationAdapter(
            onItemClick = { item -> handleNotificationClick(item) },
            onDeleteClick = { item -> handleNotificationDelete(item) }
        )

        b.recyclerNotifications.layoutManager = LinearLayoutManager(requireContext())
        b.recyclerNotifications.adapter = adapter

        b.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            currentFilter = when {
                checkedIds.contains(R.id.chipUnread) -> FILTER_UNREAD
                checkedIds.contains(R.id.chipRead) -> FILTER_READ
                else -> FILTER_ALL
            }
            applyFilter()
        }

        b.btnMarkAllRead.setOnClickListener {
            val uid = authRepo.currentUid ?: return@setOnClickListener
            viewLifecycleOwner.lifecycleScope.launch {
                notificationRepo.markAllAsRead(uid)
                loadNotifications()
            }
        }

        loadNotifications()
    }

    private fun loadNotifications() {
        val uid = authRepo.currentUid ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            allNotifications = notificationRepo.getNotifications(uid)
            val unreadCount = allNotifications.count { !it.isRead }
            b.txtUnreadCount.text = "$unreadCount unread"
            applyFilter()
        }
    }

    private fun applyFilter() {
        val filtered = when (currentFilter) {
            FILTER_UNREAD -> allNotifications.filter { !it.isRead }
            FILTER_READ -> allNotifications.filter { it.isRead }
            else -> allNotifications
        }

        adapter.submitList(filtered)
        b.txtEmptyNotifications.isVisible = filtered.isEmpty()
    }

    private fun handleNotificationClick(item: NotificationModel) {
        val uid = authRepo.currentUid ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            notificationRepo.markAsRead(uid, item.id)
            loadNotifications()

            when (item.category) {
                NotificationPrefs.CATEGORY_STUDY_REMINDER -> {
                    if (item.targetId.isNotBlank()) {
                        val question = QuestionRepository(uid, requireContext()).recent(100)
                            .find { it.id == item.targetId }
                        if (question != null) {
                            AlertDialog.Builder(requireContext())
                                .setTitle(question.subject)
                                .setMessage(question.answer)
                                .setPositiveButton("Close", null)
                                .show()
                        } else {
                            findNavController().navigate(R.id.historyFragment)
                        }
                    } else {
                        findNavController().navigate(R.id.historyFragment)
                    }
                }
                NotificationPrefs.CATEGORY_MOTIVATION -> {
                    findNavController().navigate(R.id.quizFragment)
                }
                NotificationPrefs.CATEGORY_WEEKLY_SUMMARY -> {
                    val intent = Intent(requireContext(), WeeklySummaryDetailActivity::class.java).apply {
                        putExtra("extra_period_key", item.targetId)
                    }
                    startActivity(intent)
                }
                NotificationPrefs.CATEGORY_LEVEL_UP -> {
                    val intent = Intent(requireContext(), LevelUpDetailActivity::class.java).apply {
                        putExtra("extra_data_json", item.extraDataJson)
                    }
                    startActivity(intent)
                }
            }
        }
    }

    private fun handleNotificationDelete(item: NotificationModel) {
        val uid = authRepo.currentUid ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            notificationRepo.deleteNotification(uid, item.id)
            loadNotifications()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }

    companion object {
        private const val FILTER_ALL = 0
        private const val FILTER_UNREAD = 1
        private const val FILTER_READ = 2
    }
}
