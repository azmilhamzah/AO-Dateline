package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TaskRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna mesti log masuk dengan Google terlebih dahulu.")
    }

    fun observeTasks(userId: String): Flow<List<WorkTask>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Pengguna berubah; hentikan capaian silang akaun." }
        val path = "users/$uid/tasks"
        emitAll(
            db.collection("users").document(uid).collection("tasks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WorkTask::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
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
                }
        )
    }

    fun observeUserMeta(userId: String): Flow<UserMeta?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Pengguna berubah; hentikan capaian silang akaun." }
        val path = "users/$uid/meta/settings"
        emitAll(
            db.collection("users").document(uid).collection("meta").document("settings")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserMeta::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureSeededForUser(userId: String): Result<Unit> {
        val settingsPath = "users/$userId/meta/settings"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val settingsRef = db.collection("users").document(uid).collection("meta").document("settings")
            val settingsSnap = settingsRef.get().await()
            val alreadySeeded = settingsSnap.exists() && (settingsSnap.getBoolean("seeded") == true)
            if (alreadySeeded) {
                return Result.success(Unit)
            }

            val existingTasks = db.collection("users").document(uid).collection("tasks").limit(1).get().await()
            if (existingTasks.isEmpty) {
                val batch = db.batch()
                val starterTasks = listOf(
                    StarterSeed("seed_finas", "Skrip Finas", "A", DeadlineDateUtils.utcMidnightMillis(2026, 12, 25), "25 Dec", "Semakan & penghantaran skrip akhir Finas", 0L),
                    StarterSeed("seed_qurban", "Doku Qurban", "B", DeadlineDateUtils.utcMidnightMillis(2026, 12, 31), "31 Dec", "Suntingan dokumentari & naratif Qurban", 1L),
                    StarterSeed("seed_dosm", "DOSM", "C", DeadlineDateUtils.utcMidnightMillis(2026, 12, 29), "29 Dec", "Penyelarasan tugasan & laporan DOSM", 2L),
                    StarterSeed("seed_angkasa", "Angkasa", "D", DeadlineDateUtils.utcMidnightMillis(2027, 1, 15), "15 Jan", "Persediaan pembentangan projek Angkasa", 3L),
                    StarterSeed("seed_derhaka", "DERHAKA Film", "E", DeadlineDateUtils.utcMidnightMillis(2028, 6, 30), "Jun 2028", "Pembangunan projek filem cereka DERHAKA", 4L),
                    StarterSeed("seed_jong", "Event JONG", "E", DeadlineDateUtils.utcMidnightMillis(2028, 5, 31), "Mei 2028", "Perancangan konsep & produksi Event JONG", 5L)
                )
                for (item in starterTasks) {
                    val docRef = db.collection("users").document(uid).collection("tasks").document(item.docId)
                    val payload = mapOf(
                        "userId" to uid,
                        "title" to item.title,
                        "priority" to item.priority,
                        "deadlineEpochMillis" to item.deadlineMillis,
                        "deadlineLabel" to item.label,
                        "notes" to item.notes,
                        "completed" to false,
                        "sortOrder" to item.order,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(docRef, payload)
                }
                if (!settingsSnap.exists()) {
                    batch.set(
                        settingsRef,
                        mapOf(
                            "userId" to uid,
                            "seeded" to true,
                            "sfxEnabled" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.update(
                        settingsRef,
                        mapOf(
                            "seeded" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            } else {
                if (!settingsSnap.exists()) {
                    settingsRef.set(
                        mapOf(
                            "userId" to uid,
                            "seeded" to true,
                            "sfxEnabled" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, settingsPath)
            Result.failure(e)
        }
    }

    suspend fun updatePriority(taskId: String, newPriority: TaskPriority): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID tidak boleh kosong" }
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "priority" to newPriority.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDeadline(
        taskId: String,
        newDeadlineMillis: Long,
        newDeadlineLabel: String,
        previousDeadlineLabel: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID tidak boleh kosong" }
            require(newDeadlineMillis > 0L) { "Tarikh akhir tidak sah" }
            val safeNewLabel = newDeadlineLabel.trim().take(40)
            val safePrevLabel = previousDeadlineLabel?.trim()?.take(40)?.takeIf { it.isNotEmpty() && it != safeNewLabel }
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "deadlineEpochMillis" to newDeadlineMillis,
                "deadlineLabel" to safeNewLabel,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (safePrevLabel != null) {
                payload["previousDeadlineLabel"] = safePrevLabel
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCompleted(taskId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "Task ID tidak boleh kosong" }
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTask(
        title: String,
        priority: TaskPriority,
        deadlineMillis: Long,
        deadlineLabel: String,
        notes: String,
        sortOrder: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Tajuk kerja diperlukan" }
            require(deadlineMillis > 0L) { "Tarikh akhir tidak sah" }
            val cleanNotes = notes.trim().take(500)
            val cleanLabel = deadlineLabel.trim().take(40)
            val docRef = db.collection("users").document(uid).collection("tasks").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "priority" to priority.code,
                "deadlineEpochMillis" to deadlineMillis,
                "deadlineLabel" to cleanLabel,
                "notes" to cleanNotes,
                "completed" to false,
                "sortOrder" to sortOrder.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateFullTask(
        taskId: String,
        title: String,
        priority: TaskPriority,
        deadlineMillis: Long,
        deadlineLabel: String,
        previousDeadlineLabel: String?,
        notes: String,
        completed: Boolean,
        sortOrder: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank())
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty())
            require(deadlineMillis > 0L)
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "priority" to priority.code,
                "deadlineEpochMillis" to deadlineMillis,
                "deadlineLabel" to deadlineLabel.trim().take(40),
                "notes" to notes.trim().take(500),
                "completed" to completed,
                "sortOrder" to sortOrder.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val safePrev = previousDeadlineLabel?.trim()?.take(40)
            if (!safePrev.isNullOrEmpty() && safePrev != deadlineLabel.trim()) {
                payload["previousDeadlineLabel"] = safePrev
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setSfxEnabled(enabled: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/meta/settings"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("meta").document("settings")
            docPath = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "sfxEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "seeded" to true,
                        "sfxEnabled" to enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private data class StarterSeed(
        val docId: String,
        val title: String,
        val priority: String,
        val deadlineMillis: Long,
        val label: String,
        val notes: String,
        val order: Long
    )
}
