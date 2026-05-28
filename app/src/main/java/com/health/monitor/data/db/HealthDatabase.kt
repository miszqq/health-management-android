package com.health.monitor.data.db

import android.content.ContentValues
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.health.monitor.data.db.dao.*
import com.health.monitor.data.db.entity.*

@Database(
    entities = [
        UserEntity::class,
        CycleLogEntity::class,
        BodyMetricEntity::class,
        PregnancyInfoEntity::class,
        KickCountEntity::class,
        ContractionEntity::class,
        PregnancyAppointmentEntity::class,
        PregnancySymptomEntity::class,
        HealthSuggestionEntity::class,
        CommunityArticleEntity::class,
        SavedArticleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HealthDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun cycleLogDao(): CycleLogDao
    abstract fun bodyMetricDao(): BodyMetricDao
    abstract fun pregnancyDao(): PregnancyDao
    abstract fun kickCountDao(): KickCountDao
    abstract fun contractionDao(): ContractionDao
    abstract fun appointmentDao(): AppointmentDao
    abstract fun pregnancySymptomDao(): PregnancySymptomDao
    abstract fun healthSuggestionDao(): HealthSuggestionDao
    abstract fun communityArticleDao(): CommunityArticleDao
    abstract fun savedArticleDao(): SavedArticleDao

    companion object {
        @Volatile
        private var INSTANCE: HealthDatabase? = null

        fun getDatabase(context: Context): HealthDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HealthDatabase::class.java,
                    "health_db"
                )
                    .addCallback(SeedCallback())
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private fun seedData(db: SupportSQLiteDatabase) {
            // Insert default admin user
            val now = System.currentTimeMillis()
            val userValues = ContentValues().apply {
                put("username", "admin")
                put("password", "admin123")
                put("nickname", "用户")
                put("createdAt", now)
            }
            db.insert("users", SQL_CONFLICT_IGNORE, userValues)

            // Insert seed community articles
            SeedData.communityArticles.forEach { article ->
                db.insert("community_articles", SQL_CONFLICT_IGNORE, ContentValues().apply {
                    put("title", article.title)
                    put("summary", article.summary)
                    put("content", article.content)
                    put("category", article.category)
                    put("tags", article.tags)
                    put("source", article.source)
                    put("author", article.author)
                    put("isPublished", 1)
                    put("createdAt", now)
                })
            }
        }
    }

    private class SeedCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            seedData(db)
        }
    }
}

private const val SQL_CONFLICT_IGNORE = 5 // SQLite conflict algorithm: INSERT OR IGNORE
