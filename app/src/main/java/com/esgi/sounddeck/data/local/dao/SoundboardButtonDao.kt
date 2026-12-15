package com.esgi.sounddeck.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.esgi.sounddeck.data.local.entity.ButtonWithSound
import com.esgi.sounddeck.data.local.entity.SoundboardButtonEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SoundboardButtonDao {

    @Transaction
    @Query("SELECT * FROM soundboard_buttons WHERE soundboardId = :soundboardId ORDER BY position")
    fun observeButtonsWithSounds(soundboardId: Long): Flow<List<ButtonWithSound>>

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM soundboard_buttons WHERE soundboardId = :soundboardId")
    suspend fun nextPosition(soundboardId: Long): Int

    /** Returns the new row id, or -1 if the sound is already on this soundboard. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(button: SoundboardButtonEntity): Long

    @Query("DELETE FROM soundboard_buttons WHERE id = :id")
    suspend fun deleteById(id: Long)
}
