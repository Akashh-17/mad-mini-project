package com.example.smart_internship.di

import android.content.Context
import com.example.smart_internship.data.local.AppDatabase
import com.example.smart_internship.data.repository.ApplicationRepository
import com.example.smart_internship.data.repository.AuthRepository
import com.example.smart_internship.data.repository.JobRepository
import com.example.smart_internship.data.repository.NotificationRepository
import com.example.smart_internship.data.repository.ProfileRepository
import com.example.smart_internship.data.repository.RecommendationRepository
import com.example.smart_internship.data.repository.ResumeAnalysisRepository
import com.example.smart_internship.data.storage.SupabaseStorageService
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object ServiceLocator {
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    fun provideAuthRepository(): AuthRepository = AuthRepository(auth, firestore)

    fun provideProfileRepository(): ProfileRepository = ProfileRepository(firestore)

    fun provideNotificationRepository(): NotificationRepository = NotificationRepository(firestore)

    fun provideJobRepository(context: Context): JobRepository {
        val database = AppDatabase.getInstance(context)
        return JobRepository(firestore, database.recentJobDao())
    }

    fun provideApplicationRepository(): ApplicationRepository {
        return ApplicationRepository(firestore, provideNotificationRepository())
    }

    fun provideResumeAnalysisRepository(): ResumeAnalysisRepository {
        return ResumeAnalysisRepository(firestore)
    }

    fun provideRecommendationRepository(): RecommendationRepository {
        return RecommendationRepository(
            firestore = firestore,
            profileRepository = provideProfileRepository(),
            resumeAnalysisRepository = provideResumeAnalysisRepository()
        )
    }

    fun provideSupabaseStorageService(): SupabaseStorageService = SupabaseStorageService()
}
