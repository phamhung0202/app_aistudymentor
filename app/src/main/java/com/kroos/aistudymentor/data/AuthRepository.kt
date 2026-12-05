package com.kroos.aistudymentor.data

import android.content.Context
import com.kroos.aistudymentor.db.AppDatabase
import com.kroos.aistudymentor.db.UserProfileEntity
import com.kroos.aistudymentor.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AuthRepository(context: Context? = null) {

    private val auth = FirebaseAuth.getInstance()
    private val db   = FirebaseFirestore.getInstance()
    private val dao  = context?.let { AppDatabase.getInstance(it).userProfileDao() }

    val currentUid: String? get() = auth.currentUser?.uid

    suspend fun register(email: String, password: String): Result<String> = try {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val uid = result.user!!.uid
        val profile = UserProfile(uid = uid, email = email)

        db.collection("users").document(uid)
            .set(profile)
            .await()

        dao?.upsert(UserProfileEntity.fromUserProfile(profile, isSynced = true))

        Result.success(uid)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun login(email: String, password: String): Result<String> = try {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        Result.success(result.user!!.uid)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveOnboarding(level: String, subjects: List<String>, style: String): Result<Unit> = try {
        val uid = currentUid ?: throw IllegalStateException("Not logged in")
        db.collection("users").document(uid)
            .update(mapOf("level" to level, "subjects" to subjects, "style" to style))
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateAvatar(uid: String, avatarPath: String): Result<Unit> = try {
        val updates = mapOf("avatarPath" to avatarPath)
        try {
            db.collection("users").document(uid).update(updates).await()
        } catch (e: Exception) {
        }

        val current = profile()
        if (current != null) {
            val updated = current.copy(avatarPath = avatarPath)
            dao?.upsert(UserProfileEntity.fromUserProfile(updated, isSynced = true))
        }

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateExpandedProfile(
        level: String,
        style: String,
        subjects: List<String>,
        dob: String,
        phoneNumber: String,
        bio: String
    ): Result<Unit> = try {
        val uid = currentUid ?: throw IllegalStateException("Not logged in")
        val updates = mapOf(
            "level" to level,
            "style" to style,
            "subjects" to subjects,
            "dob" to dob,
            "phoneNumber" to phoneNumber,
            "bio" to bio
        )
        db.collection("users").document(uid).update(updates).await()

        val current = profile()
        if (current != null) {
            val updated = current.copy(
                level = level,
                style = style,
                subjects = subjects,
                dob = dob,
                phoneNumber = phoneNumber,
                bio = bio
            )
            dao?.upsert(UserProfileEntity.fromUserProfile(updated, isSynced = true))
        }

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updatePersonalProfile(
        name: String,
        dob: String,
        phoneNumber: String,
        bio: String
    ): Result<Unit> = try {
        val uid = currentUid ?: throw IllegalStateException("Not logged in")
        val updates = mapOf(
            "name" to name,
            "dob" to dob,
            "phoneNumber" to phoneNumber,
            "bio" to bio
        )
        db.collection("users").document(uid).update(updates).await()

        val currentUser = auth.currentUser
        if (currentUser != null && name.isNotBlank()) {
            try {
                val profileUpdates = com.google.firebase.auth.userProfileChangeRequest {
                    displayName = name
                }
                currentUser.updateProfile(profileUpdates).await()
            } catch (e: Exception) {

            }
        }

        val current = profile()
        if (current != null) {
            val updated = current.copy(
                name = name,
                dob = dob,
                phoneNumber = phoneNumber,
                bio = bio
            )
            dao?.upsert(UserProfileEntity.fromUserProfile(updated, isSynced = true))
        }

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateLearningProfile(
        level: String,
        style: String,
        subjects: List<String>
    ): Result<Unit> = try {
        val uid = currentUid ?: throw IllegalStateException("Not logged in")
        val updates = mapOf(
            "level" to level,
            "style" to style,
            "subjects" to subjects
        )
        db.collection("users").document(uid).update(updates).await()

        val current = profile()
        if (current != null) {
            val updated = current.copy(
                level = level,
                style = style,
                subjects = subjects
            )
            dao?.upsert(UserProfileEntity.fromUserProfile(updated, isSynced = true))
        }

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun profile(): UserProfile? = withContext(Dispatchers.IO) {
        val uid = currentUid ?: return@withContext null
        val local = dao?.getByUid(uid)?.toUserProfile()

        try {
            val remote = db.collection("users").document(uid).get().await()
                .toObject(UserProfile::class.java)
            if (remote != null) {
                dao?.upsert(UserProfileEntity.fromUserProfile(remote, isSynced = true))
                return@withContext remote
            }
        } catch (e: Exception) {
        }

        return@withContext local
    }

    fun logout() = auth.signOut()
}
