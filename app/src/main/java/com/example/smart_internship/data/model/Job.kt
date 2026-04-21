package com.example.smart_internship.data.model

import java.io.Serializable

data class Job(
    val jobId: String = "",
    val recruiterId: String = "",
    val companyName: String = "",
    val companyLogoUrl: String = "",
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val type: String = "internship",
    val mode: String = "remote",
    val stipendOrSalary: String = "",
    val skillsRequired: List<String> = emptyList(),
    val applicationDeadline: Long = 0L,
    val postedAt: Long = System.currentTimeMillis(),
    val status: String = "active",
    val applicantsCount: Int = 0,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
) : Serializable


