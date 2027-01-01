package com.ironlog.fitnesstracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ironlog.fitnesstracker.data.local.entity.PersonalRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonalRecordDao {
    @Query("SELECT * FROM personal_records ORDER BY achievedDateEpochDay DESC, achievedAtMillis DESC")
    fun observeAllPersonalRecords(): Flow<List<PersonalRecordEntity>>

    @Query("SELECT * FROM personal_records WHERE exerciseId = :exerciseId ORDER BY recordType ASC")
    fun observePersonalRecordsForExercise(exerciseId: Long): Flow<List<PersonalRecordEntity>>

    @Query("SELECT * FROM personal_records ORDER BY achievedDateEpochDay DESC, achievedAtMillis DESC")
    suspend fun getAllPersonalRecords(): List<PersonalRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<PersonalRecordEntity>)

    @Query("UPDATE personal_records SET exerciseNameSnapshot = :newName WHERE exerciseId = :exerciseId")
    suspend fun updateExerciseNameSnapshot(exerciseId: Long, newName: String)

    @Query("DELETE FROM personal_records")
    suspend fun deleteAll()
}
