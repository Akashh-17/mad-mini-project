package com.example.smart_internship.data.repository

import com.example.smart_internship.data.model.ResumeAnalysis
import com.example.smart_internship.data.model.StudentProfile
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.Locale

class ResumeAnalysisRepository(
    private val firestore: FirebaseFirestore
) {

    suspend fun analyzeAndStore(profile: StudentProfile): ResumeAnalysis {
        val analysis = buildProfileBackedAnalysis(profile)
        firestore.collection("students")
            .document(profile.studentId)
            .collection("resume_analysis")
            .document("latest")
            .set(analysis)
            .await()

        firestore.collection("students")
            .document(profile.studentId)
            .set(
                mapOf(
                    "resumeAnalyzed" to true,
                    "resumeAnalysisUpdatedAt" to analysis.resumeAnalyzedAt,
                    "parsedSkills" to analysis.parsedSkills,
                    "parsedRoleKeywords" to analysis.parsedRoleKeywords,
                    "recommendationsReady" to false
                ),
                SetOptions.merge()
            )
            .await()

        return analysis
    }

    suspend fun getLatestAnalysis(studentId: String): ResumeAnalysis? {
        return firestore.collection("students")
            .document(studentId)
            .collection("resume_analysis")
            .document("latest")
            .get()
            .await()
            .toObject(ResumeAnalysis::class.java)
    }

    private fun buildProfileBackedAnalysis(profile: StudentProfile): ResumeAnalysis {
        val normalizedSkills = profile.skills.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase(Locale.getDefault()) }
        val tools = normalizedSkills.filter { TOOL_KEYWORDS.contains(it.lowercase(Locale.getDefault())) }
        val degree = profile.degree.trim()
        val branch = inferBranch(degree)
        val roles = inferRoleKeywords(normalizedSkills, degree)
        val summary = if (normalizedSkills.isEmpty()) {
            "Resume file is uploaded, but parser service is not configured yet. Add skills in profile or connect backend parser for full extraction."
        } else {
            "Profile-based resume analysis prepared from student profile and uploaded resume metadata."
        }

        return ResumeAnalysis(
            studentId = profile.studentId,
            fullName = profile.fullName,
            email = profile.email,
            phone = "",
            parsedSkills = normalizedSkills,
            parsedTools = tools,
            parsedDegree = degree,
            parsedBranch = branch,
            parsedCollege = profile.collegeName.trim(),
            parsedProjects = inferProjectKeywords(normalizedSkills),
            parsedRoleKeywords = roles,
            parsedCertifications = emptyList(),
            experienceLevel = if (isFresher(profile)) "fresher" else "student",
            fresher = isFresher(profile),
            preferredLocations = profile.location.takeIf { it.isNotBlank() }?.let { listOf(it.trim()) } ?: emptyList(),
            preferredJobTypes = listOf("internship"),
            resumeSummary = summary,
            parserSource = "PROFILE_FALLBACK",
            resumeAnalyzedAt = System.currentTimeMillis(),
            matchReady = normalizedSkills.isNotEmpty() || degree.isNotBlank() || profile.location.isNotBlank()
        )
    }

    private fun isFresher(profile: StudentProfile): Boolean {
        val sem = profile.semester.trim().lowercase(Locale.getDefault())
        return sem.isBlank() || sem.any { it.isDigit() }
    }

    private fun inferProjectKeywords(skills: List<String>): List<String> {
        val projectBuckets = listOf(
            "android", "kotlin", "java", "react", "node", "python", "ml", "sql", "firebase"
        )
        return skills
            .map { it.lowercase(Locale.getDefault()) }
            .filter { skill -> projectBuckets.any { key -> skill.contains(key) } }
            .take(6)
            .distinct()
    }

    private fun inferRoleKeywords(skills: List<String>, degree: String): List<String> {
        val roleKeywords = mutableSetOf<String>()
        val loweredSkills = skills.map { it.lowercase(Locale.getDefault()) }

        if (loweredSkills.any { it.contains("android") || it.contains("kotlin") }) roleKeywords += "android"
        if (loweredSkills.any { it.contains("react") || it.contains("javascript") || it.contains("frontend") }) roleKeywords += "frontend"
        if (loweredSkills.any { it.contains("node") || it.contains("spring") || it.contains("backend") }) roleKeywords += "backend"
        if (loweredSkills.any { it.contains("sql") || it.contains("power bi") || it.contains("analytics") }) roleKeywords += "data"
        if (loweredSkills.any { it.contains("ml") || it.contains("ai") || it.contains("tensorflow") }) roleKeywords += "machine learning"
        if (degree.lowercase(Locale.getDefault()).contains("computer")) roleKeywords += "software"

        return roleKeywords.toList().ifEmpty { listOf("intern", "developer") }
    }

    private fun inferBranch(degree: String): String {
        val lowered = degree.lowercase(Locale.getDefault())
        return when {
            lowered.contains("computer") || lowered.contains("cse") -> "computer science"
            lowered.contains("information") || lowered.contains("it") -> "information technology"
            lowered.contains("electrical") -> "electrical"
            lowered.contains("mechanical") -> "mechanical"
            else -> degree
        }
    }

    companion object {
        private val TOOL_KEYWORDS = setOf(
            "kotlin", "java", "python", "javascript", "typescript", "react", "node", "firebase",
            "sql", "mongodb", "git", "figma", "docker", "aws", "gcp", "power bi"
        )
    }
}


