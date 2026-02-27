package com.dezignpool.crm.data.local.database

import androidx.room.*
import com.dezignpool.crm.data.local.entities.LeadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LeadDao {

    @Query("SELECT * FROM leads ORDER BY createdAt DESC")
    fun getAllLeads(): Flow<List<LeadEntity>>

    @Query("SELECT * FROM leads WHERE status = :status ORDER BY updatedAt DESC")
    fun getLeadsByStatus(status: String): Flow<List<LeadEntity>>

    @Query("SELECT * FROM leads WHERE score = :score ORDER BY createdAt DESC")
    fun getLeadsByScore(score: String): Flow<List<LeadEntity>>

    @Query("SELECT * FROM leads WHERE id = :id")
    fun getLeadById(id: String): Flow<LeadEntity?>

    @Query("""
        SELECT * FROM leads
        WHERE name LIKE '%' || :query || '%'
        OR phone LIKE '%' || :query || '%'
        OR email LIKE '%' || :query || '%'
        ORDER BY createdAt DESC
    """)
    fun searchLeads(query: String): Flow<List<LeadEntity>>

    @Query("SELECT * FROM leads WHERE status NOT IN ('WON', 'LOST') ORDER BY score DESC, createdAt DESC")
    fun getActiveLeads(): Flow<List<LeadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLead(lead: LeadEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeads(leads: List<LeadEntity>)

    @Update
    suspend fun updateLead(lead: LeadEntity)

    @Delete
    suspend fun deleteLead(lead: LeadEntity)

    @Query("DELETE FROM leads WHERE id = :id")
    suspend fun deleteLeadById(id: String)

    @Query("SELECT COUNT(*) FROM leads")
    suspend fun getTotalLeadsCount(): Int

    @Query("SELECT COUNT(*) FROM leads WHERE score = 'HOT'")
    suspend fun getHotLeadsCount(): Int

    @Query("SELECT COUNT(*) FROM leads WHERE status = 'WON' AND updatedAt >= :startOfMonth")
    suspend fun getWonThisMonthCount(startOfMonth: Long): Int

    @Query("SELECT COUNT(*) FROM leads WHERE createdAt >= :startOfDay")
    suspend fun getNewTodayCount(startOfDay: Long): Int

    @Query("""
        SELECT COUNT(*) * 100.0 / NULLIF((SELECT COUNT(*) FROM leads), 0)
        FROM leads WHERE status IN ('WON')
    """)
    suspend fun getConversionRate(): Float

    @Query("SELECT * FROM leads WHERE metaLeadId = :metaLeadId LIMIT 1")
    suspend fun getLeadByMetaId(metaLeadId: String): LeadEntity?

    @Query("UPDATE leads SET status = :status, updatedAt = :timestamp WHERE id = :id")
    suspend fun updateLeadStatus(id: String, status: String, timestamp: Long)

    @Query("UPDATE leads SET score = :score, updatedAt = :timestamp WHERE id = :id")
    suspend fun updateLeadScore(id: String, score: String, timestamp: Long)

    @Query("UPDATE leads SET whatsappMessageCount = whatsappMessageCount + 1, lastContactedAt = :timestamp WHERE id = :id")
    suspend fun incrementWhatsAppCount(id: String, timestamp: Long)

    @Query("UPDATE leads SET callCount = callCount + 1, lastContactedAt = :timestamp WHERE id = :id")
    suspend fun incrementCallCount(id: String, timestamp: Long)
}
