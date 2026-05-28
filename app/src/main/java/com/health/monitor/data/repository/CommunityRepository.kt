package com.health.monitor.data.repository

import com.health.monitor.data.db.dao.CommunityArticleDao
import com.health.monitor.data.db.dao.SavedArticleDao
import com.health.monitor.data.db.entity.CommunityArticleEntity
import com.health.monitor.data.db.entity.SavedArticleEntity
import kotlinx.coroutines.flow.Flow

class CommunityRepository(
    private val articleDao: CommunityArticleDao,
    private val savedArticleDao: SavedArticleDao
) {
    fun getAllArticlesFlow(): Flow<List<CommunityArticleEntity>> = articleDao.getAllFlow()
    suspend fun getAllArticles(): List<CommunityArticleEntity> = articleDao.getAll()
    suspend fun getArticlesByCategory(category: String): List<CommunityArticleEntity> = articleDao.getByCategory(category)
    suspend fun searchArticles(query: String): List<CommunityArticleEntity> = articleDao.search(query)
    suspend fun getArticleById(id: Long): CommunityArticleEntity? = articleDao.getById(id)

    fun getSavedArticlesFlow(userId: Long): Flow<List<CommunityArticleEntity>> = savedArticleDao.getSavedArticlesFlow(userId)
    suspend fun getSavedArticles(userId: Long): List<CommunityArticleEntity> = savedArticleDao.getSavedArticles(userId)
    suspend fun searchSavedArticles(userId: Long, query: String): List<CommunityArticleEntity> = savedArticleDao.searchSaved(userId, query)

    suspend fun toggleSave(userId: Long, articleId: Long): Boolean {
        val existing = savedArticleDao.getSaved(userId, articleId)
        return if (existing != null) {
            savedArticleDao.deleteById(existing.id)
            false
        } else {
            savedArticleDao.insert(SavedArticleEntity(userId = userId, articleId = articleId))
            true
        }
    }

    suspend fun isSaved(userId: Long, articleId: Long): Boolean =
        savedArticleDao.getSaved(userId, articleId) != null

    suspend fun markArticleRead(userId: Long, articleId: Long) =
        savedArticleDao.markAsReadByArticle(userId, articleId)

    suspend fun toggleSavedReadStatus(id: Long, currentIsRead: Boolean) {
        if (currentIsRead) savedArticleDao.markAsUnread(id) else savedArticleDao.markAsRead(id)
    }

    suspend fun deleteSavedArticle(id: Long) = savedArticleDao.deleteById(id)
}
