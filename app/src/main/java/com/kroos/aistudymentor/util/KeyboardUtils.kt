package com.kroos.aistudymentor.util

import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.NestedScrollView

object KeyboardUtils {

    /**
     * Configures a keyboard-aware responsive layout for form screens.
     *
     * @param rootView Main container view receiving window insets.
     * @param scrollContainer ScrollView or NestedScrollView containing the form.
     * @param topInsetView View at top requiring status bar margin adjustment (e.g. back button), or null.
     * @param isTopInsetHandledByParent If true, do not apply duplicate status bar inset to top padding.
     * @param extraBottomPaddingDp Additional bottom padding in dp above keyboard when open.
     */
    fun setupKeyboardAwareLayout(
        rootView: View,
        scrollContainer: View,
        topInsetView: View? = null,
        isTopInsetHandledByParent: Boolean = false,
        extraBottomPaddingDp: Int = 10
    ) {
        var lastIsKeyboardOpen = false

        ViewCompat.setOnApplyWindowInsetsListener(rootView) { _, insets ->
            val statusBarInset = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val navBarInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val imeInset = insets.getInsets(WindowInsetsCompat.Type.ime())
            val isKeyboardOpen = insets.isVisible(WindowInsetsCompat.Type.ime())
            val density = rootView.resources.displayMetrics.density

            // 1. Adjust top margin for top inset view if present
            topInsetView?.let { v ->
                if (v.layoutParams is ViewGroup.MarginLayoutParams) {
                    val lp = v.layoutParams as ViewGroup.MarginLayoutParams
                    val targetMarginTop = statusBarInset.top + (12 * density).toInt()
                    if (lp.topMargin != targetMarginTop) {
                        lp.topMargin = targetMarginTop
                        v.layoutParams = lp
                    }
                } else {
                    v.setPadding(v.paddingLeft, statusBarInset.top, v.paddingRight, v.paddingBottom)
                }
            }

            // 2. Adjust ScrollView / NestedScrollView padding
            val topPadding = if (topInsetView == null && !isTopInsetHandledByParent) statusBarInset.top else 0
            val bottomPadding = if (isKeyboardOpen) {
                imeInset.bottom + (extraBottomPaddingDp * density).toInt()
            } else {
                if (isTopInsetHandledByParent) {
                    (16 * density).toInt()
                } else {
                    navBarInset.bottom + (16 * density).toInt()
                }
            }

            scrollContainer.setPadding(
                scrollContainer.paddingLeft,
                topPadding,
                scrollContainer.paddingRight,
                bottomPadding
            )

            // 3. Handle Keyboard state transitions
            if (isKeyboardOpen && !lastIsKeyboardOpen) {
                scrollContainer.post {
                    val focusedView = scrollContainer.findFocus()
                    if (focusedView is android.widget.EditText) {
                        scrollToViewWithMargin(scrollContainer, focusedView)
                    }
                }
            }

            lastIsKeyboardOpen = isKeyboardOpen
            insets
        }

        setupFocusScrollListeners(scrollContainer)
    }

    private fun setupFocusScrollListeners(scrollContainer: View) {
        val child = (scrollContainer as? ViewGroup)?.getChildAt(0) as? ViewGroup ?: return
        attachFocusChangeListenerRecursive(child, scrollContainer)
    }

    private fun attachFocusChangeListenerRecursive(group: ViewGroup, scrollContainer: View) {
        for (i in 0 until group.childCount) {
            val v = group.getChildAt(i)
            if (v is android.widget.EditText) {
                val existingListener = v.onFocusChangeListener
                v.setOnFocusChangeListener { view, hasFocus ->
                    existingListener?.onFocusChange(view, hasFocus)
                    if (hasFocus && (view.isPressed || view.hasFocus())) {
                        scrollContainer.post {
                            scrollToViewWithMargin(scrollContainer, view)
                        }
                    }
                }
            }
            if (v is ViewGroup) {
                attachFocusChangeListenerRecursive(v, scrollContainer)
            }
        }
    }

    fun scrollToViewWithMargin(scrollContainer: View, targetView: View, extraMarginDp: Int = 16) {
        var topOffset = targetView.top
        var parent: android.view.ViewParent? = targetView.parent

        while (parent != null && parent != scrollContainer && parent is View) {
            topOffset += (parent as View).top
            parent = (parent as View).parent
        }

        val density = scrollContainer.resources.displayMetrics.density
        val extraPx = (extraMarginDp * density).toInt()
        val targetTop = (topOffset - extraPx).coerceAtLeast(0)

        when (scrollContainer) {
            is NestedScrollView -> scrollContainer.smoothScrollTo(0, targetTop)
            is ScrollView -> scrollContainer.smoothScrollTo(0, targetTop)
        }
    }

    fun scrollToBottomView(scrollContainer: View, targetView: View, bottomMarginDp: Int = 10) {
        var topOffset = targetView.top
        var parent: android.view.ViewParent? = targetView.parent

        while (parent != null && parent != scrollContainer && parent is View) {
            topOffset += (parent as View).top
            parent = (parent as View).parent
        }

        val density = scrollContainer.resources.displayMetrics.density
        val bottomPx = (bottomMarginDp * density).toInt()
        val targetY = (topOffset + targetView.height + bottomPx - scrollContainer.height).coerceAtLeast(0)

        when (scrollContainer) {
            is NestedScrollView -> scrollContainer.smoothScrollTo(0, targetY)
            is ScrollView -> scrollContainer.smoothScrollTo(0, targetY)
        }
    }
}
