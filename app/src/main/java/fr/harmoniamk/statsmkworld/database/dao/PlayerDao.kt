package fr.harmoniamk.statsmkworld.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {

    @Query("SELECT * FROM PlayerEntity")
    fun getAll(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM PlayerEntity WHERE id=(:id) LIMIT 1")
    fun getById(id: String): Flow<PlayerEntity?>

    @Query("UPDATE PlayerEntity SET currentWar=(:currentWar) WHERE id=(:id)")
    suspend fun setCurrentWar(id: String, currentWar: String)

    @Query("UPDATE PlayerEntity SET role=(:role) WHERE id=(:id)")
    suspend fun setRole(id: String, role: Int)

    @Query("UPDATE PlayerEntity SET rosterId=(:rosterId) WHERE id=(:id)")
    suspend fun setRosterId(id: String, rosterId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(player: PlayerEntity)

    @Upsert
    suspend fun upsert(player: PlayerEntity)

    @Query("DELETE FROM PlayerEntity")
    suspend fun clear()

    @Query("DELETE FROM PlayerEntity WHERE id=(:id)")
    suspend fun delete(id: String)

}