package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_stickers")
data class SavedStickerEntity(
    @PrimaryKey val id: String,
    val label: String,
    val packName: String,
    val imagePath: String = "",
    val base64Preview: String = "",
    val builtInKey: String = "",
    val savedAtMs: Long = System.currentTimeMillis()
)

@Dao
interface SavedStickerDao {
    @Query("SELECT * FROM saved_stickers ORDER BY savedAtMs DESC")
    fun observeAll(): Flow<List<SavedStickerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sticker: SavedStickerEntity)

    @Delete
    suspend fun delete(sticker: SavedStickerEntity)

    @Query("SELECT EXISTS(SELECT 1 FROM saved_stickers WHERE id = :id)")
    suspend fun exists(id: String): Boolean
}

@Database(entities = [SavedStickerEntity::class], version = 1, exportSchema = false)
abstract class AvluLocalDatabase : RoomDatabase() {
    abstract fun savedStickerDao(): SavedStickerDao

    companion object {
        @Volatile
        private var INSTANCE: AvluLocalDatabase? = null

        fun getInstance(context: Context): AvluLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AvluLocalDatabase::class.java,
                    "avlu_local_db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
