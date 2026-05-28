package com.health.monitor.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val password: String,
    val nickname: String? = null,
    val phone: String? = null,
    val heightCm: Double? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cycle_logs",
    foreignKeys = [ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("userId")])
data class CycleLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val startDate: String,
    val endDate: String,
    val cycleLength: Int? = null,
    val periodLength: Int? = null,
    val flowLevel: String? = null,
    val symptoms: String? = null,
    val mood: String? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "body_metrics",
    foreignKeys = [ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("userId")])
data class BodyMetricEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val metricDate: String,
    val metricTime: String = "00:00",
    val weightKg: Double? = null,
    val bbtCelsius: Double? = null,
    val systolicBp: Int? = null,
    val diastolicBp: Int? = null,
    val heartRate: Int? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pregnancy_info",
    foreignKeys = [ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("userId")])
data class PregnancyInfoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val lmpDate: String,
    val dueDate: String,
    val prePregnancyWeightKg: Double? = null,
    val heightCm: Double? = null,
    val babyCount: Int = 1,
    val status: String = "active",
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "kick_counts",
    foreignKeys = [ForeignKey(entity = PregnancyInfoEntity::class, parentColumns = ["id"], childColumns = ["pregnancyId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("pregnancyId")])
data class KickCountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pregnancyId: Long,
    val countDate: String,
    val startTime: String,
    val endTime: String? = null,
    val kickCount: Int = 0,
    val durationMinutes: Int? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "contractions",
    foreignKeys = [ForeignKey(entity = PregnancyInfoEntity::class, parentColumns = ["id"], childColumns = ["pregnancyId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("pregnancyId")])
data class ContractionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pregnancyId: Long,
    val startTime: Long,
    val endTime: Long? = null,
    val durationSeconds: Int? = null,
    val intervalSeconds: Int? = null,
    val intensity: String? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pregnancy_appointments",
    foreignKeys = [ForeignKey(entity = PregnancyInfoEntity::class, parentColumns = ["id"], childColumns = ["pregnancyId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("pregnancyId")])
data class PregnancyAppointmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pregnancyId: Long,
    val appointmentDate: String,
    val appointmentType: String,
    val weekNumber: Int? = null,
    val doctor: String? = null,
    val location: String? = null,
    val notes: String? = null,
    val reminder: Boolean = false,
    val status: String = "scheduled",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pregnancy_symptoms",
    foreignKeys = [ForeignKey(entity = PregnancyInfoEntity::class, parentColumns = ["id"], childColumns = ["pregnancyId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("pregnancyId")])
data class PregnancySymptomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pregnancyId: Long,
    val symptomDate: String,
    val symptomType: String,
    val severity: Int = 1,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "health_suggestions",
    foreignKeys = [ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("userId")])
data class HealthSuggestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val category: String,
    val title: String,
    val content: String,
    val priority: Int = 3,
    val isRead: Boolean = false,
    val isDismissed: Boolean = false,
    val relatedData: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "community_articles",
    indices = [Index("category"), Index("title")])
data class CommunityArticleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val summary: String,
    val content: String,
    val category: String,
    val tags: String? = null,
    val source: String? = null,
    val author: String? = null,
    val isPublished: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_articles",
    foreignKeys = [
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CommunityArticleEntity::class, parentColumns = ["id"], childColumns = ["articleId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("userId"), Index("articleId")])
data class SavedArticleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val articleId: Long,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
