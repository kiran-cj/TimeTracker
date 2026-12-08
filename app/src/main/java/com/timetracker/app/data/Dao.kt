package com.timetracker.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface JobDao {
    @Query("SELECT * FROM jobs ORDER BY id")
    fun observeAll(): Flow<List<Job>>

    @Query("SELECT * FROM jobs ORDER BY id")
    suspend fun all(): List<Job>

    @Query("SELECT * FROM jobs WHERE id = :id")
    suspend fun get(id: Long): Job?

    @Insert
    suspend fun insert(job: Job): Long

    @Update
    suspend fun update(job: Job)

    @Delete
    suspend fun delete(job: Job)
}

@Dao
interface EntryDao {
    /** jobId = null means every job. */
    @Query(
        "SELECT * FROM entries WHERE day BETWEEN :from AND :to " +
            "AND (:jobId IS NULL OR jobId = :jobId) ORDER BY day DESC, jobId"
    )
    fun observeRange(jobId: Long?, from: Long, to: Long): Flow<List<Entry>>

    @Query("SELECT * FROM entries WHERE jobId = :jobId AND day = :day")
    suspend fun get(jobId: Long, day: Long): Entry?

    @Upsert
    suspend fun upsert(entry: Entry)

    @Query("DELETE FROM entries WHERE jobId = :jobId AND day = :day")
    suspend fun delete(jobId: Long, day: Long)
}
