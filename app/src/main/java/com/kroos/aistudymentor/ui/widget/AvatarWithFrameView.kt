package com.kroos.aistudymentor.ui.widget

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.AttributeSet
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.model.GamificationCalculator
import java.io.File

class AvatarWithFrameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val imgAvatar: ImageView
    private val imgFrame: ImageView

    init {
        // Inner Avatar ImageView
        imgAvatar = ImageView(context).apply {
            id = generateViewId()
            setImageResource(R.drawable.ic_person)
            setBackgroundResource(R.drawable.bg_circle_avatar)
            val paddingDp = (10 * context.resources.displayMetrics.density).toInt()
            setPadding(paddingDp, paddingDp, paddingDp, paddingDp)
            setColorFilter(ContextCompat.getColor(context, R.color.brand_blue))
        }

        val avatarMargin = (12 * context.resources.displayMetrics.density).toInt()
        val avatarParams = LayoutParams(
            LayoutParams.MATCH_PARENT,
            LayoutParams.MATCH_PARENT,
            Gravity.CENTER
        ).apply {
            setMargins(avatarMargin, avatarMargin, avatarMargin, avatarMargin)
        }
        addView(imgAvatar, avatarParams)

        // Outer Frame ImageView
        imgFrame = ImageView(context).apply {
            id = generateViewId()
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val frameParams = LayoutParams(
            LayoutParams.MATCH_PARENT,
            LayoutParams.MATCH_PARENT,
            Gravity.CENTER
        )
        addView(imgFrame, frameParams)

        setLevel(1)
    }

    fun setLevel(level: Int) {
        val frameRes = GamificationCalculator.getFrameDrawableRes(level)
        imgFrame.setImageResource(frameRes)
    }

    fun setAvatarImage(pathOrUri: String?) {
        if (!pathOrUri.isNullOrBlank()) {
            val file = File(pathOrUri)
            val bitmap = if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)
            } else {
                try {
                    val uri = Uri.parse(pathOrUri)
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val bMap = BitmapFactory.decodeStream(inputStream)
                    inputStream?.close()
                    bMap
                } catch (e: Exception) {
                    null
                }
            }

            if (bitmap != null) {
                imgAvatar.clearColorFilter()
                imgAvatar.setPadding(0, 0, 0, 0)
                imgAvatar.scaleType = ImageView.ScaleType.CENTER_CROP
                imgAvatar.setBackgroundResource(R.drawable.bg_circle_avatar)
                imgAvatar.clipToOutline = true
                imgAvatar.setImageBitmap(bitmap)
                return
            }
        }

        // Fallback to default avatar
        val density = context.resources.displayMetrics.density
        val paddingDp = (10 * density).toInt()
        imgAvatar.clipToOutline = false
        imgAvatar.setImageResource(R.drawable.ic_person)
        imgAvatar.setBackgroundResource(R.drawable.bg_circle_avatar)
        imgAvatar.setPadding(paddingDp, paddingDp, paddingDp, paddingDp)
        imgAvatar.scaleType = ImageView.ScaleType.FIT_CENTER
        imgAvatar.setColorFilter(ContextCompat.getColor(context, R.color.brand_blue))
    }
}
