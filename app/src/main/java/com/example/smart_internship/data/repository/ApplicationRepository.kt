package com.example.smart_internship.data.repository

import com.example.smart_internship.data.model.AppNotification
import com.example.smart_internship.data.model.Job
import com.example.smart_internship.data.model.JobApplication
import com.example.smart_internship.data.model.StudentProfile
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ApplicationRepository(
    private val firestore: FirebaseFirestore,
    private val notificationRepository: NotificationRepository
) {

    suspend fun applyToJob(job: Job, student: StudentProfile): Result<String> = runCatching {
        val existing = firestore.collection("applications")
            .whereEqualTo("jobId", job.jobId)
            .whereEqualTo("studentId", student.studentId)
            .get()
            .await()
        if (!existing.isEmpty) {
            throw IllegalStateException("You have already applied to this job")
        }

        val ref = firestore.collection("applications").document()
        val resolvedResumeUrl = student.resumeUrl.trim()
        val resolvedResumeName = student.resumeName.trim().ifBlank {
            resumeNameFromUrl(resolvedResumeUrl)
        }
        val application = JobApplication(
            applicationId = ref.id,
            jobId = job.jobId,
            recruiterId = job.recruiterId,
            studentId = student.studentId,
            studentName = student.fullName,
            studentEmail = student.email,
            resumeName = resolvedResumeName,
            resumeUrl = resolvedResumeUrl,
            studentResumeUrl = resolvedResumeUrl,
            studentResumeName = resolvedResumeName,
            studentPortfolioUrl = student.portfolioUrl,
            jobTitle = job.title,
            companyName = job.companyName,
            stipendOrSalary = job.stipendOrSalary,
            jobDeleted = false,
            jobActive = true,
            jobStatus = job.status.lowercase(),
            currentStage = "APPLIED",
            status = "pending",
            interviewScheduled = false,
            interviewTime = "",
            interviewLocationOrLink = "",
            recruiterNotes = "",
            appliedAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )

        ref.set(application).await()
        firestore.collection("jobs").document(job.jobId)
            .update("applicantsCount", job.applicantsCount + 1)
            .await()

        notificationRepository.create(
            AppNotification(
                notificationId = firestore.collection("notifications").document().id,
                userId = job.recruiterId,
                title = "New applicant",
                message = "${student.fullName} applied for ${job.title}",
                type = "application"
            )
        )

        ref.id
    }

    private fun resumeNameFromUrl(url: String): String {
        if (url.isBlank()) return ""
        return url.substringAfterLast('/').substringAfter('_').substringBefore('?')
    }

    fun observeStudentApplications(studentId: String): Flow<List<JobApplication>> = callbackFlow {
        val listener = firestore.collection("applications")
            .whereEqualTo("studentId", studentId)
            .addSnapshotListener { value, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = value?.documents?.mapNotNull { it.toObject(JobApplication::class.java) }
                    ?.sortedByDescending { it.appliedAt }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeRecruiterApplicants(recruiterId: String): Flow<List<JobApplication>> = callbackFlow {
        val listener = firestore.collection("applications")
            .whereEqualTo("recruiterId", recruiterId)
            .addSnapshotListener { value, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = value?.documents
                    ?.mapNotNull { it.toObject(JobApplication::class.java) }
                    ?.filter { !it.jobDeleted && it.jobActive && !it.jobStatus.equals("deleted", ignoreCase = true) }
                    ?.sortedByDescending { it.appliedAt }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeSingleApplication(applicationId: String): Flow<JobApplication?> = callbackFlow {
        val listener = firestore.collection("applications")
            .document(applicationId)
            .addSnapshotListener { value, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val app = value?.toObject(JobApplication::class.java)
                trySend(app)
            }
        awaitClose { listener.remove() }
    }

    suspend fun markApplicationsForDeletedJob(jobId: String) {
        val snapshot = firestore.collection("applications")
            .whereEqualTo("jobId", jobId)
            .get()
            .await()

        if (snapshot.isEmpty) return

        val now = System.currentTimeMillis()
        val batch = firestore.batch()
        snapshot.documents.forEach { doc ->
            batch.update(
                doc.reference,
                mapOf(
                    "jobDeleted" to true,
                    "jobActive" to false,
                    "jobStatus" to "deleted",
                    "updatedAt" to now
                )
            )
        }
        batch.commit().await()
    }

    suspend fun updateStage(
        application: JobApplication,
        newStage: String,
        note: String = "",
        interviewDate: Long? = null,
        interviewMode: String? = null,
        interviewLocationOrLink: String? = null
    ): Result<Unit> = runCatching {
        // Map stage to status
        val status = when (newStage) {
            "OFFER" -> "offered"
            "REJECTED" -> "rejected"
            "APPLIED", "SHORTLISTED", "INTERVIEW" -> "active"
            else -> "pending"
        }

        val updates = mutableMapOf<String, Any>(
            "currentStage" to newStage,
            "status" to status,
            "updatedAt" to System.currentTimeMillis(),
            "recruiterNotes" to note,
            "recruiterNote" to note
        )
        if (interviewDate != null) {
            updates["interviewScheduled"] = true
            updates["interviewDate"] = interviewDate
            updates["interviewTime"] = formatInterviewTime(interviewDate)
        } else if (newStage.equals("INTERVIEW", ignoreCase = true)) {
            updates["interviewScheduled"] = true
        }
        if (!interviewMode.isNullOrBlank()) {
            updates["interviewMode"] = interviewMode
        }
        if (!interviewLocationOrLink.isNullOrBlank()) {
            updates["interviewLocationOrLink"] = interviewLocationOrLink
        }

        firestore.collection("applications")
            .document(application.applicationId)
            .update(updates)
            .await()

        notificationRepository.create(
            AppNotification(
                notificationId = firestore.collection("notifications").document().id,
                userId = application.studentId,
                title = "Application status updated",
                message = "${application.jobTitle} - $newStage",
                type = "stage"
            )
        )
    }

    private fun formatInterviewTime(timeMillis: Long): String {
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timeMillis))
    }
}

