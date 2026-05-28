package com.health.monitor.data.repository

import com.health.monitor.data.db.dao.UserDao
import com.health.monitor.data.db.entity.UserEntity

class AuthRepository(private val userDao: UserDao) {
    suspend fun login(username: String, password: String): UserEntity? {
        val user = userDao.getUserByUsername(username)
        return if (user != null && user.password == password) user else null
    }

    suspend fun register(username: String, password: String, nickname: String): UserEntity? {
        val existing = userDao.getUserByUsername(username)
        if (existing != null) return null
        val id = userDao.insert(UserEntity(username = username, password = password, nickname = nickname))
        return userDao.getUserById(id)
    }

    suspend fun getUser(id: Long): UserEntity? = userDao.getUserById(id)

    suspend fun updateProfile(id: Long, nickname: String?, phone: String?, heightCm: Double?) =
        userDao.updateProfile(id, nickname, phone, heightCm)

    suspend fun updatePassword(id: Long, oldPassword: String, newPassword: String): Boolean {
        val user = userDao.getUserById(id) ?: return false
        if (user.password != oldPassword) return false
        userDao.updatePassword(id, newPassword)
        return true
    }

    suspend fun getFirstUser(): UserEntity? = userDao.getFirstUser()
}
