package info.eliumontoyasadec.cryptotracker.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import info.eliumontoyasadec.cryptotracker.domain.model.MovementType
import info.eliumontoyasadec.cryptotracker.room.entities.MovementEntity

@Dao
interface MovementDao {

    @Insert
    suspend fun insert(entity: MovementEntity): Long

    @Query("SELECT COALESCE(MAX(id), 0) + 1 FROM movements")
    suspend fun nextId(): Long

    @Transaction
    suspend fun insertNew(entity: MovementEntity): Long {
        val persisted = entity.copy(id = nextId())
        insert(persisted)
        return persisted.id
    }

    @Query("SELECT * FROM movements WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): MovementEntity?

    @Update
    suspend fun update(entity: MovementEntity)

    @Query("DELETE FROM movements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        """
        SELECT * FROM movements
        WHERE portfolioId = :portfolioId
          AND (:walletId IS NULL OR walletId = :walletId)
          AND (:assetId IS NULL OR assetId = :assetId)
        ORDER BY timestamp DESC
        """
    )
    suspend fun list(
        portfolioId: Long,
        walletId: Long?,
        assetId: String?
    ): List<MovementEntity>

    @Query(
        """
        SELECT * FROM movements
        WHERE portfolioId = :portfolioId
          AND walletId = :walletId
        ORDER BY timestamp DESC
        """
    )
    suspend fun listByWallet(
        portfolioId: Long,
        walletId: Long
    ): List<MovementEntity>

    @Query("DELETE FROM movements")
    suspend fun deleteAll()

    @Query("DELETE FROM movements WHERE type = :type")
    suspend fun deleteAll(type: MovementType)

    @Query("SELECT COUNT(*) FROM movements")
    suspend fun countAll(): Int
}
