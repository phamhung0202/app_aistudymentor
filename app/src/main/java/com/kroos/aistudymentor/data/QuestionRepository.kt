package com.kroos.aistudymentor.data

import android.content.Context
import com.kroos.aistudymentor.db.AppDatabase
import com.kroos.aistudymentor.db.QuestionEntity
import com.kroos.aistudymentor.model.Question
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class QuestionRepository(
    private val uid: String,
    context: Context? = null
) {
    private val dao = context?.let { AppDatabase.getInstance(it).questionDao() }
    private val col = FirebaseFirestore.getInstance()
        .collection("users").document(uid)
        .collection("questions")

    suspend fun save(q: Question): String = withContext(Dispatchers.IO) {
        val doc = col.document()              // Firestore tự sinh id
        val finalQ = q.copy(id = doc.id)

        dao?.upsert(QuestionEntity.fromQuestion(finalQ, uid, isSynced = false))
        try {
            doc.set(finalQ).await()
            dao?.upsert(QuestionEntity.fromQuestion(finalQ, uid, isSynced = true))
        } catch (e: Exception) {
            // Saved locally in Room
        }
        return@withContext doc.id
    }

    suspend fun recent(limit: Long = 100): List<Question> = withContext(Dispatchers.IO) {
        val local = dao?.getRecentByUid(uid, limit)?.map { it.toQuestion() }

        try {
            val snap = col.orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit).get().await()
            val remote = snap.documents.mapNotNull { doc ->
                val q = doc.toObject(Question::class.java)
                q?.copy(id = if (q.id.isNotBlank()) q.id else doc.id)
            }
            if (remote.isNotEmpty()) {
                dao?.upsertAll(remote.map { QuestionEntity.fromQuestion(it, uid, isSynced = true) })
                return@withContext remote.mapIndexed { idx, q ->
                    if (q.id.isBlank()) q.copy(id = "q_${q.createdAt}_$idx") else q
                }
            }
        } catch (e: Exception) {
            // Fallback to local Room cache
        }

        val result = local ?: emptyList()
        return@withContext result.mapIndexed { idx, q ->
            if (q.id.isBlank()) q.copy(id = "q_${q.createdAt}_$idx") else q
        }
    }

    suspend fun setBookmark(id: String, value: Boolean) = withContext(Dispatchers.IO) {
        dao?.updateBookmark(uid, id, value, isSynced = false)
        try {
            col.document(id).update("bookmarked", value).await()
            dao?.updateBookmark(uid, id, value, isSynced = true)
        } catch (e: Exception) {
            // Retry sync later
        }
    }

    suspend fun findByHash(hash: String): Question? = withContext(Dispatchers.IO) {
        val local = dao?.findByHash(uid, hash)?.toQuestion()
        if (local != null) return@withContext local

        try {
            val remote = col.whereEqualTo("hash", hash).limit(1).get().await()
                .toObjects(Question::class.java).firstOrNull()
            if (remote != null) {
                dao?.upsert(QuestionEntity.fromQuestion(remote, uid, isSynced = true))
                return@withContext remote
            }
        } catch (e: Exception) {
            // Fallback
        }
        return@withContext null
    }

    suspend fun syncUnsynced() = withContext(Dispatchers.IO) {
        val unsynced = dao?.getUnsynced() ?: return@withContext
        for (entity in unsynced) {
            if (entity.uid != uid) continue
            try {
                col.document(entity.id).set(entity.toQuestion()).await()
                dao.upsert(entity.copy(isSynced = true))
            } catch (e: Exception) {
                // Retry later
            }
        }
    }
}

