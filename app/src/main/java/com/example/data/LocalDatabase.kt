package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BirthdayDao {
    @Query("SELECT * FROM birthdays WHERE ownerUid = :ownerUid ORDER BY name ASC")
    fun observeByOwner(ownerUid: String): Flow<List<BirthdayEntity>>

    @Query("SELECT * FROM birthdays WHERE ownerUid = :ownerUid")
    suspend fun getAllByOwner(ownerUid: String): List<BirthdayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BirthdayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<BirthdayEntity>)

    @Query("DELETE FROM birthdays WHERE ownerUid = :ownerUid AND id = :id")
    suspend fun deleteById(ownerUid: String, id: String)

    @Query("DELETE FROM birthdays WHERE ownerUid = :ownerUid")
    suspend fun deleteAllByOwner(ownerUid: String)

    @Transaction
    suspend fun replaceAllForOwner(ownerUid: String, entities: List<BirthdayEntity>) {
        deleteAllByOwner(ownerUid)
        if (entities.isNotEmpty()) {
            upsertAll(entities)
        }
    }
}

@Database(
    entities = [BirthdayEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MiladiDatabase : RoomDatabase() {
    abstract fun birthdayDao(): BirthdayDao

    companion object {
        @Volatile
        private var INSTANCE: MiladiDatabase? = null

        fun getInstance(context: Context): MiladiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MiladiDatabase::class.java,
                    "miladi_birthdays.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
