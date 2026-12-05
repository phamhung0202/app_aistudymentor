package com.kroos.aistudymentor.ui.widget

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.Window
import android.widget.Button
import android.widget.TextView
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.model.LevelInfo

object LevelUpDialog {

    fun show(context: Context, newLevel: LevelInfo, onDismiss: (() -> Unit)? = null) {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_level_up, null)
        dialog.setContentView(dialogView)

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(true)

        val avatarView = dialogView.findViewById<AvatarWithFrameView>(R.id.dialogAvatarView)
        val txtLevelTitle = dialogView.findViewById<TextView>(R.id.txtDialogLevelTitle)
        val txtMessage = dialogView.findViewById<TextView>(R.id.txtDialogMessage)
        val btnClose = dialogView.findViewById<Button>(R.id.btnDialogClose)

        avatarView.setLevel(newLevel.level)
        txtLevelTitle.text = "Level ${newLevel.level} - ${newLevel.title}"
        txtMessage.text = "Congratulations! You reached ${newLevel.currentXp} XP and unlocked the ${newLevel.title} avatar frame!"

        btnClose.setOnClickListener {
            dialog.dismiss()
        }

        dialog.setOnDismissListener {
            onDismiss?.invoke()
        }

        dialog.show()
    }
}
