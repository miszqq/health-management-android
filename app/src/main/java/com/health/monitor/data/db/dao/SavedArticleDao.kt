package com.health.monitor.data.db.dao

import androidx.room.*
import com.health.monitor.data.db.entity.SavedArticleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedArticleDao {
    @Query("""
        SELECT a.* FROM saved_articles sa
        INNER JOIN community_articles a ON sa.articleId = a.id
        WHERE sa.userId = :userId
        ORDER BY sa.createdAt DESC
    """)
    fun getSavedArticlesFlow(userId: Long): Flow<List<com.health.monitor.data.db.entity.CommunityArticleEntity>>

    @Query("""
        SELECT a.* FROM saved_articles sa
        INNER JOIN community_articles a ON sa.articleId = a.id
        WHERE sa.userId = :userId
        ORDER BY sa.createdAt DESC
    """)
    suspend fun getSavedArticles(userId: Long): List<com.health.monitor.data.db.entity.CommunityArticleEntity>

    @Query("""
        SELECT a.* FROM saved_articles sa
        INNER JOIN community_articles a ON sa.articleId = a.id
        WHERE sa.userId = :userId AND (a.title LIKE '%' || :query || '%' OR a.summary LIKE '%' || :query || '%')
        ORDER BY sa.createdAt DESC
    """)
    suspend fun searchSaved(userId: Long, query: String): List<com.health.monitor.data.db.entity.CommunityArticleEntity>

    @Query("SELECT * FROM saved_articles WHERE userId = :userId AND articleId = :articleId LIMIT 1")
    suspend fun getSaved(userId: Long, articleId: Long): SavedArticleEntity?

    @Insert
    suspend fun insert(saved: SavedArticleEntity): Long

    @Query("DELETE FROM saved_articles WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_articles WHERE userId = :userId AND articleId = :articleId")
    suspend fun deleteByUserAndArticle(userId: Long, articleId: Long)

    @Query("UPDATE saved_articles SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Long)

    @Query("UPDATE saved_articles SET isRead = 0 WHERE id = :id")
    suspend fun markAsUnread(id: Long)

    @Query("UPDATE saved_articles SET isRead = 1 WHERE userId = :userId AND articleId = :articleId")
    suspend fun markAsReadByArticle(userId: Long, articleId: Long)
}
