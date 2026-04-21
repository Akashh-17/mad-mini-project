package com.example.smart_internship.data.model

import java.io.Serializable

data class JobRecommendation(
    val studentId: String = "",
    val jobId: String = "",
    val jobTitle: String = "",
    val companyName: String = "",
    val location: String = "",
    val matchScore: Int = 0,
    val matchedSkills: List<String> = emptyList(),
    val missingSkills: List<String> = emptyList(),
    val reason: String = "",
    val recommendationTags: List<String> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
) : Serializable

