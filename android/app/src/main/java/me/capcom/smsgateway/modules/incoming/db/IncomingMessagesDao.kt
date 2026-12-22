package me.capcom.smsgateway.modules.incoming.db

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface IncomingMessagesDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(message: IncomingMessage)

    @Query("SELECT * FROM incoming_messages ORDER BY createdAt DESC, id DESC LIMIT :limit")
    fun selectLast(limit: Int): LiveData<List<IncomingMessage>>

    @Query(
        """
        SELECT * FROM incoming_messages
        WHERE (:type IS NULL OR
              (:type = 'MMS' AND type IN ('MMS', 'MMS_DOWNLOADED')) OR
              type = :type)
        ORDER BY createdAt DESC, id DESC
        LIMIT :limit
        """
    )
    fun selectLastFiltered(limit: Int, type: String? = null): LiveData<List<IncomingMessage>>

    @Query(
        """
        SELECT COUNT(*)
        FROM incoming_messages
        WHERE (:type IS NULL OR type = :type)
          AND createdAt BETWEEN :from AND :to
        """
    )
    suspend fun count(type: IncomingMessageType?, from: Long, to: Long): Int

    @Query(
        """
        SELECT *
        FROM incoming_messages
        WHERE (:type IS NULL OR type = :type)
          AND createdAt BETWEEN :from AND :to
        ORDER BY createdAt DESC, id DESC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun select(
        type: IncomingMessageType?,
        from: Long,
        to: Long,
        limit: Int,
        offset: Int
    ): List<IncomingMessage>

    @Query("SELECT * FROM incoming_messages WHERE id = :id LIMIT 1")
    fun selectById(id: String): IncomingMessage?

    @Query(
        """
        SELECT
            COUNT(*) as total,
            COALESCE(SUM(CASE WHEN type = 'SMS' THEN 1 ELSE 0 END), 0) as sms,
            COALESCE(SUM(CASE WHEN type = 'DATA_SMS' THEN 1 ELSE 0 END), 0) as dataSms,
            COALESCE(SUM(CASE WHEN type = 'MMS' OR type = 'MMS_DOWNLOADED' THEN 1 ELSE 0 END), 0) as mms
        FROM incoming_messages
        """
    )
    fun getStats(): LiveData<IncomingMessageTotals>

    @Query(
        """
            DELETE FROM incoming_messages
            WHERE type IN (:types) AND createdAt BETWEEN :from and :to 
        """
    )
    fun delete(from: Long, to: Long, types: Set<IncomingMessageType>)


    //#region Transaction ledger
    //
    // The ledger reads the same rows the incoming log already keeps: nothing is
    // copied, nothing is polled, and a message that arrived is on the screen
    // because it is in this table.

    @Query(
        """
        SELECT * FROM incoming_messages
        WHERE type IN ('SMS', 'DATA_SMS')
        ORDER BY createdAt DESC, id DESC
        LIMIT :limit
        """
    )
    fun selectRecentTransactions(limit: Int): LiveData<List<IncomingMessage>>

    @Query("SELECT * FROM incoming_messages WHERE id = :id LIMIT 1")
    fun selectTransaction(id: String): LiveData<IncomingMessage?>

    @Query(
        """
        SELECT COUNT(*) FROM incoming_messages
        WHERE type IN ('SMS', 'DATA_SMS') AND uploadState IN ('Queued', 'Failed')
        """
    )
    fun countNotDeliveredTransactions(): LiveData<Int>

    @Query(
        """
        UPDATE incoming_messages
        SET uploadState = :state, uploadError = :error, uploadUpdatedAt = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun setUploadState(
        id: String,
        state: IncomingMessageUploadState,
        error: String?,
        updatedAt: Long,
    )

    @Query(
        """
        UPDATE incoming_messages
        SET uploadState = 'Sent', uploadError = NULL, uploadUpdatedAt = :updatedAt
        WHERE id IN (:ids)
        """
    )
    suspend fun markUploaded(ids: List<String>, updatedAt: Long)

    @Query(
        """
        UPDATE incoming_messages
        SET uploadState = 'Failed',
            uploadError = :error,
            uploadUpdatedAt = :updatedAt,
            uploadAttempts = uploadAttempts + 1
        WHERE id IN (:ids)
        """
    )
    suspend fun markUploadFailed(ids: List<String>, error: String?, updatedAt: Long)
    //#endregion

    @Query("DELETE FROM incoming_messages WHERE createdAt < :until")
    suspend fun truncate(until: Long)
}
