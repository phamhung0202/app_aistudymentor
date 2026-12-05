package com.kroos.aistudymentor.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.kroos.aistudymentor.model.UserProfile

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val uid: String,
    val email: String,
    val name: String = "",
    val level: String,
    val subjectsJson: String,
    val style: String,
    val xp: Long,
    val createdAt: Long,
    val dob: String = "",
    val phoneNumber: String = "",
    val bio: String = "",
    val avatarPath: String = "",
    val isSynced: Boolean = true
) {
    fun toUserProfile(): UserProfile {
        val subjects = if (subjectsJson.isBlank()) emptyList() else subjectsJson.split(",")
        return UserProfile(
            uid = uid,
            email = email,
            name = name,
            level = level,
            subjects = subjects,
            style = style,
            xp = xp,
            createdAt = createdAt,
            dob = dob,
            phoneNumber = phoneNumber,
            bio = bio,
            avatarPath = avatarPath
        )
    }

    companion object {
        fun fromUserProfile(p: UserProfile, isSynced: Boolean = true) = UserProfileEntity(
            uid = p.uid,
            email = p.email,
            name = p.name,
            level = p.level,
            subjectsJson = p.subjects.joinToString(","),
            style = p.style,
            xp = p.xp,
            createdAt = p.createdAt,
            dob = p.dob,
            phoneNumber = p.phoneNumber,
            bio = p.bio,
            avatarPath = p.avatarPath,
            isSynced = isSynced
        )
    }
}
