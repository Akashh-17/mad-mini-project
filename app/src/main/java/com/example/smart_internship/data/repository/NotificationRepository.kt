package com.example.smart_internship.data.repository

import com.example.smart_internship.data.model.AppNotification
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class NotificationRepository(private val firestore: FirebaseFirestore) {

    suspend fun create(notification: AppNotification) {
        firestore.collection("notifications")
            .document(notification.notificationId)
            .set(notification)
            .await()
    }

    fun observeForUser(userId: String): Flow<List<AppNotification>> = callbackFlow {
        val listener = firestore.collection("notifications")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { value, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = value?.documents?.mapNotNull { it.toObject(AppNotification::class.java) }
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()
                trySend(list)
            }

        awaitClose { listener.remove() }
    }
}

