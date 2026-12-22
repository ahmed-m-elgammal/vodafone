package me.capcom.smsgateway.modules.gateway.inbox

import me.capcom.smsgateway.modules.incoming.db.IncomingMessageUploadState
import me.capcom.smsgateway.modules.incoming.db.IncomingMessagesDao

class InboxUploadRepository(
    private val dao: InboxUploadDao,
    private val incomingMessagesDao: IncomingMessagesDao,
) {
    suspend fun enqueue(
        incomingMessageId: String,
        messageId: String,
        type: String,
        senderEncrypted: String,
        recipientEncrypted: String?,
        simNumber: Int?,
        messageCreatedAt: Long,
        contentEncrypted: String,
        attachmentsEncrypted: String?,
    ) {
        dao.insert(
            InboxUploadEntity(
                id = 0,
                messageId = messageId,
                incomingId = incomingMessageId,
                type = type,
                senderEncrypted = senderEncrypted,
                recipientEncrypted = recipientEncrypted,
                simNumber = simNumber,
                messageCreatedAt = messageCreatedAt,
                contentEncrypted = contentEncrypted,
                attachmentsEncrypted = attachmentsEncrypted,
            )
        )
        incomingMessagesDao.setUploadState(
            incomingMessageId,
            IncomingMessageUploadState.Queued,
            null,
            System.currentTimeMillis(),
        )
    }

    suspend fun getPending(limit: Int = 100): List<InboxUploadEntity> =
        dao.getPending(limit = limit)

    /**
     * The server took this batch. The queue row goes, as it always did, and the
     * message remembers that it got there.
     */
    suspend fun complete(entities: List<InboxUploadEntity>) {
        if (entities.isEmpty()) return

        val incomingIds = entities.mapNotNull { it.incomingId }
        if (incomingIds.isNotEmpty()) {
            incomingMessagesDao.markUploaded(incomingIds, System.currentTimeMillis())
        }
        dao.delete(entities.map { it.id })
    }

    /**
     * Given up on. The queue row goes so the worker does not spin on it, and the
     * failure stays on the message, where the Transactions screen shows it.
     */
    suspend fun fail(entities: List<InboxUploadEntity>, reason: String?) {
        if (entities.isEmpty()) return

        val incomingIds = entities.mapNotNull { it.incomingId }
        if (incomingIds.isNotEmpty()) {
            incomingMessagesDao.markUploadFailed(
                incomingIds,
                reason,
                System.currentTimeMillis(),
            )
        }
        dao.delete(entities.map { it.id })
    }

    /** A message that never made it into the queue at all. */
    suspend fun markFailed(incomingMessageId: String, reason: String) {
        incomingMessagesDao.setUploadState(
            incomingMessageId,
            IncomingMessageUploadState.Failed,
            reason,
            System.currentTimeMillis(),
        )
    }

    companion object {
        const val REASON_GATEWAY_OFF =
            "Server connection is off, so this message was not uploaded"
        const val REASON_NO_PASSPHRASE =
            "Encryption passphrase is not set, so this message was not uploaded"
    }
}
