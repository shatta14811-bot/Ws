package com.wusool.alhay

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // ---- قراءة للواجهة ----
    @Query("SELECT * FROM households ORDER BY CAST(houseNo AS INTEGER), houseNo")
    fun households(): Flow<List<Household>>

    @Query("SELECT * FROM persons")
    fun persons(): Flow<List<Person>>

    @Query("SELECT * FROM aids ORDER BY date DESC")
    fun aids(): Flow<List<Aid>>

    // ---- قراءة لمرة واحدة ----
    @Query("SELECT * FROM households WHERE id = :id")
    suspend fun household(id: String): Household?

    @Query("SELECT COUNT(*) FROM households WHERE houseNo = :no AND id <> :id")
    suspend fun houseNoUsed(no: String, id: String): Int

    @Query("SELECT * FROM persons WHERE householdId = :hid")
    suspend fun personsOf(hid: String): List<Person>

    // ---- كتابة ----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHousehold(h: Household)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPerson(p: Person)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAid(a: Aid)

    // ---- حذف ----
    @Query("DELETE FROM persons WHERE id = :id")
    suspend fun deletePerson(id: String)

    @Query("DELETE FROM persons WHERE householdId = :hid")
    suspend fun deletePersonsOf(hid: String)

    @Query("DELETE FROM aids WHERE householdId = :hid")
    suspend fun deleteAidsOf(hid: String)

    @Query("DELETE FROM households WHERE id = :id")
    suspend fun deleteHousehold(id: String)

    @Query("DELETE FROM aids WHERE id = :id")
    suspend fun deleteAid(id: String)
}
