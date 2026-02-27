package com.dezignpool.crm.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.dezignpool.crm.data.local.entities.ActivityEntity
import com.dezignpool.crm.data.local.entities.FollowUpEntity
import com.dezignpool.crm.data.local.entities.LeadEntity
import com.dezignpool.crm.data.local.entities.WhatsAppTemplateEntity

@Database(
    entities = [
        LeadEntity::class,
        ActivityEntity::class,
        FollowUpEntity::class,
        WhatsAppTemplateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun leadDao(): LeadDao
    abstract fun activityDao(): ActivityDao
    abstract fun followUpDao(): FollowUpDao
    abstract fun whatsAppTemplateDao(): WhatsAppTemplateDao

    companion object {
        const val DATABASE_NAME = "dezignpool.db"
    }
}
