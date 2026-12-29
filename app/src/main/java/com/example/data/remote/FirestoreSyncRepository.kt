package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Offline-first Cloud Firestore sync repository using the single provisioned
 * named database from R.string.firestore_database_id.
 */
class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createPersistentFirestore(context.applicationContext)
    )

    companion object {
        private const val TAG = "FirestoreSync"
        private const val MAX_ID_LEN = 128
        private val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")

        fun createPersistentFirestore(context: Context): FirebaseFirestore {
            val dbId = context.applicationContext.getString(R.string.firestore_database_id)
            val instance = FirebaseFirestore.getInstance(dbId)
            runCatching {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                            .build()
                    )
                    .build()
                instance.firestoreSettings = settings
            }.onFailure {
                Log.w(TAG, "Firestore settings already initialized: ${it.message}")
            }
            return instance
        }

        fun sanitizeDocId(raw: String): String {
            val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(MAX_ID_LEN)
            return if (cleaned.isNotEmpty() && ID_REGEX.matches(cleaned)) cleaned else "doc_${System.currentTimeMillis()}"
        }
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna belum masuk dengan akun Google.")

    fun observeTransactions(userId: String): Flow<List<FsTransaction>> = flow {
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAccounts(userId: String): Flow<List<FsAccount>> = flow {
        val path = "users/$userId/accounts"
        emitAll(
            db.collection("users").document(userId).collection("accounts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertAccount(id: String, name: String, kind: String, openingBalance: Long): Result<Unit> {
        val safeId = sanitizeDocId(id)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/accounts/$safeId"
        return try {
            val uid = requireUserId()
            val validKind = if (kind == "INVESTASI") "INVESTASI" else "KAS"
            val validName = name.trim().ifBlank { "Akun" }.take(100)
            val ref = db.collection("users").document(uid).collection("accounts").document(safeId)
            docPath = ref.path
            val existingSnap = ref.get().await()
            if (existingSnap.exists()) {
                ref.update(
                    mapOf(
                        "name" to validName,
                        "kind" to validKind,
                        "openingBalance" to openingBalance.coerceIn(-9_999_999_999_999L, 9_999_999_999_999L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to validName,
                        "kind" to validKind,
                        "openingBalance" to openingBalance.coerceIn(-9_999_999_999_999L, 9_999_999_999_999L),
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

    suspend fun upsertTransaction(
        id: String,
        dateIso: String,
        txType: String,
        amount: Long,
        category: String,
        note: String,
        accountId: String,
        toAccountId: String? = null
    ): Result<Unit> {
        val safeId = sanitizeDocId(id)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$safeId"
        return try {
            val uid = requireUserId()
            val safeDate = if (Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateIso)) dateIso else "2026-12-28"
            val safeType = when (txType) {
                "INCOME", "EXPENSE", "TRANSFER" -> txType
                else -> "EXPENSE"
            }
            val safeCat = category.trim().ifBlank { "Lainnya" }.take(80)
            val safeNote = note.trim().take(300)
            val safeAcc = sanitizeDocId(accountId)
            val safeToAcc = toAccountId?.takeIf { it.isNotBlank() }?.let(::sanitizeDocId)
            val ref = db.collection("users").document(uid).collection("transactions").document(safeId)
            docPath = ref.path
            val existingSnap = ref.get().await()
            if (existingSnap.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "date" to safeDate,
                    "txType" to safeType,
                    "amount" to amount.coerceIn(0L, 9_999_999_999_999L),
                    "category" to safeCat,
                    "note" to safeNote,
                    "accountId" to safeAcc,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeToAcc != null) updates["toAccountId"] = safeToAcc
                ref.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "date" to safeDate,
                    "txType" to safeType,
                    "amount" to amount.coerceIn(0L, 9_999_999_999_999L),
                    "category" to safeCat,
                    "note" to safeNote,
                    "accountId" to safeAcc,
                    "toAccountId" to safeToAcc,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(id: String): Result<Unit> {
        val safeId = sanitizeDocId(id)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$safeId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("transactions").document(safeId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertGoal(id: String, name: String, target: Long, saved: Long): Result<Unit> {
        val safeId = sanitizeDocId(id)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/goals/$safeId"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().ifBlank { "Target" }.take(100)
            val ref = db.collection("users").document(uid).collection("goals").document(safeId)
            docPath = ref.path
            val existingSnap = ref.get().await()
            if (existingSnap.exists()) {
                ref.update(
                    mapOf(
                        "name" to safeName,
                        "target" to target.coerceIn(0L, 9_999_999_999_999L),
                        "saved" to saved.coerceIn(0L, 9_999_999_999_999L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to safeName,
                        "target" to target.coerceIn(0L, 9_999_999_999_999L),
                        "saved" to saved.coerceIn(0L, 9_999_999_999_999L),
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

    suspend fun upsertDebt(id: String, name: String, balance: Long, monthlyDue: Long): Result<Unit> {
        val safeId = sanitizeDocId(id)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/debts/$safeId"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().ifBlank { "Utang" }.take(100)
            val ref = db.collection("users").document(uid).collection("debts").document(safeId)
            docPath = ref.path
            val existingSnap = ref.get().await()
            if (existingSnap.exists()) {
                ref.update(
                    mapOf(
                        "name" to safeName,
                        "balance" to balance.coerceIn(0L, 9_999_999_999_999L),
                        "monthlyDue" to monthlyDue.coerceIn(0L, 9_999_999_999_999L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to safeName,
                        "balance" to balance.coerceIn(0L, 9_999_999_999_999L),
                        "monthlyDue" to monthlyDue.coerceIn(0L, 9_999_999_999_999L),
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

    suspend fun fetchAllCloudTransactions(): Result<List<FsTransaction>> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions"
        return try {
            val uid = requireUserId()
            val snap = db.collection("users").document(uid).collection("transactions").get().await()
            val items = snap.toObjects(FsTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllCloudAccounts(): Result<List<FsAccount>> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/accounts"
        return try {
            val uid = requireUserId()
            val snap = db.collection("users").document(uid).collection("accounts").get().await()
            val items = snap.toObjects(FsAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun flushPendingOfflineWrites(): Result<Unit> = try {
        db.waitForPendingWrites().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Pending writes will retry when online: ${e.message}")
        Result.failure(e)
    }
}
