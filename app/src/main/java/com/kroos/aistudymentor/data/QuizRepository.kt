package com.kroos.aistudymentor.data

import android.content.Context
import com.kroos.aistudymentor.db.AppDatabase
import com.kroos.aistudymentor.db.QuizResultEntity
import com.kroos.aistudymentor.model.QuizResult
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class QuizRepository(
    private val uid: String,
    context: Context? = null
) {
    private val dao = context?.let { AppDatabase.getInstance(it).quizDao() }
    private val col = FirebaseFirestore.getInstance()
        .collection("users").document(uid)
        .collection("quizzes")

    suspend fun saveResult(r: QuizResult): String = withContext(Dispatchers.IO) {
        val doc = col.document()
        val finalR = if (r.id.isNotBlank()) r else r.copy(id = doc.id)

        dao?.upsert(QuizResultEntity.fromQuizResult(finalR, uid, isSynced = false))

        try {
            doc.set(finalR).await()
            dao?.upsert(QuizResultEntity.fromQuizResult(finalR, uid, isSynced = true))
        } catch (e: Exception) {
            // Saved locally in Room
        }
        return@withContext finalR.id
    }

    suspend fun all(): List<QuizResult> = withContext(Dispatchers.IO) {
        val local = dao?.getAllByUid(uid)?.map { it.toQuizResult() }

        try {
            val remote = col.get().await().toObjects(QuizResult::class.java)
            if (remote.isNotEmpty()) {
                dao?.upsertAll(remote.map { QuizResultEntity.fromQuizResult(it, uid, isSynced = true) })
                return@withContext remote
            }
        } catch (e: Exception) {
            // Fallback to local Room cache
        }

        return@withContext local ?: emptyList()
    }

    suspend fun syncUnsynced() = withContext(Dispatchers.IO) {
        val unsynced = dao?.getUnsynced() ?: return@withContext
        for (entity in unsynced) {
            if (entity.uid != uid) continue
            try {
                col.document(entity.id).set(entity.toQuizResult()).await()
                dao.upsert(entity.copy(isSynced = true))
            } catch (e: Exception) {
                // Retry later
            }
        }
    }
}
