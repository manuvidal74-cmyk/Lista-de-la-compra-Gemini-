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

class ShoppingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para acceder a tus listas.")
    }

    fun observeStores(userId: String): Flow<List<Store>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/stores"
        emitAll(
            db.collection("users").document(userId).collection("stores")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Store::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeItems(userId: String): Flow<List<ShoppingItem>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/items"
        emitAll(
            db.collection("users").document(userId).collection("items")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ShoppingItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createStore(
        name: String,
        category: StoreCategory,
        colorKey: StoreColor,
        note: String,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/stores"
        return try {
            val uid = requireUserId()
            val trimmedName = name.trim()
            val trimmedNote = note.trim()
            require(trimmedName.length in 1..60) { "El nombre debe tener entre 1 y 60 caracteres." }
            require(trimmedNote.length <= 120) { "La nota no puede superar los 120 caracteres." }

            val docRef = db.collection("users").document(uid).collection("stores").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to trimmedName,
                "category" to category.name,
                "colorKey" to colorKey.name,
                "note" to trimmedNote,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStore(
        storeId: String,
        name: String,
        category: StoreCategory,
        colorKey: StoreColor,
        note: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/stores/$storeId"
        return try {
            val uid = requireUserId()
            require(storeId.isNotBlank()) { "El ID del establecimiento no puede estar vacío." }
            val trimmedName = name.trim()
            val trimmedNote = note.trim()
            require(trimmedName.length in 1..60) { "El nombre debe tener entre 1 y 60 caracteres." }
            require(trimmedNote.length <= 120) { "La nota no puede superar los 120 caracteres." }

            val docRef = db.collection("users").document(uid).collection("stores").document(storeId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to trimmedName,
                    "category" to category.name,
                    "colorKey" to colorKey.name,
                    "note" to trimmedNote,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteStoreAndItems(storeId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/stores/$storeId"
        return try {
            val uid = requireUserId()
            require(storeId.isNotBlank()) { "El ID del establecimiento no puede estar vacío." }
            val userDoc = db.collection("users").document(uid)
            val storeRef = userDoc.collection("stores").document(storeId)
            docPath = storeRef.path

            val itemsSnapshot = userDoc.collection("items")
                .whereEqualTo("storeId", storeId)
                .get()
                .await()

            val itemRefs = itemsSnapshot.documents.map { it.reference }
            itemRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            storeRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addItem(
        storeId: String,
        name: String,
        quantity: String,
        aisle: String,
        note: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/items"
        return try {
            val uid = requireUserId()
            require(storeId.isNotBlank()) { "El establecimiento no es válido." }
            val trimmedName = name.trim()
            val trimmedQuantity = quantity.trim()
            val trimmedAisle = aisle.trim()
            val trimmedNote = note.trim()
            require(trimmedName.length in 1..80) { "El producto debe tener entre 1 y 80 caracteres." }
            require(trimmedQuantity.length <= 30) { "La cantidad no puede superar los 30 caracteres." }
            require(trimmedAisle.length <= 40) { "La sección no puede superar los 40 caracteres." }
            require(trimmedNote.length <= 120) { "La nota no puede superar los 120 caracteres." }

            val docRef = db.collection("users").document(uid).collection("items").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "storeId" to storeId,
                "name" to trimmedName,
                "quantity" to trimmedQuantity,
                "aisle" to trimmedAisle,
                "note" to trimmedNote,
                "checked" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun toggleItemChecked(itemId: String, checked: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "El ID del producto no puede estar vacío." }
            val docRef = db.collection("users").document(uid).collection("items").document(itemId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "checked" to checked,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateItem(
        itemId: String,
        name: String,
        quantity: String,
        aisle: String,
        note: String,
        checked: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "El ID del producto no puede estar vacío." }
            val trimmedName = name.trim()
            val trimmedQuantity = quantity.trim()
            val trimmedAisle = aisle.trim()
            val trimmedNote = note.trim()
            require(trimmedName.length in 1..80) { "El producto debe tener entre 1 y 80 caracteres." }
            require(trimmedQuantity.length <= 30) { "La cantidad no puede superar los 30 caracteres." }
            require(trimmedAisle.length <= 40) { "La sección no puede superar los 40 caracteres." }
            require(trimmedNote.length <= 120) { "La nota no puede superar los 120 caracteres." }

            val docRef = db.collection("users").document(uid).collection("items").document(itemId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to trimmedName,
                    "quantity" to trimmedQuantity,
                    "aisle" to trimmedAisle,
                    "note" to trimmedNote,
                    "checked" to checked,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteItem(itemId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "El ID del producto no puede estar vacío." }
            val docRef = db.collection("users").document(uid).collection("items").document(itemId)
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

    suspend fun clearCheckedItems(itemIds: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/items"
        return try {
            val uid = requireUserId()
            val itemsCol = db.collection("users").document(uid).collection("items")
            docPath = itemsCol.path
            itemIds.filter { it.isNotBlank() }.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id -> batch.delete(itemsCol.document(id)) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun uncheckAllItems(itemIds: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/items"
        return try {
            val uid = requireUserId()
            val itemsCol = db.collection("users").document(uid).collection("items")
            docPath = itemsCol.path
            itemIds.filter { it.isNotBlank() }.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    batch.update(
                        itemsCol.document(id),
                        mapOf(
                            "checked" to false,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
