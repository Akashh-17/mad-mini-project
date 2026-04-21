package com.example.smart_internship.data.model

import java.io.Serializable

data class ResumeAnalysis(
    val studentId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val parsedSkills: List<String> = emptyList(),
    val parsedTools: List<String> = emptyList(),
    val parsedDegree: String = "",
    val parsedBranch: String = "",
    val parsedCollege: String = "",
    val parsedProjects: List<String> = emptyList(),
    val parsedRoleKeywords: List<String> = emptyList(),
    val parsedCertifications: List<String> = emptyList(),
    val experienceLevel: String = "",
    val fresher: Boolean = true,
    val preferredLocations: List<String> = emptyList(),
    val preferredJobTypes: List<String> = emptyList(),
    val resumeSummary: String = "",
    val parserSource: String = "PROFILE_FALLBACK",
    val resumeAnalyzedAt: Long = System.currentTimeMillis(),
    val matchReady: Boolean = false
) : Serializable

