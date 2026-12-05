package com.kroos.aistudymentor.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object AvatarStorageHelper {

    fun getAvatarPath(context: Context, uid: String): String? {
        val prefs = context.getSharedPreferences("app_avatars", Context.MODE_PRIVATE)
        val path = prefs.getString("avatar_$uid", null)
        if (!path.isNullOrBlank() && File(path).exists()) {
            return path
        }
        return null
    }

    fun saveAvatar(context: Context, uid: String, sourceUri: Uri): String? {
        return try {
            val avatarDir = File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }
            val destFile = File(avatarDir, "${uid}_avatar.jpg")

            val inputStream = context.contentResolver.openInputStream(sourceUri) ?: return null
            val bitmap = BitmapFactory.decodeStream(inputStream) ?: return null
            inputStream.close()

            val outputStream = FileOutputStream(destFile)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream)
            outputStream.flush()
            outputStream.close()

            val path = destFile.absolutePath
            val prefs = context.getSharedPreferences("app_avatars", Context.MODE_PRIVATE)
            prefs.edit().putString("avatar_$uid", path).apply()

            path
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
