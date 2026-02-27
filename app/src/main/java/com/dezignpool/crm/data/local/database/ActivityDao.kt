package com.dezignpool.crm.data.local.database

import androidx.room.*
import com.dezignpool.crm.data.local.entities.ActivityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {

    @Query("SELECT * FROM activities WHERE leadId = :leadId ORDER BY timestamp DESC")
    fun getActivitiesForLead(leadId: String): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentActivities(limit: Int = 20): Flow<List<ActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivities(activities: List<ActivityEntity>)

    @Delete
    suspend fun deleteActivity(activity: ActivityEntity)

    @Query("DELETE FROM activities WHERE leadId = :leadId")
    suspend fun deleteActivitiesForLead(leadId: String)

    @Query("SELECT COUNT(*) FROM activities WHERE leadId = :leadId AND type LIKE 'WHATSAPP%'")
    suspend fun getWhatsAppCountForLead(leadId: String): Int
}
