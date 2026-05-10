package com.nyamandi.kukuhub.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nyamandi.kukuhub.model.HealthLog
import com.nyamandi.kukuhub.model.UserProfile
import com.nyamandi.kukuhub.model.VaccinationRecord
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ProfileRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun getUserProfile(uid: String): Flow<UserProfile> = callbackFlow {
        if (uid.isEmpty()) {
            trySend(UserProfile())
            close()
            return@callbackFlow
        }

        val listener = firestore.collection("users")
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val profile = snapshot?.toObject(UserProfile::class.java) ?: UserProfile()
                trySend(profile)
            }
        awaitClose { listener.remove() }
    }

    suspend fun updateUserProfile(uid: String, updates: Map<String, Any>) {
        val doc = firestore.collection("users").document(uid)
        val snapshot = doc.get().await()
        if (snapshot.exists()) {
            doc.update(updates).await()
        } else {
            doc.set(updates).await()
        }
    }

    fun getHealthLogs(uid: String): Flow<List<HealthLog>> = callbackFlow {
        if (uid.isEmpty()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = firestore.collection("users")
            .document(uid)
            .collection("health_logs")
            .orderBy("date", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val logs = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(HealthLog::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(logs)
            }
        awaitClose { listener.remove() }
    }

    suspend fun addHealthLog(log: HealthLog) {
        if (log.uid.isNotEmpty()) {
            firestore.collection("users")
                .document(log.uid)
                .collection("health_logs")
                .add(log)
                .await()
        }
    }

    suspend fun deleteHealthLog(uid: String, logId: String) {
        if (uid.isNotEmpty() && logId.isNotEmpty()) {
            firestore.collection("users")
                .document(uid)
                .collection("health_logs")
                .document(logId)
                .delete()
                .await()
        }
    }

    fun getVaccinations(uid: String): Flow<List<VaccinationRecord>> = callbackFlow {
        if (uid.isEmpty()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = firestore.collection("users")
            .document(uid)
            .collection("vaccinations")
            .orderBy("dateAdministered", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val records = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(VaccinationRecord::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(records)
            }
        awaitClose { listener.remove() }
    }

    suspend fun addVaccination(record: VaccinationRecord) {
        if (record.uid.isNotEmpty()) {
            firestore.collection("users")
                .document(record.uid)
                .collection("vaccinations")
                .add(record)
                .await()
        }
    }

    suspend fun deleteVaccination(uid: String, recordId: String) {
        if (uid.isNotEmpty() && recordId.isNotEmpty()) {
            firestore.collection("users")
                .document(uid)
                .collection("vaccinations")
                .document(recordId)
                .delete()
                .await()
        }
    }
}
