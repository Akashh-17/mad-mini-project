package com.example.smart_internship.data.repository

import com.example.smart_internship.data.model.AuthRequest
import com.example.smart_internship.data.model.RecruiterProfile
import com.example.smart_internship.data.model.RoleType
import com.example.smart_internship.data.model.StudentProfile
import com.example.smart_internship.data.model.UserAccount
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {

    suspend fun signUp(request: AuthRequest): Result<String> = runCatching {
        try {
            val authResult = auth.createUserWithEmailAndPassword(request.email, request.password).await()
            val firebaseUser = authResult.user ?: throw IllegalStateException("User unavailable")
            val uid = firebaseUser.uid

            firebaseUser.updateProfile(
                UserProfileChangeRequest.Builder()
                    .setDisplayName(request.fullName)
                    .build()
            ).await()

            saveUserDocuments(
                uid = uid,
                fullName = request.fullName,
                email = request.email,
                roleType = request.roleType
            )

            uid
        } catch (e: FirebaseAuthUserCollisionException) {
            throw IllegalStateException("This email is already registered. Please login instead.")
        } catch (e: Exception) {
            throw e
        }
    }

    suspend fun login(email: String, password: String): Result<String> = runCatching {
        val authResult = auth.signInWithEmailAndPassword(email, password).await()
        authResult.user?.uid ?: throw IllegalStateException("Login failed")
    }

    suspend fun signInWithGoogle(credential: AuthCredential, selectedRole: RoleType): Result<RoleType> = runCatching {
        val authResult = auth.signInWithCredential(credential).await()
        val user = authResult.user ?: throw IllegalStateException("Google sign in failed")
        val uid = user.uid

        val userDoc = firestore.collection("users").document(uid).get().await()
        if (!userDoc.exists()) {
            // First time Google user, save role
            saveUserDocuments(
                uid = uid,
                fullName = user.displayName.orEmpty(),
                email = user.email.orEmpty(),
                roleType = selectedRole
            )
            selectedRole
        } else {
            // Existing user, return their actual role
            val role = userDoc.getString("role") ?: RoleType.STUDENT.name
            RoleType.valueOf(role)
        }
    }

    suspend fun fetchRole(uid: String): Result<RoleType> = runCatching {
        val doc = firestore.collection("users").document(uid).get().await()
        if (!doc.exists()) throw IllegalStateException("User profile not found in database")
        val role = doc.getString("role") ?: throw IllegalStateException("Role not defined for this user")
        RoleType.valueOf(role)
    }

    fun currentUserId(): String? = auth.currentUser?.uid

    fun currentDisplayName(): String? = auth.currentUser?.displayName

    fun logout() {
        auth.signOut()
    }

    private suspend fun saveUserDocuments(
        uid: String,
        fullName: String,
        email: String,
        roleType: RoleType
    ) {
        val safeName = fullName.trim()
        val safeEmail = email.trim()

        val baseUser = UserAccount(
            uid = uid,
            userId = uid,
            role = roleType.name,
            fullName = safeName,
            email = safeEmail
        )
        firestore.collection("users").document(uid).set(baseUser).await()

        when (roleType) {
            RoleType.STUDENT -> {
                val studentProfile = StudentProfile(
                    studentId = uid,
                    fullName = safeName,
                    email = safeEmail
                )
                firestore.collection("students").document(uid).set(studentProfile).await()
            }

            RoleType.RECRUITER -> {
                val recruiterProfile = RecruiterProfile(
                    recruiterId = uid,
                    fullName = safeName,
                    email = safeEmail
                )
                firestore.collection("recruiters").document(uid).set(recruiterProfile).await()
            }
        }
    }
}
