package com.example.smart_internship.data.model

data class StudentProfile(
    val studentId: String = "",
    val fullName: String = "",
    val email: String = "",
    val collegeName: String = "",
    val degree: String = "",
    val semester: String = "",
    val location: String = "",
    val skills: List<String> = emptyList(),
    val resumeName: String = "",
    val resumePath: String = "",
    val resumeUrl: String = "",
    val resumeUploadedAt: Long = 0L,
    val resumeAnalyzed: Boolean = false,
    val resumeAnalysisUpdatedAt: Long = 0L,
    val recommendationsReady: Boolean = false,
    val parsedSkills: List<String> = emptyList(),
    val parsedRoleKeywords: List<String> = emptyList(),
    val strongestJobDomain: String = "",
    val averageMatchScore: Int = 0,
    val bestMatchedJobId: String = "",
    val missingSkills: List<String> = emptyList(),
    val portfolioUrl: String = "",
    val activelyLooking: Boolean = true,
    val appliedCount: Int = 0,
    val interviewCount: Int = 0,
    val offerCount: Int = 0
)

