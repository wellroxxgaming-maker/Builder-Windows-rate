package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultItemDao {
    @Query("SELECT * FROM vault_items ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE category = :category ORDER BY createdAt DESC")
    fun observeByCategory(category: String): Flow<List<VaultItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: VaultItemEntity): Long

    @Update
    suspend fun update(item: VaultItemEntity)

    @Query("DELETE FROM vault_items WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM vault_items")
    fun observeTotalSizeBytes(): Flow<Long>
}

@Dao
interface WebAppDao {
    @Query("SELECT * FROM web_apps ORDER BY isPreinstalled DESC, createdAt ASC")
    fun observeAll(): Flow<List<WebAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(app: WebAppEntity): Long

    @Update
    suspend fun update(app: WebAppEntity)

    @Query("DELETE FROM web_apps WHERE id = :id AND isPreinstalled = 0")
    suspend fun deleteUserApp(id: Int)

    @Query("SELECT COUNT(*) FROM web_apps")
    suspend fun count(): Int
}

@Dao
interface DriverPackDao {
    @Query("SELECT * FROM driver_packs ORDER BY isActive DESC, isInstalled DESC, id ASC")
    fun observeAll(): Flow<List<DriverPackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pack: DriverPackEntity): Long

    @Update
    suspend fun update(pack: DriverPackEntity)

    @Query("UPDATE driver_packs SET isActive = 0 WHERE category = :category")
    suspend fun deactivateCategory(category: String)

    @Query("UPDATE driver_packs SET isInstalled = 1, isActive = 1, updatedAt = :ts WHERE id = :id")
    suspend fun installAndActivate(id: Int, ts: Long = System.currentTimeMillis())

    @Query("UPDATE driver_packs SET isActive = 0, updatedAt = :ts WHERE id = :id")
    suspend fun deactivateById(id: Int, ts: Long = System.currentTimeMillis())

    @Query("DELETE FROM driver_packs WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COUNT(*) FROM driver_packs")
    suspend fun count(): Int
}

@Dao
interface StreamProfileDao {
    @Query("SELECT * FROM stream_profiles ORDER BY isDefault DESC, id ASC")
    fun observeAll(): Flow<List<StreamProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: StreamProfileEntity): Long

    @Update
    suspend fun update(profile: StreamProfileEntity)

    @Query("DELETE FROM stream_profiles WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COUNT(*) FROM stream_profiles")
    suspend fun count(): Int
}

@Dao
interface GameProfileDao {
    @Query("SELECT * FROM game_profiles ORDER BY id ASC")
    fun observeAll(): Flow<List<GameProfileEntity>>

    @Query("SELECT * FROM game_profiles WHERE packageName = :pkg LIMIT 1")
    suspend fun getByPackageName(pkg: String): GameProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: GameProfileEntity): Long

    @Update
    suspend fun update(profile: GameProfileEntity)

    @Query("UPDATE game_profiles SET keepAliveBackground = :enabled WHERE id = :id")
    suspend fun updateKeepAlive(id: Int, enabled: Boolean)

    @Query("DELETE FROM game_profiles WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COUNT(*) FROM game_profiles")
    suspend fun count(): Int
}
