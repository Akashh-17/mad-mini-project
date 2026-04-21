package com.example.smart_internship.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.smart_internship.data.local.entity.RecentJobEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentJobDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecentJob(job: RecentJobEntity)

    @Query("SELECT * FROM recent_jobs ORDER BY viewedAt DESC LIMIT 20")
    fun observeRecentJobs(): Flow<List<RecentJobEntity>>
}

