package com.esgi.sounddeck.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.esgi.sounddeck.data.local.entity.SoundboardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SoundboardDao {

    @Query("SELECT * FROM soundboards ORDER BY createdAt")
    fun observeAll(): Flow<List<SoundboardEntity>>

    @Query("SELECT * FROM soundboards WHERE id = :id")
    fun observeById(id: Long): Flow<SoundboardEntity?>

    @Insert
    suspend fun insert(soundboard: SoundboardEntity): Long
}
