package com.example.smart_internship.data.repository

import com.example.smart_internship.data.model.RecruiterProfile
import com.example.smart_internship.data.model.StudentProfile
import com.example.smart_internship.data.model.UserAccount
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class ProfileRepository(private val firestore: FirebaseFirestore) {

    suspend fun getStudentProfile(uid: String): StudentProfile? {
        return firestore.collection("students").document(uid).get().await()
            .toObject(StudentProfile::class.java)
    }

    suspend fun getRecruiterProfile(uid: String): RecruiterProfile? {
        return firestore.collection("recruiters").document(uid).get().await()
            .toObject(RecruiterProfile::class.java)
    }

    suspend fun getUserAccount(uid: String): UserAccount? {
        return firestore.collection("users").document(uid).get().await()
            .toObject(UserAccount::class.java)
    }

    suspend fun getUserFullName(uid: String): String {
        return getUserAccount(uid)?.fullName.orEmpty().trim()
    }
}

