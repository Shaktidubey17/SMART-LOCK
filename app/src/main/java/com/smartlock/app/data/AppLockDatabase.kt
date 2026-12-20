package com.smartlock.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** One row per app the user chose to protect. */
@Entity(tableName = "protected_apps")
data class ProtectedAppEntity(
    @PrimaryKey val packageName: String,
    val label: String,
    val enabled: Boolean,
    val addedAtMillis: Long
)

@Dao
interface ProtectedAppDao {

    @Query("SELECT * FROM protected_apps ORDER BY label COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ProtectedAppEntity>>

    @Query("SELECT * FROM protected_apps WHERE enabled = 1")
    suspend fun getEnabled(): List<ProtectedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: ProtectedAppEntity)

    @Query("DELETE FROM protected_apps WHERE packageName = :packageName")
    suspend fun delete(packageName: String)

    @Query("UPDATE protected_apps SET enabled = :enabled WHERE packageName = :packageName")
    suspend fun setEnabled(packageName: String, enabled: Boolean)
}

@Database(entities = [ProtectedAppEntity::class], version = 1, exportSchema = false)
abstract class AppLockDatabase : RoomDatabase() {

    abstract fun protectedAppDao(): ProtectedAppDao

    companion object {
        fun create(context: Context): AppLockDatabase =
            Room.databaseBuilder(context, AppLockDatabase::class.java, "smartlock_applock.db")
                // Only app-selection rows live here. If the file is ever unreadable, the list is
                // rebuilt empty and the user re-selects apps; no secrets are stored in this database.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
