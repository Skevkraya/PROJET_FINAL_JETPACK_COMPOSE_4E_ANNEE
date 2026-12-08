package com.esgi.sounddeck.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.esgi.sounddeck.data.local.entity.SoundEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SoundDao {

    @Query("SELECT * FROM sounds ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SoundEntity>>

    @Query("SELECT * FROM sounds WHERE id = :id")
    fun observeById(id: Long): Flow<SoundEntity?>

    @Query("SELECT * FROM sounds WHERE id = :id")
    suspend fun getById(id: Long): SoundEntity?

    @Query("SELECT * FROM sounds WHERE freesoundId = :freesoundId")
    suspend fun findByFreesoundId(freesoundId: Long): SoundEntity?

    @Insert
    suspend fun insert(sound: SoundEntity): Long

    @Update
    suspend fun update(sound: SoundEntity)

    @Query("UPDATE sounds SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query("DELETE FROM sounds WHERE id = :id")
    suspend fun deleteById(id: Long)
}
