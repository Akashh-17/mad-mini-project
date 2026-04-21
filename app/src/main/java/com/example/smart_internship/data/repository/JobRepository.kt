package com.example.smart_internship.data.repository

import android.util.Log
import com.example.smart_internship.data.local.dao.RecentJobDao
import com.example.smart_internship.data.local.entity.RecentJobEntity
import com.example.smart_internship.data.model.Job
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class JobRepository(
    private val firestore: FirebaseFirestore,
    private val recentJobDao: RecentJobDao
) {
    companion object {
        private const val TAG = "JobRepository_DEBUG"
    }

    fun observeActiveJobs(query: String = ""): Flow<List<Job>> = callbackFlow {
        Log.d(TAG, "observeActiveJobs() START - query: '$query'")
        val listener = firestore.collection("jobs")
            .whereEqualTo("status", "active")
            .addSnapshotListener { snapshot, error ->
                Log.d(TAG, "Firestore listener triggered")
                if (error != null) {
                    Log.e(TAG, "FIRESTORE ERROR: ${error.message}", error)
                    close(error)
                    return@addSnapshotListener
                }
                
                val docCount = snapshot?.documents?.size ?: 0
                Log.d(TAG, "Firestore returned $docCount documents")
                
                val jobs = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        val job = doc.toObject(Job::class.java)
                        Log.d(TAG, "Mapped doc ${doc.id} -> Job: title='${job?.title}', status='${job?.status}'")
                        job
                    } catch (e: Exception) {
                        Log.e(TAG, "MAPPING ERROR for doc ${doc.id}: ${e.message}")
                        null
                    }
                }.orEmpty()
                
                Log.d(TAG, "After mapping: ${jobs.size} valid jobs")
                jobs.forEach { job ->
                    Log.d(TAG, "  - ${job.jobId}: '${job.title}' (status=${job.status}, recruiterId=${job.recruiterId})")
                }
                
                val visibleJobs = jobs.filter { !it.isDeleted }

                val filtered = if (query.isBlank()) visibleJobs else {
                    visibleJobs.filter {
                        it.title.contains(query, true) ||
                            it.companyName.contains(query, true) ||
                            it.location.contains(query, true)
                    }
                }
                Log.d(TAG, "After filtering: ${filtered.size} jobs (query='$query')")
                
                trySend(filtered.sortedByDescending { it.postedAt })
                Log.d(TAG, "Sent ${filtered.size} jobs to subscriber")
            }

        awaitClose { 
            Log.d(TAG, "observeActiveJobs() CLOSED")
            listener.remove() 
        }
    }

    fun observeRecruiterJobs(recruiterId: String): Flow<List<Job>> = callbackFlow {
        val listener = firestore.collection("jobs")
            .whereEqualTo("recruiterId", recruiterId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val jobs = snapshot?.documents
                    ?.mapNotNull { it.toObject(Job::class.java) }
                    ?.filterNot { it.isDeleted }
                    .orEmpty()
                trySend(jobs.sortedByDescending { it.postedAt })
            }

        awaitClose { listener.remove() }
    }

    suspend fun postJob(job: Job): Result<String> = runCatching {
        val ref = firestore.collection("jobs").document()
        val payload = job.copy(
            jobId = ref.id,
            postedAt = System.currentTimeMillis(),
            isDeleted = false,
            deletedAt = null,
            status = "active"
        )
        ref.set(payload).await()
        ref.id
    }

    suspend fun updateJob(job: Job): Result<Unit> = runCatching {
        firestore.collection("jobs").document(job.jobId).set(job).await()
    }

    suspend fun closeJob(jobId: String): Result<Unit> = runCatching {
        updateJobStatus(jobId, "closed").getOrThrow()
    }

    suspend fun updateJobStatus(jobId: String, status: String): Result<Unit> = runCatching {
        val jobRef = firestore.collection("jobs").document(jobId)
        val applicationDocs = firestore.collection("applications")
            .whereEqualTo("jobId", jobId)
            .get()
            .await()
            .documents

        val now = System.currentTimeMillis()
        val isDeleted = status.equals("deleted", ignoreCase = true)
        val isActive = status.equals("active", ignoreCase = true)
        val batch = firestore.batch()

        val jobUpdates = mutableMapOf<String, Any>(
            "status" to status,
            "isDeleted" to isDeleted
        )
        if (isDeleted) {
            jobUpdates["deletedAt"] = now
        } else {
            jobUpdates["deletedAt"] = FieldValue.delete()
        }
        batch.update(jobRef, jobUpdates)

        applicationDocs.forEach { appDoc ->
            applyApplicationJobState(batch, appDoc.reference.path, status, isDeleted, isActive, now)
        }
        batch.commit().await()
    }

    suspend fun deleteJob(jobId: String): Result<Unit> = runCatching {
        updateJobStatus(jobId, "deleted").getOrThrow()
    }

    suspend fun getJobById(jobId: String): Job? {
        val snapshot = firestore.collection("jobs").document(jobId).get().await()
        val job = snapshot.toObject(Job::class.java)
        return job?.takeIf { !it.isDeleted }
    }

    private fun applyApplicationJobState(
        batch: WriteBatch,
        applicationPath: String,
        status: String,
        isDeleted: Boolean,
        isActive: Boolean,
        now: Long
    ) {
        val ref = firestore.document(applicationPath)
        val updates = mutableMapOf<String, Any?>(
            "jobDeleted" to isDeleted,
            "jobActive" to isActive,
            "jobStatus" to status.lowercase(),
            "updatedAt" to now
        )
        if (isDeleted) {
            updates["status"] = "closed"
            updates["recruiterNote"] = "Posting removed"
        }
        val nonNullUpdates = updates.filterValues { it != null }.mapValues { it.value as Any }
        batch.update(ref, nonNullUpdates)
    }

    suspend fun cacheViewedJob(job: Job) {
        recentJobDao.insertRecentJob(
            RecentJobEntity(
                jobId = job.jobId,
                title = job.title,
                companyName = job.companyName,
                location = job.location,
                viewedAt = System.currentTimeMillis()
            )
        )
    }

    fun observeRecentJobs() = recentJobDao.observeRecentJobs()
}

