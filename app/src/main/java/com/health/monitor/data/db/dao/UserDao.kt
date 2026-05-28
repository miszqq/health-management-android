package com.health.monitor.data.db.dao

import androidx.room.*
import com.health.monitor.data.db.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT * FROM users LIMIT 1")
    suspend fun getFirstUser(): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Update
    suspend fun update(user: UserEntity)

    @Query("UPDATE users SET nickname = :nickname, phone = :phone, heightCm = :heightCm WHERE id = :userId")
    suspend fun updateProfile(userId: Long, nickname: String?, phone: String?, heightCm: Double?)

    @Query("UPDATE users SET password = :password WHERE id = :userId")
    suspend fun updatePassword(userId: Long, password: String)
}
