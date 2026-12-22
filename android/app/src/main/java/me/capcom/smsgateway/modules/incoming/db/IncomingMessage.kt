package me.capcom.smsgateway.modules.incoming.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class IncomingMessageType {
    SMS,
    DATA_SMS,
    MMS,
    MMS_DOWNLOADED,
}

@Entity(
    tableName = "incoming_messages",
    indices = [
        Index(value = ["createdAt"]),
        Index(value = ["type"]),
    ]
)
data class IncomingMessage(
    @PrimaryKey val id: String,
    val type: IncomingMessageType,
    val sender: String,
    val recipient: String?,
    val simNumber: Int?,
    val subscriptionId: Int?,
    val contentPreview: String,
    val createdAt: Long = System.currentTimeMillis(),

    /**
     * Whether this message reached the Marketak server.
     *
     * The upload queue deletes its row once it is finished with it, so the
     * outcome has to live here: without it a payment text that arrived and
     * never uploaded would leave nothing behind for a person to find. Rows
     * written before this column existed read [IncomingMessageUploadState.Unknown]
     * and are shown as "not recorded", never as delivered.
     */
    @ColumnInfo(defaultValue = "'Unknown'")
    val uploadState: IncomingMessageUploadState = IncomingMessageUploadState.Queued,
    @ColumnInfo(defaultValue = "0")
    val uploadAttempts: Int = 0,
    val uploadError: String? = null,
    val uploadUpdatedAt: Long? = null,
)
