package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.TripRouteEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class FirestoreTripDataSource(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Pengguna harus masuk dengan Google sebelum mengakses Cloud Firestore." }
        return uid
    }

    fun currentUserIdOrNull(): String? = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    suspend fun upsertRemoteTrip(entity: TripRouteEntity): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Belum masuk akun Google"))
        require(entity.id.isNotBlank()) { "ID rute tidak boleh kosong" }
        val docPath = "users/$uid/trips/${entity.id}"
        return try {
            val docRef = db.collection("users").document(uid)
                .collection("trips").document(entity.id)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(FirestoreTripDto.toUpdateMap(entity)).await()
            } else {
                docRef.set(FirestoreTripDto.toCreateMap(entity, uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRemoteTrip(tripId: String): Result<Unit> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Belum masuk akun Google"))
        require(tripId.isNotBlank()) { "ID rute tidak boleh kosong" }
        val docPath = "users/$uid/trips/$tripId"
        return try {
            db.collection("users").document(uid)
                .collection("trips").document(tripId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchAllUserTrips(): Result<List<FirestoreTripDto>> {
        val uid = currentUserIdOrNull()
            ?: return Result.failure(IllegalStateException("Belum masuk akun Google"))
        val path = "users/$uid/trips"
        return try {
            val snapshot = db.collection("users").document(uid)
                .collection("trips")
                .get()
                .await()
            val trips = snapshot.toObjects(
                FirestoreTripDto::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(trips)
        } catch (e: CancellationException) {
            val firestoreError = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null) throw e
            handleFirestoreError(firestoreError, OperationType.LIST, path)
            Result.failure(firestoreError)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}
