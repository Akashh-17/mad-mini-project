package com.example.smart_internship.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_jobs")
data class RecentJobEntity(
    @PrimaryKey val jobId: String,
    val title: String,
    val companyName: String,
    val location: String,
    val viewedAt: Long
)

