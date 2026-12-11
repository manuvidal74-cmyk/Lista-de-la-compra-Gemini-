package com.example.data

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

class CustomizationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para personalizar tus listas.")
    }

    fun observeAisles(userId: String): Flow<List<CustomAisle>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/aisles"
        emitAll(
            db.collection("users").document(userId).collection("aisles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomAisle::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<CustomAisle>({ it.sortOrder }, { it.name.lowercase() }))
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

    fun observeHabitualItems(userId: String): Flow<List<HabitualItem>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/habitualItems"
        emitAll(
            db.collection("users").document(userId).collection("habitualItems")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HabitualItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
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

    suspend fun ensureDefaultsInitialized(userId: String): Result<Unit> {
        val userDoc = db.collection("users").document(userId)
        val configRef = userDoc.collection("meta").document("config")
        return try {
            val uid = requireUserId()
            if (uid != userId) return Result.success(Unit)

            val configSnap = configRef.get().await()
            val config = configSnap.toObject(UserConfig::class.java)
            val needAisles = config?.aislesInitialized != true
            val needHabituals = config?.habitualsInitialized != true
            if (!needAisles && !needHabituals) return Result.success(Unit)

            val batch = db.batch()

            if (needAisles) {
                val existingAisles = userDoc.collection("aisles").limit(1).get().await()
                if (existingAisles.isEmpty) {
                    DEFAULT_AISLE_SPECS.forEachIndexed { index, spec ->
                        val ref = userDoc.collection("aisles").document("default_$index")
                        batch.set(
                            ref,
                            mapOf(
                                "userId" to uid,
                                "name" to spec.name,
                                "colorKey" to spec.colorKey.name,
                                "sortOrder" to spec.sortOrder,
                                "baseKey" to spec.name,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                }
            }

            if (needHabituals) {
                val existingHabituals = userDoc.collection("habitualItems").limit(1).get().await()
                if (existingHabituals.isEmpty) {
                    STARTER_HABITUAL_SPECS.forEachIndexed { index, spec ->
                        val ref = userDoc.collection("habitualItems").document("starter_$index")
                        batch.set(
                            ref,
                            mapOf(
                                "userId" to uid,
                                "name" to spec.name,
                                "quantity" to spec.quantity,
                                "aisle" to spec.aisle,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                }
            }

            if (configSnap.exists()) {
                batch.update(
                    configRef,
                    mapOf(
                        "aislesInitialized" to true,
                        "habitualsInitialized" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                batch.set(
                    configRef,
                    mapOf(
                        "userId" to uid,
                        "aislesInitialized" to true,
                        "habitualsInitialized" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, configRef.path)
            Result.failure(e)
        }
    }

    suspend fun addAisle(
        name: String,
        colorKey: AisleColor,
        sortOrder: Int,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/aisles"
        return try {
            val uid = requireUserId()
            val trimmed = name.trim()
            require(trimmed.length in 1..40) { "El pasillo debe tener entre 1 y 40 caracteres." }
            val safeOrder = sortOrder.coerceIn(0, 1000)

            val docRef = db.collection("users").document(uid).collection("aisles").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to trimmed,
                    "colorKey" to colorKey.name,
                    "sortOrder" to safeOrder,
                    "baseKey" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAisle(
        aisleId: String,
        oldName: String,
        newName: String,
        colorKey: AisleColor,
        sortOrder: Int,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/aisles/$aisleId"
        return try {
            val uid = requireUserId()
            require(aisleId.isNotBlank()) { "El pasillo no es válido." }
            val trimmedNew = newName.trim()
            require(trimmedNew.length in 1..40) { "El pasillo debe tener entre 1 y 40 caracteres." }
            val safeOrder = sortOrder.coerceIn(0, 1000)

            val userDoc = db.collection("users").document(uid)
            val aisleRef = userDoc.collection("aisles").document(aisleId)
            docPath = aisleRef.path

            val batch = db.batch()
            batch.update(
                aisleRef,
                mapOf(
                    "name" to trimmedNew,
                    "colorKey" to colorKey.name,
                    "sortOrder" to safeOrder,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            // Cascade rename onto matching items & habitual items so nothing gets orphaned
            if (oldName.isNotBlank() && oldName != trimmedNew) {
                val matchingItems = userDoc.collection("items")
                    .whereEqualTo("aisle", oldName)
                    .get()
                    .await()
                val matchingHabituals = userDoc.collection("habitualItems")
                    .whereEqualTo("aisle", oldName)
                    .get()
                    .await()

                val refsToUpdate = matchingItems.documents.map { it.reference } +
                    matchingHabituals.documents.map { it.reference }

                // First chunk shares batch with the aisle update (max 400 extra ops)
                refsToUpdate.take(400).forEach { ref ->
                    batch.update(
                        ref,
                        mapOf(
                            "aisle" to trimmedNew,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()

                refsToUpdate.drop(400).chunked(400).forEach { chunk ->
                    val extraBatch = db.batch()
                    chunk.forEach { ref ->
                        extraBatch.update(
                            ref,
                            mapOf(
                                "aisle" to trimmedNew,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                    extraBatch.commit().await()
                }
            } else {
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

    suspend fun reorderAisles(orderedAisleIds: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/aisles"
        return try {
            val uid = requireUserId()
            val aislesCol = db.collection("users").document(uid).collection("aisles")
            docPath = aislesCol.path

            orderedAisleIds
                .filter { it.isNotBlank() }
                .mapIndexed { index, id -> id to index.coerceIn(0, 1000) }
                .chunked(400)
                .forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { (id, order) ->
                        batch.update(
                            aislesCol.document(id),
                            mapOf(
                                "sortOrder" to order,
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

    suspend fun deleteAisle(aisleId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/aisles/$aisleId"
        return try {
            val uid = requireUserId()
            require(aisleId.isNotBlank()) { "El pasillo no es válido." }
            val docRef = db.collection("users").document(uid).collection("aisles").document(aisleId)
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

    suspend fun addHabitualItem(
        name: String,
        quantity: String,
        aisle: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/habitualItems"
        return try {
            val uid = requireUserId()
            val trimmedName = name.trim()
            val trimmedQty = quantity.trim()
            val trimmedAisle = aisle.trim()
            require(trimmedName.length in 1..80) { "El producto debe tener entre 1 y 80 caracteres." }
            require(trimmedQty.length <= 30) { "La cantidad no puede superar los 30 caracteres." }
            require(trimmedAisle.length <= 40) { "El pasillo no puede superar los 40 caracteres." }

            val docRef = db.collection("users").document(uid).collection("habitualItems").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to trimmedName,
                    "quantity" to trimmedQty,
                    "aisle" to trimmedAisle,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateHabitualItem(
        habitualId: String,
        name: String,
        quantity: String,
        aisle: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/habitualItems/$habitualId"
        return try {
            val uid = requireUserId()
            require(habitualId.isNotBlank()) { "El producto habitual no es válido." }
            val trimmedName = name.trim()
            val trimmedQty = quantity.trim()
            val trimmedAisle = aisle.trim()
            require(trimmedName.length in 1..80) { "El producto debe tener entre 1 y 80 caracteres." }
            require(trimmedQty.length <= 30) { "La cantidad no puede superar los 30 caracteres." }
            require(trimmedAisle.length <= 40) { "El pasillo no puede superar los 40 caracteres." }

            val docRef = db.collection("users").document(uid).collection("habitualItems").document(habitualId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to trimmedName,
                    "quantity" to trimmedQty,
                    "aisle" to trimmedAisle,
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

    suspend fun deleteHabitualItem(habitualId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/habitualItems/$habitualId"
        return try {
            val uid = requireUserId()
            require(habitualId.isNotBlank()) { "El producto habitual no es válido." }
            val docRef = db.collection("users").document(uid).collection("habitualItems").document(habitualId)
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
}
