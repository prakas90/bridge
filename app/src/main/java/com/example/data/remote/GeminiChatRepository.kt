package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GeminiChatRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Silakan login dengan Google terlebih dahulu.")

    suspend fun syncSignedInUserProfile(): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("User belum login dengan Google."))
            val uid = user.uid
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val displayName = (user.displayName?.trim()?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
                ?: "Pengguna Gemini").take(120)
            val email = user.email?.trim()?.takeIf { it.isNotBlank() }?.take(254)
            val photoUrl = user.photoUrl?.toString()?.trim()?.takeIf { it.isNotBlank() }?.take(1000)

            val existingSnapshot = docRef.get().await()
            if (existingSnapshot.exists()) {
                val updatePayload = buildMap<String, Any> {
                    put("displayName", displayName)
                    if (email != null) put("email", email)
                    if (photoUrl != null) put("photoUrl", photoUrl)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", displayName)
                    if (email != null) put("email", email)
                    if (photoUrl != null) put("photoUrl", photoUrl)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeMessages(): Flow<List<GeminiChatMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/gemini_messages"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("gemini_messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GeminiChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun addMessage(
        role: GeminiChatRole,
        text: String,
        topic: String? = null,
        modelUsed: String? = null,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/gemini_messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(12_000)
            require(cleanText.isNotEmpty()) { "Pesan tidak boleh kosong." }

            val cleanTopic = topic?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
            val cleanModel = modelUsed?.trim()?.takeIf { it.isNotEmpty() }?.take(80)

            val docRef = db.collection("users")
                .document(uid)
                .collection("gemini_messages")
                .document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "role" to role.wireValue,
                "text" to cleanText,
                "topic" to cleanTopic,
                "modelUsed" to cleanModel,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearConversation(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/gemini_messages"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users")
                .document(uid)
                .collection("gemini_messages")
            path = colRef.path
            val snapshot = colRef.get().await()
            if (!snapshot.isEmpty) {
                snapshot.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
