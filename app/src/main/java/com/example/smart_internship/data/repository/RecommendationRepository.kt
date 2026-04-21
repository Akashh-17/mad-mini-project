package com.example.smart_internship.data.repository

import com.example.smart_internship.data.model.Job
import com.example.smart_internship.data.model.JobRecommendation
import com.example.smart_internship.data.model.ResumeAnalysis
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.math.roundToInt

class RecommendationRepository(
    private val firestore: FirebaseFirestore,
    private val profileRepository: ProfileRepository,
    private val resumeAnalysisRepository: ResumeAnalysisRepository
) {

    suspend fun refreshRecommendations(studentId: String, jobsInput: List<Job>? = null): List<JobRecommendation> {
        val profile = profileRepository.getStudentProfile(studentId) ?: return emptyList()
        val analysis = resumeAnalysisRepository.getLatestAnalysis(studentId)
            ?: return emptyList()

        val activeJobs = jobsInput ?: fetchActiveJobs()
        val ranked = activeJobs
            .filter { it.status.equals("active", ignoreCase = true) && !it.isDeleted }
            .map { buildRecommendation(analysis, it) }
            .filter { it.matchScore > 0 }
            .sortedByDescending { it.matchScore }
            .take(20)

        saveRecommendations(studentId, ranked)
        saveRecommendationSummary(studentId, ranked)
        return ranked
    }

    suspend fun getStoredRecommendations(studentId: String, limit: Int = 10): List<JobRecommendation> {
        return firestore.collection("students")
            .document(studentId)
            .collection("job_recommendations")
            .orderBy("matchScore", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(JobRecommendation::class.java) }
    }

    private suspend fun fetchActiveJobs(): List<Job> {
        return firestore.collection("jobs")
            .whereEqualTo("status", "active")
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(Job::class.java) }
            .filterNot { it.isDeleted }
    }

    private suspend fun saveRecommendations(studentId: String, recommendations: List<JobRecommendation>) {
        val collection = firestore.collection("students")
            .document(studentId)
            .collection("job_recommendations")

        val existing = collection.get().await().documents.map { it.id }.toSet()
        val incoming = recommendations.map { it.jobId }.toSet()

        val batch = firestore.batch()
        recommendations.forEach { recommendation ->
            val ref = collection.document(recommendation.jobId)
            batch.set(ref, recommendation)
        }
        (existing - incoming).forEach { staleId ->
            batch.delete(collection.document(staleId))
        }
        batch.commit().await()
    }

    private suspend fun saveRecommendationSummary(studentId: String, recommendations: List<JobRecommendation>) {
        val averageScore = if (recommendations.isEmpty()) 0 else recommendations.map { it.matchScore }.average().roundToInt()
        val topRecommendation = recommendations.firstOrNull()
        val topMissingSkills = recommendations
            .flatMap { it.missingSkills }
            .groupingBy { it.lowercase(Locale.getDefault()) }
            .eachCount()
            .toList()
            .sortedByDescending { it.second }
            .map { it.first }
            .take(8)

        firestore.collection("students")
            .document(studentId)
            .set(
                mapOf(
                    "recommendationsReady" to true,
                    "averageMatchScore" to averageScore,
                    "bestMatchedJobId" to (topRecommendation?.jobId ?: ""),
                    "strongestJobDomain" to detectDomain(recommendations),
                    "missingSkills" to topMissingSkills
                ),
                SetOptions.merge()
            )
            .await()
    }

    private fun buildRecommendation(analysis: ResumeAnalysis, job: Job): JobRecommendation {
        val resumeSkills = (analysis.parsedSkills + analysis.parsedTools)
            .map { normalize(it) }
            .filter { it.isNotBlank() }
            .toSet()

        val requiredSkillsRaw = job.skillsRequired.map { it.trim() }.filter { it.isNotBlank() }
        val requiredSkills = requiredSkillsRaw.map { normalize(it) }.toSet()
        val matchedSkills = requiredSkillsRaw.filter { resumeSkills.contains(normalize(it)) }
        val missingSkills = requiredSkillsRaw.filterNot { resumeSkills.contains(normalize(it)) }

        val skillScore = if (requiredSkills.isEmpty()) 0.0 else (matchedSkills.size.toDouble() / requiredSkills.size) * 45.0

        val roleSource = listOf(job.title, job.description, job.type).joinToString(" ").lowercase(Locale.getDefault())
        val roleHits = analysis.parsedRoleKeywords
            .map { it.lowercase(Locale.getDefault()) }
            .count { roleSource.contains(it) }
        val roleScore = (roleHits.coerceAtMost(4) / 4.0) * 20.0

        val degreeSource = listOf(job.title, job.description).joinToString(" ").lowercase(Locale.getDefault())
        val degreeFit = analysis.parsedDegree.isNotBlank() && degreeSource.contains(analysis.parsedBranch.lowercase(Locale.getDefault()))
        val educationScore = if (degreeFit) 10.0 else 3.0

        val locationScore = scoreLocation(analysis, job)
        val typeScore = scoreJobType(analysis, job)
        val fresherScore = scoreExperience(analysis, job)

        val finalScore = (skillScore + roleScore + educationScore + locationScore + typeScore + fresherScore)
            .coerceIn(0.0, 100.0)
            .roundToInt()

        val tags = mutableListOf<String>()
        if (matchedSkills.isNotEmpty()) tags += "skill-overlap"
        if (roleHits > 0) tags += "role-fit"
        if (locationScore >= 8.0) tags += "location-fit"
        if (fresherScore >= 8.0) tags += "fresher-friendly"

        return JobRecommendation(
            studentId = analysis.studentId,
            jobId = job.jobId,
            jobTitle = job.title,
            companyName = job.companyName,
            location = job.location,
            matchScore = finalScore,
            matchedSkills = matchedSkills.take(5),
            missingSkills = missingSkills.take(5),
            reason = buildReason(matchedSkills, missingSkills, roleHits, job),
            recommendationTags = tags,
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun scoreLocation(analysis: ResumeAnalysis, job: Job): Double {
        if (analysis.preferredLocations.isEmpty()) return if (job.mode.contains("remote", true)) 10.0 else 5.0
        val matches = analysis.preferredLocations.any { pref ->
            job.location.contains(pref, ignoreCase = true) || pref.contains(job.location, ignoreCase = true)
        }
        return if (matches || job.mode.contains("remote", true)) 10.0 else 2.0
    }

    private fun scoreJobType(analysis: ResumeAnalysis, job: Job): Double {
        if (analysis.preferredJobTypes.isEmpty()) return 3.0
        val match = analysis.preferredJobTypes.any { pref -> job.type.contains(pref, ignoreCase = true) }
        return if (match) 5.0 else 1.0
    }

    private fun scoreExperience(analysis: ResumeAnalysis, job: Job): Double {
        val content = listOf(job.title, job.description).joinToString(" ").lowercase(Locale.getDefault())
        val expectsExperience = content.contains("2+ year") || content.contains("3+ year") || content.contains("experienced")
        return if (analysis.fresher && expectsExperience) 2.0 else 10.0
    }

    private fun buildReason(
        matchedSkills: List<String>,
        missingSkills: List<String>,
        roleHits: Int,
        job: Job
    ): String {
        return when {
            matchedSkills.size >= 3 -> "Strong skill overlap for ${job.title}."
            roleHits > 0 && matchedSkills.isNotEmpty() -> "Role keywords align with your resume profile."
            matchedSkills.isNotEmpty() -> "You already match ${matchedSkills.joinToString(", ")} for this role."
            missingSkills.isNotEmpty() -> "Good target role; improve ${missingSkills.take(2).joinToString(", ")} to increase fit."
            else -> "General profile alignment with this opening."
        }
    }

    private fun normalize(value: String): String {
        return value.lowercase(Locale.getDefault()).trim()
    }

    private fun detectDomain(recommendations: List<JobRecommendation>): String {
        if (recommendations.isEmpty()) return ""
        val text = recommendations.take(8).joinToString(" ") { it.jobTitle.lowercase(Locale.getDefault()) }
        return when {
            text.contains("frontend") || text.contains("react") || text.contains("ui") -> "Frontend"
            text.contains("backend") || text.contains("api") || text.contains("server") -> "Backend"
            text.contains("android") || text.contains("mobile") -> "Mobile"
            text.contains("data") || text.contains("analyst") -> "Data"
            else -> "Software"
        }
    }
}


