package com.example.smart_internship.data.model

import java.io.Serializable

data class JobApplication(
    val applicationId: String = "",
    val jobId: String = "",
    val recruiterId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val resumeName: String = "",
    val resumeUrl: String = "",
    val studentResumeUrl: String = "",
    val studentResumeName: String = "",
    val studentPortfolioUrl: String = "",
    val appliedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val currentStage: String = "APPLIED",
    val status: String = "pending",
    val interviewScheduled: Boolean = false,
    val interviewTime: String = "",
    val interviewLocationOrLink: String = "",
    val recruiterNotes: String = "",
    val recruiterNote: String = "",
    val interviewDate: Long? = null,
    val interviewMode: String = "",
    val followUpDate: Long? = null,
    val jobTitle: String = "",
    val companyName: String = "",
    val stipendOrSalary: String = "",
    val jobDeleted: Boolean = false,
    val jobActive: Boolean = true,
    val jobStatus: String = "active"
) : Serializable


