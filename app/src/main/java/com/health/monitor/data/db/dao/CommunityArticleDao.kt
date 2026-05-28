package com.health.monitor.data.db.dao

import androidx.room.*
import com.health.monitor.data.db.entity.CommunityArticleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CommunityArticleDao {
    @Query("SELECT * FROM community_articles WHERE isPublished = 1 ORDER BY createdAt DESC")
    fun getAllFlow(): Flow<List<CommunityArticleEntity>>

    @Query("SELECT * FROM community_articles WHERE isPublished = 1 ORDER BY createdAt DESC")
    suspend fun getAll(): List<CommunityArticleEntity>

    @Query("SELECT * FROM community_articles WHERE isPublished = 1 AND category = :category ORDER BY createdAt DESC")
    suspend fun getByCategory(category: String): List<CommunityArticleEntity>

    @Query("SELECT * FROM community_articles WHERE isPublished = 1 AND (title LIKE '%' || :query || '%' OR summary LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%') ORDER BY createdAt DESC")
    suspend fun search(query: String): List<CommunityArticleEntity>

    @Query("SELECT * FROM community_articles WHERE id = :id")
    suspend fun getById(id: Long): CommunityArticleEntity?

    @Insert
    suspend fun insert(article: CommunityArticleEntity): Long

    @Insert
    suspend fun insertAll(articles: List<CommunityArticleEntity>)

    @Query("SELECT COUNT(*) FROM community_articles")
    suspend fun count(): Int
}
